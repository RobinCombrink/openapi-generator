package org.openapitools.codegen.languages.dartnextgen;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Getter
@SuperBuilder(toBuilder = true)
public final class DartUnion extends DartClass {

    @Getter
    @Builder
    public static final class Wrapper {
        private final String name;
        private final DartType type;
        private final String literal;
        private final boolean numbered;
        private final String key;

        String exampleFrom(Examples examples) {
            return literal == null
                    ? Examples.within(examples.of(type), value -> name + "(" + value + ")")
                    : name + "()";
        }

        public String getLiteralText() {
            return DartSource.literal(literal);
        }

        public String getEncoded() {
            return type.encode("value");
        }

        public String getEquality() {
            return type.equality("other.value", "value");
        }

        public String getHash() {
            return type.hash("value") + (type.isComparedDeeply() ? "" : ".hashCode");
        }
    }

    @Getter
    @RequiredArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class Case {
        private final String pattern;
        private final String result;
        private final boolean tried;
        private final String subject;
        private final String location;
        private final List<Entry> values;
        private final String expected;
        private final String unlisted;

        static Case decodedBy(String pattern, String result) {
            return new Case(pattern, result, false, null, null, null, null, null);
        }

        static Case triedWith(String pattern, String result) {
            return new Case(pattern, result, true, null, null, null, null, null);
        }

        static Case toldApart(String pattern, String subject, String location, List<Entry> values, String expected, String unlisted) {
            return new Case(pattern, null, false, subject, location, values, expected, unlisted);
        }
    }

    private final List<Case> cases;
    private final String expected;
    private final List<Wrapper> wrappers;
    private final List<String> memberClasses;
    private final List<DartField> common;
    private final String unknownMember;
    private final boolean constructed;
    private final boolean writtenAsObject;
    private final boolean superPrivate;

    private final String requestName;
    private final boolean overridingRequest;

    @Override
    public boolean isUnion() {
        return true;
    }

    @Override
    String exampleFrom(Examples examples) {
        if (cases.stream().anyMatch(Case::isTried)) {
            examples.doubt();
        }
        return wrappers.stream()
                .map(wrapper -> wrapper.exampleFrom(examples))
                .filter(example -> example != null)
                .findFirst()
                .orElseGet(() -> examples.firstOf(memberClasses.stream()));
    }

    public String getConstructorName() {
        return superPrivate ? getName() + "._" : getName();
    }

    @Override
    Stream<String> initializers() {
        return superPrivate ? Stream.concat(super.initializers(), Stream.of("super._()")) : super.initializers();
    }

    @Override
    public List<DartField> getListed() {
        return Stream.concat(getFields().stream(), common.stream()).collect(Collectors.toList());
    }

    public String getMemberList() {
        return memberClasses.stream().map(member -> "`" + member + "`").collect(Collectors.joining(", "));
    }

    public boolean isReadingUnknown() {
        return hasFields() || !common.isEmpty();
    }

    public String getJsonType() {
        return writtenAsObject ? "Map<String, Object?>" : "Object?";
    }

    public String getUnknownJson() {
        return writtenAsObject ? "mapOf(decodeJson)(json)" : "json";
    }
}
