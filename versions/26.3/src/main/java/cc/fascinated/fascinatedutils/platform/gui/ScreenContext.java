package cc.fascinated.fascinatedutils.platform.gui;

import cc.fascinated.fascinatedutils.gui.toast.ToastManager;
import cc.fascinated.fascinatedutils.gui.core.UiScale;
import cc.fascinated.fascinatedutils.platform.input.TextInput;

/**
 * Shared services injected into mod screens when they are created.
 */
public record ScreenContext(Screens screens, UiScale scale, TextInput textInput, Runnable openScreenshotFolder, ToastManager toasts) {}
