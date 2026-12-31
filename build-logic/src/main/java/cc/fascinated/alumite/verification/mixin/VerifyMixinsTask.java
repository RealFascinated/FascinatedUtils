package cc.fascinated.alumite.verification.mixin;

import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.tasks.Classpath;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.InputFiles;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;

import java.io.IOException;
import java.util.List;

/**
 * Runs {@link MixinVerifier} for one version project and fails the build when any check fails. It is wired into
 * {@code check} by the {@code alumite.mc} convention plugin.
 */
public abstract class VerifyMixinsTask extends DefaultTask {
	/**
	 * Returns the named Minecraft classpath that mixin targets resolve against.
	 *
	 * @return the classpath files
	 */
	@Classpath
	public abstract ConfigurableFileCollection getTargetClasspath();

	/**
	 * Returns the compiled output directories that hold the mixin classes.
	 *
	 * @return the mixin class directories
	 */
	@InputFiles
	@PathSensitive(PathSensitivity.RELATIVE)
	public abstract ConfigurableFileCollection getMixinClassDirectories();

	/**
	 * Returns the dotted names of the mixins listed in the mixin config.
	 *
	 * @return the mixin class names
	 */
	@Input
	public abstract ListProperty<String> getMixinClassNames();

	/**
	 * Returns the dotted names of the replacement hooks whose target methods are fingerprinted.
	 *
	 * @return the fingerprinted mixin class names
	 */
	@Input
	public abstract ListProperty<String> getFingerprintedMixinClassNames();

	/**
	 * Returns the file that stores the fingerprints of replacement hooks' target methods.
	 *
	 * @return the fingerprint file
	 */
	@InputFile
	@PathSensitive(PathSensitivity.RELATIVE)
	public abstract RegularFileProperty getFingerprintFile();

	/**
	 * Runs every mixin check, logs the counts, and fails the build with each failure listed.
	 *
	 * @throws IOException if the classpath or the fingerprint file cannot be read
	 */
	@TaskAction
	public void verifyMixins() throws IOException {
		List<java.nio.file.Path> classpathEntries = getTargetClasspath().getFiles().stream().map(java.io.File::toPath).toList();
		List<java.nio.file.Path> mixinDirectories = getMixinClassDirectories().getFiles().stream().map(java.io.File::toPath).toList();
		try (MixinVerifier verifier = new MixinVerifier(classpathEntries, mixinDirectories)) {
			MixinVerificationReport report = verifier.verify(getMixinClassNames().get(), getFingerprintedMixinClassNames().get(), getFingerprintFile().get().getAsFile().toPath());
			getLogger().lifecycle("verifyMixins: {}/{} mixins passed, checked {} members and {} fingerprints",
					report.passedMixinCount(), report.mixinCount(), report.memberCount(), report.fingerprintCount());
			if (!report.failures().isEmpty()) {
				report.failures().forEach(failure -> getLogger().error("verifyMixins: {}", failure));
				throw new GradleException("verifyMixins: " + report.failures().size() + " check(s) failed");
			}
		}
	}
}
