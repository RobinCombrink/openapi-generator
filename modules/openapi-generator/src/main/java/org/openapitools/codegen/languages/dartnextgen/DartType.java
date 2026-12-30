package org.openapitools.codegen.languages.dartnextgen;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

@EqualsAndHashCode
public abstract class DartType {

    public static final DartType STRING = new Scalar("String", "decodeString", "%s", "'text'");
    public static final DartType BOOL = new Scalar("bool", "decodeBool", "%s", "true");
    public static final DartType INT = new Scalar("int", "decodeInt", "%s", "1");
    public static final DartType NUM = new Scalar("num", "decodeNum", "%s", "1");
    public static final DartType DOUBLE = new Scalar("double", "decodeDouble", "%s", "1.5");
    public static final DartType DATE = new Scalar("DateTime", "decodeDate", "encodeDate(%s)", "DateTime(2024, 1, 31)");
    public static final DartType DATE_TIME = new Scalar("DateTime", "decodeDateTime", "encodeDateTime(%s)", "DateTime.utc(2024, 1, 31, 12)");
    public static final DartType BYTES = new DeepScalar("Uint8List", "decodeBytes", "base64.encode(%s)", "Uint8List.fromList([1, 2, 3])");
    public static final DartType FILE = new Scalar("UploadFile", "decodeUploadFile", "%s", null);
    public static final DartType JSON = new Json();

    public static DartType listOf(DartType item) {
        return new Items("List", "listOf", item);
    }

    public static DartType setOf(DartType item) {
        return new Items("Set", "setOf", item);
    }

    public static DartType mapOf(DartType value) {
        return new MapOf(STRING, value);
    }

    public static DartType mapOf(DartType key, DartType value) {
        return new MapOf(key, value);
    }

    public static DartType tupleOf(List<DartType> positions, int required) {
        return new Tuple(List.copyOf(positions), required);
    }

    public static DartType named(String name) {
        return new Scalar(name, name + ".fromJson", "%s.toJson()", null);
    }

    public static DartType namedOver(String name, DartType held) {
        return held.isComparedDeeply() ? new DeepScalar(name, name + ".fromJson", "%s.toJson()", null) : named(name);
    }

    public static DartType nullable(DartType type) {
        return type.isNullable() ? type : new Nullable(type);
    }

    public abstract String getSource();

    public abstract String getDecoder();

    public abstract String encode(String value);

    abstract String example(UnaryOperator<String> named);

    public boolean isNullable() {
        return false;
    }

    @JsonIgnore
    public DartType getNonNull() {
        return this;
    }

    public boolean isComparedDeeply() {
        return false;
    }

    boolean isTupleOfDeep() {
        return false;
    }

    protected boolean isWrittenAsItIs() {
        return encode("value").equals("value");
    }

    public String equality(String one, String other) {
        if (isTupleOfDeep()) {
            return "deepEquality.equals(" + encode(one) + ", " + encode(other) + ")";
        }
        return isComparedDeeply() ? "deepEquality.equals(" + one + ", " + other + ")" : one + " == " + other;
    }

    public String hash(String value) {
        if (isTupleOfDeep()) {
            return "deepEquality.hash(" + encode(value) + ")";
        }
        return isComparedDeeply() ? "deepEquality.hash(" + value + ")" : value;
    }

    public String toRequest(String value, Map<String, String> requestNames) {
        return value;
    }

    public DartType inRequest(Map<String, String> requestNames) {
        return this;
    }

    @Override
    public String toString() {
        return getSource();
    }

    @EqualsAndHashCode(callSuper = false)
    @RequiredArgsConstructor(access = AccessLevel.PRIVATE)
    private static class Scalar extends DartType {
        private final String source;
        private final String decoder;
        private final String encoding;
        private final String example;

        @Override
        String example(UnaryOperator<String> named) {
            return example == null ? named.apply(source) : example;
        }

        @Override
        public String getSource() {
            return source;
        }

        @Override
        public String getDecoder() {
            return decoder;
        }

        @Override
        public String encode(String value) {
            return encoding.replace("%s", value);
        }

        @Override
        public String toRequest(String value, Map<String, String> requestNames) {
            return requestNames.containsKey(source) ? value + ".toRequest()" : value;
        }

