package org.openapitools.codegen.languages.dartnextgen;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Getter
@Builder(toBuilder = true)
public final class DartModel {

    @Getter
    @RequiredArgsConstructor
    public static final class Entry {
        private final String name;
        private final String value;
        private final List<String> doc;

        public String getNotes() {
            return DartSource.undocumented(doc).replaceAll("\\s+", " ").replace("|", "\\|").trim();
        }

        Entry(String name, String value) {
            this(name, value, List.of());
        }
    }

    @Getter
    public static final class ViewConstructor {
        private final String name;
        private final String own;
        private final List<String> others;
        private final List<String> otherNames;
        private final String pattern;

        ViewConstructor(DartField view, List<DartField> views, List<DartField> fields) {
            List<DartField> rest = views.stream().filter(other -> other != view).collect(Collectors.toList());
            this.name = view.getName();
            this.own = view.getType().getNonNull().getSource() + " this." + view.getName();
            this.others = Stream.concat(rest.stream(), fields.stream()).map(DartField::getFormal).collect(Collectors.toList());
            this.otherNames = rest.stream().map(DartField::getName).collect(Collectors.toList());
            this.pattern = views.stream()
                    .map(other -> other == view ? "final " + name + "?" : "_")
                    .collect(Collectors.joining(", ", "(", views.size() == 1 ? ",)" : ")"));
        }
    }

    @Getter
    @Builder
    public static final class Wrapper {
        private final String name;
        private final DartType type;
        private final String literal;
        private final boolean numbered;
        private final String key;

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

    private final String key;
    private final String name;
    private final String fileName;
    private final List<String> doc;
    private final boolean deprecated;
    private final boolean enumeration;
    private final boolean object;
    private final boolean union;
    private final boolean views;
    private final boolean extensionType;
    private final boolean numbered;

    private final DartType valueType;
    private final List<Entry> values;
    private final Entry unknownValue;

    private final String superclass;
    private final List<String> interfaces;
    private final List<DartField> fields;
    private final List<Entry> constants;
    private final List<Entry> kinds;
    private final DartField kindField;
    private final boolean publicConstructor;
    private final boolean privateConstructor;
    private final boolean superPrivate;
    private final String ownKind;
    private final boolean closed;
    private final String wrappedIn;
    private final String aloneAround;
    private final boolean extended;
    private final boolean constructed;
    private final boolean overridingCopy;
    private final boolean overridingJson;
    private final boolean writtenAsObject;
    private final List<DartField> copied;

    private final String requestName;
    private final List<String> requestParameters;
    private final List<String> requestArguments;
    private final boolean overridingRequest;

    private final List<Case> cases;
    private final String expected;
    private final List<Wrapper> wrappers;
    private final List<DartField> common;
    private final String unknownMember;
    private final List<DartField> memberViews;

    private final List<Entry> limits;
    private final List<String> memberClasses;

    private final String example;
    private final boolean exampleCertain;
    private final boolean holdingFiles;

    public String getJsonType() {
        return writtenAsObject ? "Map<String, Object?>" : "Object?";
    }

    public String getUnknownJson() {
        return writtenAsObject ? "mapOf(decodeJson)(json)" : "json";
    }

    public String getDeclaration() {
        String parent = superclass == null ? "" : " extends " + superclass;
        String implemented = interfaces == null || interfaces.isEmpty() ? "" : " implements " + String.join(", ", interfaces);
        return parent + implemented;
    }

    public String getExpectedLiteral() {
        return DartSource.literal(expected);
    }

    public String getDocumentation() {
        return doc.isEmpty() ? null : DartSource.undocumented(doc);
    }

    public boolean hasMemberClasses() {
        return union;
    }

    public String getMemberList() {
        return memberClasses.stream().map(member -> "`" + member + "`").collect(Collectors.joining(", "));
    }

    public boolean hasListed() {
        return !getListed().isEmpty();
    }

    public List<DartField> getListed() {
        return Stream.of(fields, common, memberViews)
                .filter(group -> group != null)
                .flatMap(List::stream)
                .collect(Collectors.toList());
    }

    public String getEncodedValue() {
        return valueType.encode("value");
    }

    public boolean hasFields() {
        return !fields.isEmpty();
    }

    public boolean hasAsked() {
        return !getAsked().isEmpty();
    }

    public boolean isUnread() {
        return getRead().isEmpty() && getKeeper() == null && !closed && kindField == null;
    }

