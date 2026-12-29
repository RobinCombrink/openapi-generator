package org.openapitools.codegen.languages.dartnextgen;

import lombok.Getter;
import lombok.experimental.SuperBuilder;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Getter
@SuperBuilder(toBuilder = true)
public final class DartObject extends DartClass {

    public abstract static class DartObjectBuilder<C extends DartObject, B extends DartObjectBuilder<C, B>> extends DartClassBuilder<C, B> {
    }

    private final List<Entry> constants;
    private final List<Entry> kinds;
    private final DartField kindField;
    private final String ownKind;
    private final boolean publicConstructor;
    private final boolean privateConstructor;
    private final boolean superPrivate;
    private final boolean closed;
    private final String wrappedIn;
    private final String aloneAround;
    private final boolean extended;
    private final boolean overridingCopy;
    private final List<DartField> copied;

    private final String requestName;
    private final List<String> requestParameters;
    private final List<String> requestArguments;
    private final boolean overridingRequest;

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
        return requestName.replace("._", "");
    }

    public String getOverrideCheck() {
        return extended ? " && other.runtimeType == runtimeType" : "";
    }
}
