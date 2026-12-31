package cc.fascinated.fascinatedutils.gui.node.input;

import cc.fascinated.fascinatedutils.platform.input.key.Key;
import cc.fascinated.fascinatedutils.platform.input.key.Modifiers;
import cc.fascinated.fascinatedutils.platform.input.text.Clipboard;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pins the text field's editing rules: typing, undo grouping, paste filtering, selection, word movement and callbacks.
 */
class TextInputHandlerTest {

    @Test
    void typedCodePointsInsertAtTheCaret() {
        TextInputHandler handler = new TextInputHandler(new MemoryClipboard());

        handler.handleCharType('a');
        handler.handleCharType('b');

        assertEquals("ab", handler.value());
        assertEquals(2, handler.caretIndex());
    }

    @Test
    void controlCharactersAreNotInserted() {
        TextInputHandler handler = new TextInputHandler(new MemoryClipboard());

        assertFalse(handler.handleCharType('\n'));
        assertEquals("", handler.value());
    }

    @Test
    void typingStopsAtMaxLengthButStillConsumesTheKey() {
        TextInputHandler handler = new TextInputHandler(new MemoryClipboard()).setMaxLength(3);

        for (char typed : "abcd".toCharArray()) {
            assertTrue(handler.handleCharType(typed));
        }

        assertEquals("abc", handler.value());
    }

    @Test
    void setValueTruncatesToMaxLengthAndPlacesCaretAtEnd() {
        TextInputHandler handler = new TextInputHandler(new MemoryClipboard()).setMaxLength(2);

        handler.setValue("abcdef");

        assertEquals("ab", handler.value());
        assertEquals(2, handler.caretIndex());
    }

    @Test
    void aTypingRunUndoesAsOneStepAndRedoesIt() {
        TextInputHandler handler = new TextInputHandler(new MemoryClipboard());
        handler.handleCharType('a');
        handler.handleCharType('b');
        handler.handleCharType('c');

        assertTrue(handler.undo());
        assertEquals("", handler.value());
        assertTrue(handler.redo());
        assertEquals("abc", handler.value());
    }

    @Test
    void pasteReplacesLineBreaksWithSpacesAndDropsControlCharacters() {
        MemoryClipboard clipboard = new MemoryClipboard();
        clipboard.write("x\ny\u0001z");
        TextInputHandler handler = new TextInputHandler(clipboard);

        assertTrue(handler.handleShortcutKeyPress(Key.V, Key.V, 0));

        assertEquals("x yz", handler.value());
    }

    @Test
    void selectAllCopyAndCutUseTheClipboard() {
        MemoryClipboard clipboard = new MemoryClipboard();
        TextInputHandler handler = new TextInputHandler(clipboard);
        handler.setValue("hello");

        handler.handleShortcutKeyPress(Key.A, Key.A, 0);
        assertEquals(0, handler.selectStart());
        assertEquals(5, handler.selectEnd());

        handler.handleShortcutKeyPress(Key.C, Key.C, 0);
        assertEquals("hello", clipboard.read());
        assertEquals("hello", handler.value());

        handler.handleShortcutKeyPress(Key.X, Key.X, 0);
        assertEquals("", handler.value());
        assertEquals("hello", clipboard.read());
    }

    @Test
    void wordMovementStopsAtWordStartsAndEnds() {
        TextInputHandler handler = new TextInputHandler(new MemoryClipboard());
        handler.setValue("foo bar");

        assertEquals(4, handler.wordLeft(7));
        assertEquals(0, handler.wordLeft(4));
        assertEquals(3, handler.wordRight(0));
    }

    @Test
    void controlBackspaceDeletesTheWordBeforeTheCaret() {
        TextInputHandler handler = new TextInputHandler(new MemoryClipboard());
        handler.setValue("foo bar");

        assertTrue(handler.handleShortcutKeyPress(Key.BACKSPACE, Key.BACKSPACE, 0));

        assertEquals("foo ", handler.value());
    }

    @Test
    void shiftLeftExtendsTheSelectionFromTheCaret() {
        TextInputHandler handler = new TextInputHandler(new MemoryClipboard());
        handler.setValue("abc");

        assertTrue(handler.handleBasicKeyPress(Key.LEFT, Modifiers.SHIFT));

        assertEquals(2, handler.selectStart());
        assertEquals(3, handler.selectEnd());
        assertTrue(handler.hasSelection());
    }

    @Test
    void escapeOnlyCancelsWhenACancelCallbackIsSet() {
        List<String> events = new ArrayList<>();
        TextInputHandler unconfigured = new TextInputHandler(new MemoryClipboard());
        TextInputHandler configured = new TextInputHandler(new MemoryClipboard()).setOnCancel(() -> events.add("cancel"));

        assertFalse(unconfigured.handleBasicKeyPress(Key.ESCAPE, 0));
        assertTrue(configured.handleBasicKeyPress(Key.ESCAPE, 0));
        assertEquals(List.of("cancel"), events);
    }

    @Test
    void changeCallbackReceivesEveryEdit() {
        List<String> changes = new ArrayList<>();
        TextInputHandler handler = new TextInputHandler(new MemoryClipboard()).setOnChange(changes::add);

        handler.handleCharType('a');
        handler.handleCharType('b');
        handler.handleBasicKeyPress(Key.BACKSPACE, 0);

        assertEquals(List.of("a", "ab", "a"), changes);
    }

    @Test
    void submitPassesTheCurrentValueToTheSubmitCallback() {
        List<String> submitted = new ArrayList<>();
        TextInputHandler handler = new TextInputHandler(new MemoryClipboard()).setOnSubmit(submitted::add);
        handler.setValue("done");

        handler.submit();

        assertEquals(List.of("done"), submitted);
    }

    private static class MemoryClipboard implements Clipboard {
        private String contents = "";

        @Override
        public String read() {
            return contents;
        }

        @Override
        public void write(String text) {
            contents = text;
        }
    }
}
