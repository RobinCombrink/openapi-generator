package org.openapitools.codegen.languages.dartnextgen;

import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class AsciiWords {

    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}]+");
    private static final Pattern ASCII = Pattern.compile("[A-Za-z0-9]");

    private AsciiWords() {
    }

    public static String of(String name) {
        return WORD.matcher(name).replaceAll(word -> ASCII.matcher(word.group()).find() ? word.group() : spelled(word.group()));
    }

    public static String numbered(int symbol) {
        return "symbol" + symbol;
    }

    static String comparable(String name) {
        return of(name).replaceAll("[^A-Za-z0-9]", "").toLowerCase(Locale.ROOT);
    }

    private static String spelled(String word) {
        return word.codePoints().mapToObj(AsciiWords::numbered).collect(Collectors.joining("_"));
    }
}
