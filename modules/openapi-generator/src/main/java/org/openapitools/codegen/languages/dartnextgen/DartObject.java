package org.openapitools.codegen.languages.dartnextgen;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Getter
@Setter(AccessLevel.PACKAGE)
public final class DartObject extends DartClass {

    private List<Entry> constants;
    private List<Entry> kinds;
    private DartField kindField;
    private String ownKind;
    private boolean publicConstructor;
    private boolean privateConstructor;
    private boolean superPrivate;
    private boolean closed;
    private String wrappedIn;
    private String aloneAround;
    private boolean extended;
    private boolean overridingCopy;
    private List<DartField> copied;

    private String requestName;
    private List<String> requestParameters;
    private List<String> requestArguments;
    private boolean overridingRequest;

    @Override
    public boolean isObject() {
        return true;
    }

    @Override
    String exampleFrom(Examples examples) {
        return publicConstructor
                ? examples.construct(getName(), List.of(), getAsked())
                : examples.firstOf(kinds.stream().map(Entry::getName));
    }

    public boolean hasAsked() {
        return !getAsked().isEmpty();
    }

    public List<DartField> getAsked() {
        return getFields().stream().filter(field -> field != kindField && !field.isFixed()).collect(Collectors.toList());
    }

    public List<String> getPublicParameters() {
        return getAsked().stream()
                .map(privateConstructor ? DartField::getParameter : DartField::getFormal)
                .collect(Collectors.toList());
    }

    public List<DartField> getFixed() {
        return getFields().stream().filter(DartField::isFixed).collect(Collectors.toList());
    }

    public boolean isConstant() {
        return getFields().stream().noneMatch(DartField::isFixedAtRunTime);
    }

    public String getConstructorName() {
        return privateConstructor ? getName() + "._" : getName();
    }

    @Override
    Stream<String> initializers() {
        return superPrivate ? Stream.concat(super.initializers(), Stream.of("super._()")) : super.initializers();
    }

    public boolean isUnread() {
        return getRead().isEmpty() && getKeeper() == null && !closed && kindField == null;
    }

    @Override
    public List<DartField> getRead() {
        return super.getRead().stream().filter(field -> field != kindField).collect(Collectors.toList());
    }

    @Override
    Stream<String> knownKeyLiterals() {
        return Stream.concat(constants.stream().map(Entry::getName), super.knownKeyLiterals());
    }

    public String getKeyAround() {
        return aloneAround == null ? null : "const {" + aloneAround + "}";
    }

    public boolean isCopyable() {
        return !copied.isEmpty();
    }

    public List<DartField> getKept() {
        return getFields().stream().filter(field -> !copied.contains(field)).collect(Collectors.toList());
    }

    public boolean hasRequestParameters() {
        return !requestParameters.isEmpty();
    }

    public String getRequestClass() {
        return requestName == null ? null : requestName.replace("._", "");
    }

    public String getOverrideCheck() {
        return extended ? " && other.runtimeType == runtimeType" : "";
    }
}