        @Override
        public DartType inRequest(Map<String, String> requestNames) {
            return requestNames.containsKey(source) ? named(requestNames.get(source)) : this;
        }
    }

    private static final class DeepScalar extends Scalar {
        private DeepScalar(String source, String decoder, String encoding, String example) {
            super(source, decoder, encoding, example);
        }

        @Override
        public boolean isComparedDeeply() {
            return true;
        }
    }

    @EqualsAndHashCode(callSuper = false)
    private static final class Json extends DartType {
        @Override
        String example(UnaryOperator<String> named) {
            return "'text'";
        }

        @Override
        public String getSource() {
            return "Object?";
        }

        @Override
        public String getDecoder() {
            return "decodeJson";
        }

        @Override
        public String encode(String value) {
            return value;
        }

        @Override
        public boolean isNullable() {
            return true;
        }

        @Override
        public boolean isComparedDeeply() {
            return true;
        }
    }

    @EqualsAndHashCode(callSuper = false)
    @RequiredArgsConstructor(access = AccessLevel.PRIVATE)
    private static final class Items extends DartType {
        private final String collection;
        private final String decoder;
        private final DartType item;

        @Override
        String example(UnaryOperator<String> named) {
            String value = item.example(named);
            String items = value == null ? "" : value;
            return collection.equals("Set") ? "{" + items + "}" : "[" + items + "]";
        }

        @Override
        public String getSource() {
            return collection + "<" + item.getSource() + ">";
        }

        @Override
        public String getDecoder() {
            return decoder + "(" + item.getDecoder() + ")";
        }

        @Override
        public String encode(String value) {
            if (!item.isWrittenAsItIs()) {
                return "[for (final item in " + value + ") " + item.encode("item") + "]";
            }
            return collection.equals("Set") ? "[..." + value + "]" : value;
        }

        @Override
        public boolean isComparedDeeply() {
            return true;
        }

        @Override
        boolean isTupleOfDeep() {
            return item.isTupleOfDeep();
        }

        @Override
        public String toRequest(String value, Map<String, String> requestNames) {
            boolean isSame = inRequest(requestNames).equals(this);
            String open = collection.equals("Set") ? "{" : "[";
            String close = collection.equals("Set") ? "}" : "]";
            return isSame ? value : open + "for (final item in " + value + ") " + item.toRequest("item", requestNames) + close;
        }

        @Override
        public DartType inRequest(Map<String, String> requestNames) {
            return new Items(collection, decoder, item.inRequest(requestNames));
        }
    }

    @EqualsAndHashCode(callSuper = false)
    @RequiredArgsConstructor(access = AccessLevel.PRIVATE)
    private static final class MapOf extends DartType {
        private final DartType key;
        private final DartType value;

        @Override
        String example(UnaryOperator<String> named) {
            String entry = value.example(named);
            return entry == null ? "{}" : "{" + key.example(named) + ": " + entry + "}";
        }

        @Override
        public String getSource() {
            return "Map<" + key.getSource() + ", " + value.getSource() + ">";
        }

        @Override
        public String getDecoder() {
            return key.equals(STRING)
                    ? "mapOf(" + value.getDecoder() + ")"
                    : "keyedMapOf(" + key.getDecoder() + ", " + value.getDecoder() + ")";
        }

        @Override
        public String encode(String map) {
            return key.isWrittenAsItIs() && value.isWrittenAsItIs()
                    ? map
                    : entries(map, key.encode("key"), value.encode("value"));
        }

        private static String entries(String map, String key, String value) {
            return "{for (final MapEntry(:key, :value) in " + map + ".entries) " + key + ": " + value + "}";
        }

        @Override
        public boolean isComparedDeeply() {
            return true;
        }

        @Override
        boolean isTupleOfDeep() {
            return value.isTupleOfDeep();
        }

        @Override
        public String toRequest(String map, Map<String, String> requestNames) {
            return inRequest(requestNames).equals(this) ? map : entries(map, "key", value.toRequest("value", requestNames));
        }

        @Override
        public DartType inRequest(Map<String, String> requestNames) {
            return new MapOf(key, value.inRequest(requestNames));
        }
    }

