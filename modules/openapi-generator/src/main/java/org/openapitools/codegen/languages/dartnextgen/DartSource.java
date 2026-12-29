package org.openapitools.codegen.languages.dartnextgen;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class DartSource {

    private static final Pattern CODE_LINK_OR_BRACKET =
            Pattern.compile("`[^`]*`|\\[[^\\[\\]]*](?:\\([^)]*\\)|\\[[^\\[\\]]*])|\\\\?[\\[\\]]");

    private static final Pattern SUM = Pattern.compile("-?\\d+ [+-] \\d+");
    private static final int DOUBLE_PRECISION = 53;

    private DartSource() {
    }

    public static String literal(String text) {
        return "'" + text
                .replace("\\", "\\\\")
                .replace("'", "\\'")
                .replace("$", "\\$")
                .replace("\n", "\\n")
                .replace("\r", "\\r") + "'";
    }

    public static String jsonLiteral(Object value) {
        if (value instanceof com.fasterxml.jackson.databind.JsonNode) {
            return jsonLiteral(io.swagger.v3.core.util.Json.mapper().convertValue(value, Object.class));
        }
        if (value == null || value instanceof Boolean) {
            return String.valueOf(value);
        }
        if (value instanceof Number) {
            return number(new java.math.BigDecimal(value.toString()));
        }
        if (value instanceof java.util.Collection) {
            return ((java.util.Collection<?>) value).stream()
                    .map(DartSource::jsonLiteral)
                    .collect(Collectors.joining(", ", "<Object?>[", "]"));
        }
        if (value instanceof java.util.Map) {
            return ((java.util.Map<?, ?>) value).entrySet().stream()
                    .map(entry -> literal(String.valueOf(entry.getKey())) + ": " + jsonLiteral(entry.getValue()))
                    .collect(Collectors.joining(", ", "<String, Object?>{", "}"));
        }
        return literal(textOf(value));
    }

    static String number(java.math.BigDecimal value) {
        String digits = value.stripTrailingZeros().toPlainString();
        if (digits.contains(".")) {
            return digits;
        }
        return isInt(value) ? wholeNumber(value.toBigInteger()) : digits + ".0";
    }

    private static String wholeNumber(java.math.BigInteger value) {
        java.math.BigInteger magnitude = value.abs();
        int surplus = Math.max(0, magnitude.bitLength() - DOUBLE_PRECISION);
        java.math.BigInteger exact = magnitude.shiftRight(surplus).shiftLeft(surplus);
        String sign = value.signum() < 0 ? "-" : "";
        return exact.equals(magnitude)
                ? sign + exact
                : sign + exact + (value.signum() < 0 ? " - " : " + ") + magnitude.subtract(exact);
    }

    static String patternOf(String literal) {
        return SUM.matcher(literal).matches() ? "const (" + literal + ")" : literal;
    }

    static boolean isInt(java.math.BigDecimal value) {
        return value.stripTrailingZeros().scale() <= 0 && value.toBigInteger().bitLength() < Long.SIZE;
    }

    static String undocumented(List<String> doc) {
        return doc.stream().map(line -> line.replaceFirst("^/// ?", "")).collect(Collectors.joining("\n"));
    }

    static String textOf(Object value) {
        if (value instanceof java.util.Date) {
            return dayOf((java.util.Date) value, ZoneId.systemDefault());
        }
        if (value instanceof byte[]) {
            return java.util.Base64.getEncoder().encodeToString((byte[]) value);
        }
        return value instanceof OffsetDateTime
                ? DateTimeFormatter.ISO_OFFSET_DATE_TIME.format((OffsetDateTime) value)
                : String.valueOf(value);
    }

    public static String dayOf(java.util.Date midnight, ZoneId zone) {
        return midnight.toInstant().atZone(zone).toLocalDate().toString();
    }

    public static List<String> docLines(String description) {
        if (description == null || description.isBlank()) {
            return List.of();
        }
        return escapeBrackets(description.strip()).lines()
                .map(line -> line.isBlank() ? "///" : "/// " + line.stripTrailing())
                .collect(Collectors.toList());
    }

    static List<String> paragraphs(java.util.Collection<String> notes) {
        return docLines(notes.stream()
                .filter(note -> note != null && !note.isBlank())
                .map(String::strip)
                .collect(Collectors.joining("\n\n")));
    }

    private static String escapeBrackets(String description) {
        return CODE_LINK_OR_BRACKET.matcher(description).replaceAll(match -> {
            String found = match.group();
            boolean isBareBracket = found.equals("[") || found.equals("]");
            return Matcher.quoteReplacement(isBareBracket ? "\\" + found : found);
        });
    }
}
