package cc.fascinated.fascinatedutils.systems.modules.impl.mcutils;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class McUtilsModuleTest {
    @ParameterizedTest
    @ValueSource(strings = {"Notch", "jeb_", "ab", "Sixteen_Letters_"})
    void acceptsPlayerNames(String name) {
        assertTrue(McUtilsModule.isPlayerName(name));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "bad name", "a/b", "\u00a7aBob", "\ue000", "Seventeen_Letters"})
    void rejectsNamesFromCustomTabLists(String name) {
        assertFalse(McUtilsModule.isPlayerName(name));
    }
}