    @EqualsAndHashCode(callSuper = false)
    @RequiredArgsConstructor(access = AccessLevel.PRIVATE)
    private static final class Tuple extends DartType {
        private final List<DartType> positions;
        private final int required;

        @Override
        String example(UnaryOperator<String> named) {
            List<String> values = positions.stream().map(position -> position.example(named)).collect(Collectors.toList());
            return values.contains(null) ? null : "(" + String.join(", ", values) + (values.size() == 1 ? ",)" : ")");
        }

        @Override
        public String getSource() {
            List<String> types = new ArrayList<>();
            for (int index = 0; index < positions.size(); index++) {
                types.add(typeAt(index).getSource());
            }
            return "(" + String.join(", ", types) + (types.size() == 1 ? ",)" : ")");
        }

        private DartType typeAt(int index) {
            return index < required ? positions.get(index) : DartType.nullable(positions.get(index));
        }

        @Override
        public String getDecoder() {
            List<String> reads = new ArrayList<>();
            for (int index = 0; index < positions.size(); index++) {
                DartType position = positions.get(index);
                String optional = "maybeAt<" + position.getSource() + ">";
                reads.add("reader." + (index < required ? "at" : optional) + "(" + index + ", " + position.getDecoder() + ")");
            }
            return "tupleOf(" + required + ", (reader) => (" + String.join(", ", reads) + (reads.size() == 1 ? ",))" : "))");
        }

        @Override
        public String encode(String value) {
            List<String> items = new ArrayList<>();
            for (int index = 0; index < positions.size(); index++) {
                String item = value + ".$" + (index + 1);
                items.add(typeAt(index).encode(item));
            }
            String list = "[" + String.join(", ", items) + "]";
            return required == positions.size() ? list : "withoutTrailingNulls(" + list + ", " + required + ")";
        }

        @Override
        boolean isTupleOfDeep() {
            return positions.stream().anyMatch(position -> position.isComparedDeeply() || position.isTupleOfDeep());
        }

        @Override
        public String toRequest(String value, Map<String, String> requestNames) {
            if (inRequest(requestNames).equals(this)) {
                return value;
            }
            List<String> items = new ArrayList<>();
            for (int index = 0; index < positions.size(); index++) {
                items.add(typeAt(index).toRequest(value + ".$" + (index + 1), requestNames));
            }
            return "(" + String.join(", ", items) + (items.size() == 1 ? ",)" : ")");
        }

        @Override
        public DartType inRequest(Map<String, String> requestNames) {
            return new Tuple(positions.stream().map(position -> position.inRequest(requestNames))
                    .collect(Collectors.toUnmodifiableList()), required);
        }
    }

    @EqualsAndHashCode(callSuper = false)
    @RequiredArgsConstructor(access = AccessLevel.PRIVATE)
    private static final class Nullable extends DartType {
        private final DartType type;

        @Override
        String example(UnaryOperator<String> named) {
            String value = type.example(named);
            return value == null ? "null" : value;
        }

        @Override
        public String getSource() {
            return type.getSource() + "?";
        }

        @Override
        public String getDecoder() {
            return "nullable(" + type.getDecoder() + ")";
        }

        @Override
        public String encode(String value) {
            return type.isWrittenAsItIs() ? value : whenPresent(value, type.encode("present"));
        }

        private static String whenPresent(String value, String result) {
            if (result.startsWith("present.") && value.matches("[\\w.$]+")) {
                return value + "?" + result.substring("present".length());
            }
            return "switch (" + value + ") { null => null, final present => " + result + " }";
        }

        @Override
        public boolean isNullable() {
            return true;
        }

        @Override
        @JsonIgnore(false)
        public DartType getNonNull() {
            return type;
        }

        @Override
        public boolean isComparedDeeply() {
            return type.isComparedDeeply();
        }

        @Override
        boolean isTupleOfDeep() {
            return type.isTupleOfDeep();
        }

        @Override
        public String toRequest(String value, Map<String, String> requestNames) {
            return inRequest(requestNames).equals(this) ? value : whenPresent(value, type.toRequest("present", requestNames));
        }

        @Override
        public DartType inRequest(Map<String, String> requestNames) {
            return new Nullable(type.inRequest(requestNames));
        }
    }
}
