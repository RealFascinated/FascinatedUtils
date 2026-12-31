package cc.fascinated.fascinatedutils.updater.verify;

import java.util.List;

/**
 * A Fabric-style version requirement such as {@code 26.3}, {@code >=25} or {@code >=26.1 <=26.3}. Every
 * space-separated comparator must hold. A bare version matches only the same version, and a requirement that cannot be
 * parsed matches nothing, so a malformed requirement fails closed.
 *
 * @param expression the requirement text from a {@code fabric.mod.json} {@code depends} entry
 */
public record VersionRange(String expression) {

    /**
     * Checks whether a version satisfies every comparator of this requirement.
     *
     * @param version the version to test, such as {@code 26.3} or {@code 25}
     * @return true if the version satisfies the requirement
     */
    public boolean matches(String version) {
        try {
            for (String term : expression.trim().split("\\s+")) {
                if (!termMatches(term, version)) {
                    return false;
                }
            }
            return true;
        } catch (NumberFormatException exception) {
            return false;
        }
    }

    /**
     * Checks one comparator such as {@code >=25}. {@code *} matches any version.
     *
     * @param term    the comparator text
     * @param version the version to test
     * @return true if the version satisfies the comparator
     * @throws NumberFormatException if a version segment is not numeric
     */
    private static boolean termMatches(String term, String version) {
        if (term.equals("*")) {
            return true;
        }
        String operator = List.of(">=", "<=", ">", "<", "=").stream()
                .filter(term::startsWith)
                .findFirst()
                .orElse("");
        int comparison = compareVersions(version, term.substring(operator.length()));
        return switch (operator) {
            case ">=" -> comparison >= 0;
            case "<=" -> comparison <= 0;
            case ">" -> comparison > 0;
            case "<" -> comparison < 0;
            default -> comparison == 0;
        };
    }

    /**
     * Compares two dotted numeric versions, treating missing trailing segments as zero so {@code 26.3} equals
     * {@code 26.3.0}.
     *
     * @param left  the first version
     * @param right the second version
     * @return a negative number, zero, or a positive number as {@code left} sorts before, equal to, or after {@code right}
     * @throws NumberFormatException if a segment is not numeric
     */
    private static int compareVersions(String left, String right) {
        String[] leftSegments = left.split("\\.", -1);
        String[] rightSegments = right.split("\\.", -1);
        int segmentCount = Math.max(leftSegments.length, rightSegments.length);
        for (int index = 0; index < segmentCount; index++) {
            long leftNumber = index < leftSegments.length ? Long.parseLong(leftSegments[index]) : 0;
            long rightNumber = index < rightSegments.length ? Long.parseLong(rightSegments[index]) : 0;
            int comparison = Long.compare(leftNumber, rightNumber);
            if (comparison != 0) {
                return comparison;
            }
        }
        return 0;
    }
}
