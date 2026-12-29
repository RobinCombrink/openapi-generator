package org.openapitools.codegen.languages.dartnextgen;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

abstract class Presence {

    private Presence() {
    }

    static Presence required() {
        return new Required();
    }

    static Presence fixed(String value) {
        return new Fixed(value);
    }

    static Presence keepingOthers(String decoder) {
        return new KeepingOthers(decoder);
    }

    static Presence defaulted(String value) {
        return new Defaulted(value);
    }

    static Presence omittable(boolean isNullable) {
        return new Omittable(isNullable);
    }

    static Presence optional() {
        return new Optional();
    }

    abstract String read(String literal, DartType type);

    abstract String write(String literal, String stored, DartType type);

    boolean isRequired() {
        return false;
    }

    boolean isRequiredParameter() {
        return false;
    }

    String keeperDecoder() {
        return null;
    }

    boolean isOptional() {
        return false;
    }

    String fixedValue() {
        return null;
    }

    String defaultValue() {
        return null;
    }

    String stored(String name) {
        return name;
    }

    String source(DartType type) {
        return type.getSource();
    }

    String storedSource(DartType type) {
        return source(type);
    }

    String parameterDefault() {
        return "";
    }

    boolean isCopiedAsOptional(boolean hasNullToTellApart) {
        return hasNullToTellApart;
    }

    String note() {
        return "Optional. ";
    }

    private abstract static class Always extends Presence {

        @Override
        boolean isRequired() {
            return true;
        }

        @Override
        String note() {
            return "";
        }

        @Override
        String read(String literal, DartType type) {
            return "reader.required(" + literal + ", " + type.getDecoder() + ")";
        }

        @Override
        String write(String literal, String stored, DartType type) {
            return literal + ": " + type.encode(stored);
        }
    }

    private static final class Required extends Always {

        @Override
        boolean isRequiredParameter() {
            return true;
        }
    }

    @RequiredArgsConstructor(access = AccessLevel.PRIVATE)
    private static final class Fixed extends Always {
        private final String value;

        @Override
        boolean isRequiredParameter() {
            return true;
        }

        @Override
        String fixedValue() {
            return value;
        }
    }

    @RequiredArgsConstructor(access = AccessLevel.PRIVATE)
    private static final class KeepingOthers extends Always {
        private final String decoder;

        @Override
        String keeperDecoder() {
            return decoder;
        }

        @Override
        String parameterDefault() {
            return " = const {}";
        }
    }

    private abstract static class Omitted extends Presence {

        String readWith(String decoder, String literal, DartType type, boolean decodesNull) {
            String nullableType = decodesNull || type.getNonNull().getSource().endsWith("?") ? "<" + type.getSource() + ">" : "";
            return "reader.optional" + nullableType + "(" + literal + ", " + decoder + ")";
        }

        @Override
        String write(String literal, String stored, DartType type) {
            DartType present = type.getNonNull();
            return present.isWrittenAsItIs()
                    ? literal + ": ?" + stored
                    : "if (" + stored + " case final value?) " + literal + ": " + present.encode("value");
        }
    }

    @RequiredArgsConstructor(access = AccessLevel.PRIVATE)
    private static final class Defaulted extends Omitted {
        private final String value;

        @Override
        String defaultValue() {
            return value;
        }

        @Override
        String stored(String name) {
            return "_" + name;
        }

        @Override
        String storedSource(DartType type) {
            return DartType.nullable(type).getSource();
        }

        @Override
        boolean isCopiedAsOptional(boolean hasNullToTellApart) {
            return false;
        }

        @Override
        String note() {
            return "Optional, `" + value + "` where left out. ";
        }

        @Override
        String read(String literal, DartType type) {
            return readWith(type.getDecoder(), literal, type, false);
        }
    }

    @RequiredArgsConstructor(access = AccessLevel.PRIVATE)
    private static final class Omittable extends Omitted {
        private final boolean isNullable;

        @Override
        String read(String literal, DartType type) {
            return readWith((isNullable ? type : type.getNonNull()).getDecoder(), literal, type, isNullable);
        }
    }

    private static final class Optional extends Presence {

        @Override
        boolean isOptional() {
            return true;
        }

        @Override
        String source(DartType type) {
            return "Optional<" + type.getSource() + ">";
        }

        @Override
        String parameterDefault() {
            return " = const Absent()";
        }

        @Override
        boolean isCopiedAsOptional(boolean hasNullToTellApart) {
            return false;
        }

        @Override
        String read(String literal, DartType type) {
            return "reader.presence(" + literal + ", " + type.getDecoder() + ")";
        }

        @Override
        String write(String literal, String stored, DartType type) {
            return "if (" + stored + " case Present(:final value)) " + literal + ": " + type.encode("value");
        }
    }
}
