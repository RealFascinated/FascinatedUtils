package cc.fascinated.fascinatedutils.gui.toast;

import cc.fascinated.fascinatedutils.platform.environment.Translator;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.experimental.Accessors;

/**
 * An immutable notification shown in the corner of the screen by {@link ToastManager}.
 */
@Getter
@AllArgsConstructor(access = AccessLevel.PACKAGE)
@Accessors(fluent = true)
public class Toast {

    private final String title;
    private final String message;
    private final Type type;
    private final float durationSeconds;

    /**
     * Starts building a toast.
     *
     * @param translator the active translations for the UI
     * @return a new builder; finish it with {@link Builder#info()}
     */
    public static Builder show(ToastManager toastManager, Translator translator) {
        return new Builder(toastManager, translator);
    }

    /**
     * Severity of a toast; selects its icon and accent color.
     */
    public enum Type {
        SUCCESS, ERROR, WARNING, INFO
    }

    /**
     * Fluent builder that enqueues the toast on the terminal call.
     */
    public static class Builder {

        private static final float DEFAULT_DURATION_SECONDS = 6f;

        private final ToastManager toastManager;
        private final Translator translator;
        private String message = "";

        private Builder(ToastManager toastManager, Translator translator) {
            this.toastManager = toastManager;
            this.translator = translator;
        }

        private String defaultTitle(Type type) {
            return switch (type) {
                case SUCCESS -> translator.translate("alumite.toast.title.success");
                case ERROR -> translator.translate("alumite.toast.title.error");
                case WARNING -> translator.translate("alumite.toast.title.warning");
                case INFO -> translator.translate("alumite.toast.title.info");
            };
        }

        /**
         * Sets the body text.
         *
         * @param message the body text; {@code null} is treated as empty
         * @return this builder
         */
        public Builder message(String message) {
            this.message = message == null ? "" : message;
            return this;
        }

        /**
         * Enqueues the toast as an informational message.
         */
        public void info() {
            commit(Type.INFO);
        }

        private void commit(Type type) {
            toastManager.add(new Toast(defaultTitle(type), message, type, DEFAULT_DURATION_SECONDS));
        }
    }
}
