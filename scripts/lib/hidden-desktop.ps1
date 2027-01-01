# Runs a shell script on a separate, invisible Windows desktop that renders on the real GPU, and exits with its status.
# scripts/headless.sh calls this on Windows, where there is no KWin to host a hidden screen.
#
#   -Shell           sh.exe to run the script with
#   -Session         the script to run; it redirects its own output, since the hidden process has no console
#   -TimeoutSeconds  how long the script may run before everything it started is killed
#   -NoLock          skips the machine-wide lock that keeps clients from running side by side
#
# Exits with the script's status, or 124 after a timeout (the same value timeout(1) uses).
param(
    [Parameter(Mandatory)][string]$Shell,
    [Parameter(Mandatory)][string]$Session,
    [Parameter(Mandatory)][int]$TimeoutSeconds,
    [switch]$NoLock
)
$ErrorActionPreference = 'Stop'

Add-Type -TypeDefinition @'
using System;
using System.ComponentModel;
using System.Runtime.InteropServices;

public static class HiddenDesktop {
    [StructLayout(LayoutKind.Sequential, CharSet = CharSet.Unicode)]
    struct StartupInfo {
        public int Size; public string Reserved; public string Desktop; public string Title;
        public int X, Y, Width, Height, Columns, Rows, Fill, Flags;
        public short ShowWindow, ReservedSize;
        public IntPtr ReservedData, Input, Output, Error;
    }

    [StructLayout(LayoutKind.Sequential)]
    struct ProcessInfo { public IntPtr Process, Thread; public int ProcessId, ThreadId; }

    [StructLayout(LayoutKind.Sequential)]
    struct JobLimits {
        public long ProcessTime, JobTime; public uint LimitFlags;
        public UIntPtr MinWorkingSet, MaxWorkingSet; public uint ActiveProcesses;
        public UIntPtr Affinity; public uint Priority, Scheduling;
        public ulong ReadOps, WriteOps, OtherOps, ReadBytes, WriteBytes, OtherBytes;
        public UIntPtr ProcessMemory, JobMemory, PeakProcessMemory, PeakJobMemory;
    }

    [DllImport("user32.dll", CharSet = CharSet.Unicode, SetLastError = true)]
    static extern IntPtr CreateDesktopW(string name, IntPtr device, IntPtr mode, int flags, uint access, IntPtr security);
    [DllImport("kernel32.dll", CharSet = CharSet.Unicode, SetLastError = true)]
    static extern bool CreateProcessW(string application, string command, IntPtr processSecurity, IntPtr threadSecurity, bool inherit, uint flags, IntPtr environment, string directory, ref StartupInfo startup, out ProcessInfo process);
    [DllImport("kernel32.dll", CharSet = CharSet.Unicode, SetLastError = true)]
    static extern IntPtr CreateJobObjectW(IntPtr security, string name);
    [DllImport("kernel32.dll", SetLastError = true)]
    static extern bool SetInformationJobObject(IntPtr job, int kind, ref JobLimits limits, int size);
    [DllImport("kernel32.dll", SetLastError = true)]
    static extern bool AssignProcessToJobObject(IntPtr job, IntPtr process);
    [DllImport("kernel32.dll")]
    static extern uint ResumeThread(IntPtr thread);
    [DllImport("kernel32.dll")]
    static extern uint WaitForSingleObject(IntPtr handle, uint milliseconds);
    [DllImport("kernel32.dll")]
    static extern bool GetExitCodeProcess(IntPtr process, out uint code);
    [DllImport("kernel32.dll")]
    static extern bool CloseHandle(IntPtr handle);

    const uint GenericAll = 0x10000000, CreateSuspended = 0x4, CreateNoWindow = 0x08000000, KillOnJobClose = 0x2000;
    const int ExtendedLimits = 9;

    static void Check(bool succeeded) {
        if (!succeeded) {
            throw new Win32Exception(Marshal.GetLastWin32Error());
        }
    }

    public static int Run(string desktop, string command, string directory, int timeoutSeconds) {
        Check(CreateDesktopW(desktop, IntPtr.Zero, IntPtr.Zero, 0, GenericAll, IntPtr.Zero) != IntPtr.Zero);
        // Closing the job kills every process the command left behind, such as a Gradle daemon bound to the hidden desktop.
        IntPtr job = CreateJobObjectW(IntPtr.Zero, null);
        Check(job != IntPtr.Zero);
        JobLimits limits = new JobLimits { LimitFlags = KillOnJobClose };
        Check(SetInformationJobObject(job, ExtendedLimits, ref limits, Marshal.SizeOf(typeof(JobLimits))));
        StartupInfo startup = new StartupInfo { Size = Marshal.SizeOf(typeof(StartupInfo)), Desktop = "winsta0\\" + desktop };
        ProcessInfo process;
        Check(CreateProcessW(null, command, IntPtr.Zero, IntPtr.Zero, false, CreateSuspended | CreateNoWindow, IntPtr.Zero, directory, ref startup, out process));
        try {
            Check(AssignProcessToJobObject(job, process.Process));
            ResumeThread(process.Thread);
            if (WaitForSingleObject(process.Process, (uint) timeoutSeconds * 1000) != 0) {
                return 124;
            }
            uint code;
            GetExitCodeProcess(process.Process, out code);
            return (int) code;
        } finally {
            CloseHandle(job);
        }
    }
}
'@

$lock = New-Object System.Threading.Mutex($false, 'Global\alumite-client')
if (-not $NoLock) {
    try {
        if (-not $lock.WaitOne(0)) {
            [Console]::Error.WriteLine('headless: waiting for another client run to finish')
            [void]$lock.WaitOne()
        }
    } catch [System.Threading.AbandonedMutexException] {
        # The previous holder was killed; the lock is ours now.
    }
}
exit [HiddenDesktop]::Run('alumite-headless', "`"$Shell`" `"$Session`"", (Get-Location).Path, $TimeoutSeconds)
