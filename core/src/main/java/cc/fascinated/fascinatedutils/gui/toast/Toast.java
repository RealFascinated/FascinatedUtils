package cc.fascinated.fascinatedutils.gui.toast;

import cc.fascinated.fascinatedutils.platform.gui.texture.TextureRef;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.experimental.Accessors;

/**
 * An immutable one-line notification shown in the corner of the screen by {@link ToastManager}: the icon of the
 * subject it is about, followed by a short message.
 */
@Getter
@AllArgsConstructor(access = AccessLevel.PACKAGE)
@Accessors(fluent = true)
public class Toast {

    private final TextureRef icon;
    private final String message;
    private final float durationSeconds;

    /**
     * Starts building a toast.
     *
     * @param toastManager the stack the finished toast is added to
     * @return a new builder; set an icon and message, then finish it with {@link Builder#send()}
     */
    public static Builder show(ToastManager toastManager) {
        return new Builder(toastManager);
    }

    /**
     * Fluent builder that enqueues the toast on the terminal call.
     */
    public static class Builder {

        private static final float DEFAULT_DURATION_SECONDS = 6f;

        private final ToastManager toastManager;
        private TextureRef icon;
        private String message = "";

        private Builder(ToastManager toastManager) {
            this.toastManager = toastManager;
        }

        /**
         * Sets the icon, normally the icon of the module or feature the toast is about.
         *
         * @param icon the icon texture
         * @return this builder
         */
        public Builder icon(TextureRef icon) {
            this.icon = icon;
            return this;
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
         * Enqueues the toast.
         */
        public void send() {
            toastManager.add(new Toast(icon, message, DEFAULT_DURATION_SECONDS));
        }
    }
}
