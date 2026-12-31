package cc.fascinated.fascinatedutils.platform.input.binding;

/**
 * A bindable input identified by its stable configuration name.
 *
 * @param name the stable input name, such as {@code key.keyboard.right.shift} or {@code key.mouse.4}
 */
public record InputBinding(String name) {
}
