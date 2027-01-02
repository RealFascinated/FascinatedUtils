package cc.fascinated.fascinatedutils.systems.modules.impl.translation.line;

import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Pins that digit runs become distinct sentinels, that the translation gets its original numbers back, and that a lost sentinel fails.
 */
class LineTemplateTest {
    @Test
    void digitRunsBecomeDistinctSentinels() {
        LineTemplate lineTemplate = LineTemplate.of("Online: 12 of 340");
        Assertions.assertEquals("Online: 9000000 of 9000001", lineTemplate.template());
    }

    @Test
    void linesWithOnlyDifferentNumbersShareATemplate() {
        Assertions.assertEquals(LineTemplate.of("Tick 5 of 7").template(), LineTemplate.of("Tick 80 of 90").template());
    }

    @Test
    void lineWithoutDigitsIsTheTemplateItself() {
        LineTemplate lineTemplate = LineTemplate.of("Welcome!");
        Assertions.assertEquals("Welcome!", lineTemplate.template());
        Assertions.assertEquals("Bienvenido!", lineTemplate.restore("Bienvenido!").orElseThrow());
    }

    @Test
    void restoreReadsSentinelsByPositionAndKeepsTheOriginalNumbers() {
        LineTemplate lineTemplate = LineTemplate.of("Online: 12 of 340");
        Assertions.assertEquals("En línea: 12 de 340", lineTemplate.restore("En línea: 9000000 de 9000001").orElseThrow());
        Assertions.assertEquals("340 de 12 en línea", lineTemplate.restore("9000001 de 9000000 en línea").orElseThrow());
    }

    @Test
    void restoreFailsWhenASentinelIsLost() {
        LineTemplate lineTemplate = LineTemplate.of("Online: 12 of 340");
        Assertions.assertTrue(lineTemplate.restore("En línea: 9000000 de 340").isEmpty());
    }

    @Test
    void restoreLeavesUnknownNumbersAlone() {
        LineTemplate lineTemplate = LineTemplate.of("Ping 30ms");
        Assertions.assertEquals("Pingo 30ms 2024", lineTemplate.restore("Pingo 9000000ms 2024").orElseThrow());
    }

    @Test
    void restoreHandlesAVeryLongDigitRunAsNotASentinel() {
        LineTemplate lineTemplate = LineTemplate.of("x 1");
        Assertions.assertTrue(lineTemplate.restore("x 123456789012345678901234").isEmpty());
    }


    @Test
    void styledRunsShareOneSentinelCountAcrossTheLine() {
        LineTemplate lineTemplate = LineTemplate.of(List.of("Ping: ", "15ms", " - TPS: ", "20.0"));
        Assertions.assertEquals(List.of("Ping: ", "9000000ms", " - TPS: ", "9000001.9000002"), lineTemplate.templatedRuns());
    }

    @Test
    void restoreRunsPutsEachRunsOriginalNumbersBack() {
        LineTemplate lineTemplate = LineTemplate.of(List.of("Ping: ", "15ms", " - TPS: ", "20.0"));
        Assertions.assertEquals(List.of("Ping: ", "15ms", " - TPS: ", "20.0"),
                lineTemplate.restore(List.of("Ping: ", "9000000ms", " - TPS: ", "9000001.9000002")).orElseThrow());
    }

    @Test
    void restoreRunsFailsWhenASentinelIsLostOrTheRunCountDiffers() {
        LineTemplate lineTemplate = LineTemplate.of(List.of("Ping: ", "15ms"));
        Assertions.assertTrue(lineTemplate.restore(List.of("Ping: ", "ms")).isEmpty());
        Assertions.assertTrue(lineTemplate.restore(List.of("Ping: 9000000ms")).isEmpty());
    }
}
