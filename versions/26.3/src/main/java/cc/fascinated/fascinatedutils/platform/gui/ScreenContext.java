package cc.fascinated.fascinatedutils.platform.gui;

import cc.fascinated.fascinatedutils.gui.toast.ToastManager;
import cc.fascinated.fascinatedutils.gui.core.UiScale;
import cc.fascinated.fascinatedutils.platform.input.TextInput;

/**
 * Shared services injected into mod screens when they are created.
 *
 * @param screens the screen navigator
 * @param scale the HUD and UI scale
 * @param textInput the text input bridge
 * @param textService resolves authored text for controls that display strings
 * @param openScreenshotFolder opens the screenshots folder in the file browser
 * @param toasts the toast notifications
 */
public record ScreenContext(Screens screens, UiScale scale, TextInput textInput, TextService textService,
                            Runnable openScreenshotFolder, ToastManager toasts) {}