    public boolean hasRequestParameters() {
        return !requestParameters.isEmpty();
    }

    public String getRequestClass() {
        return requestName.replace("._", "");
    }

    public boolean isReadingUnknown() {
        return !fields.isEmpty() || !common.isEmpty();
    }

    public String getMemberNames() {
        return memberViews.stream().map(view -> view.getType().getNonNull().getSource()).collect(Collectors.joining(", "));
    }

    public List<ViewConstructor> getViewConstructors() {
        return memberViews.stream().map(view -> new ViewConstructor(view, memberViews, fields)).collect(Collectors.toList());
    }

    public boolean isPlainObject() {
        return object && !union && !views;
    }

    private Stream<DartField> known() {
        return fields.stream().filter(field -> !field.isKeepingOthers());
    }

    public DartField getKeeper() {
        return fields == null ? null : fields.stream().filter(DartField::isKeepingOthers).findFirst().orElse(null);
    }

    public String getKeptProperties() {
        return getKeeper() == null ? null : getKeeper().getEncoded();
    }

    public String getKeeperDecoder() {
        return keptValue;
    }

    private final String keptValue;

    public List<DartField> getRead() {
        return known().filter(field -> field != kindField).collect(Collectors.toList());
    }

    public List<DartField> getWritten() {
        return known().collect(Collectors.toList());
    }

    public List<DartField> getAsked() {
        return fields.stream().filter(field -> field != kindField && !field.isFixed()).collect(Collectors.toList());
    }

    public List<String> getPublicParameters() {
        return getAsked().stream()
                .map(privateConstructor ? DartField::getParameter : DartField::getFormal)
                .collect(Collectors.toList());
    }

    public List<DartField> getFixed() {
        return fields.stream().filter(DartField::isFixed).collect(Collectors.toList());
    }

    public boolean isConstant() {
        return fields.stream().noneMatch(DartField::isFixedAtRunTime);
    }

    public List<DartField> getDeclared() {
        return fields.stream().filter(DartField::isDeclared).collect(Collectors.toList());
    }

    public List<String> getInitializers() {
        List<String> initializers = declaredInitializers();
        return superPrivate
                ? Stream.concat(initializers.stream(), Stream.of("super._()")).collect(Collectors.toList())
                : initializers;
    }

    private List<String> declaredInitializers() {
        return fields.stream().map(DartField::getInitializer).filter(text -> text != null).collect(Collectors.toList());
    }

    public String getInitializerList() {
        return getInitializers().isEmpty() ? "" : " : " + String.join(", ", getInitializers());
    }

    public List<DartField> getKept() {
        return fields.stream().filter(field -> !copied.contains(field)).collect(Collectors.toList());
    }

    public boolean isCopyable() {
        return copied != null && !copied.isEmpty();
    }

    public String getKnownKeys() {
        return Stream.concat(constants.stream().map(Entry::getName), known().map(DartField::getKey).map(DartSource::literal))
                .collect(Collectors.joining(", ", "const {", "}"));
    }

    public String getKeyAround() {
        return aloneAround == null ? null : "const {" + aloneAround + "}";
    }

    public String getConstructorName() {
        return privateConstructor ? name + "._" : name;
    }

    public String getOverrideCheck() {
        return extended ? " && other.runtimeType == runtimeType" : "";
    }

    public String getHashSource() {
        List<DartField> compared = compared();
        if (compared.isEmpty()) {
            return "(" + name + ").hashCode";
        }
        String hashes = compared.stream().map(DartField::getHash).collect(Collectors.joining(", "));
        return compared.size() > 1 && compared.size() <= 20 ? "Object.hash(" + hashes + ")" : "Object.hashAll([" + hashes + "])";
    }

    private List<DartField> compared() {
        if (!views) {
            return fields;
        }
        return Stream.concat(fields.stream(), memberViews.stream()).collect(Collectors.toList());
    }

    public List<DartField> getCompared() {
        return compared();
    }

    public String getText() {
        return compared().stream().map(DartField::getText).collect(Collectors.joining(", "));
    }

    public String getLimitsName() {
        String limitsName = name + "Limits";
        return ReservedNames.isClass(limitsName) ? limitsName + "_" : limitsName;
    }

    public boolean isLimited() {
        return limits != null && !limits.isEmpty();
    }

    public String getViewsPattern() {
        return memberViews.stream().map(DartField::getName).collect(Collectors.joining(", ", "(", memberViews.size() == 1 ? ",)" : ")"));
    }
}
