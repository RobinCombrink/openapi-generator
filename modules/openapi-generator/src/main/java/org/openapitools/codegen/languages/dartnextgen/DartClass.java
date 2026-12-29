package org.openapitools.codegen.languages.dartnextgen;

import lombok.Getter;
import lombok.experimental.SuperBuilder;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Getter
@SuperBuilder(toBuilder = true)
public abstract class DartClass extends DartModel {

    public abstract static class DartClassBuilder<C extends DartClass, B extends DartClassBuilder<C, B>> extends DartModelBuilder<C, B> {
    }

    private final String superclass;
    private final List<String> interfaces;
    private final List<DartField> fields;
    private final boolean overridingJson;

    DartClass(DartClassBuilder<?, ?> builder) {
        super(builder);
        this.superclass = builder.superclass;
        this.interfaces = builder.interfaces;
        this.fields = builder.fields;
        this.overridingJson = builder.overridingJson;
    }

    public String getDeclaration() {
        String parent = superclass == null ? "" : " extends " + superclass;
        String implemented = interfaces.isEmpty() ? "" : " implements " + String.join(", ", interfaces);
        return parent + implemented;
    }

    public boolean hasFields() {
        return !fields.isEmpty();
    }

    @Override
    public List<DartField> getListed() {
        return fields;
    }

    private Stream<DartField> known() {
        return fields.stream().filter(field -> !field.isKeepingOthers());
    }

    public DartField getKeeper() {
        return fields.stream().filter(DartField::isKeepingOthers).findFirst().orElse(null);
    }

    public String getKeptProperties() {
        return getKeeper() == null ? null : getKeeper().getEncoded();
    }

    public List<DartField> getRead() {
        return getWritten();
    }

    public List<DartField> getWritten() {
        return known().collect(Collectors.toList());
    }

    public List<DartField> getDeclared() {
        return fields.stream().filter(DartField::isDeclared).collect(Collectors.toList());
    }

    Stream<String> initializers() {
        return fields.stream().map(DartField::getInitializer).filter(text -> text != null);
    }

    public String getInitializerList() {
        List<String> initializers = initializers().collect(Collectors.toList());
        return initializers.isEmpty() ? "" : " : " + String.join(", ", initializers);
    }

    Stream<String> knownKeyLiterals() {
        return known().map(DartField::getKey).map(DartSource::literal);
    }

    public String getKnownKeys() {
        return knownKeyLiterals().collect(Collectors.joining(", ", "const {", "}"));
    }

    public List<DartField> getCompared() {
        return fields;
    }

    public String getHashSource() {
        List<DartField> compared = getCompared();
        if (compared.isEmpty()) {
            return "(" + getName() + ").hashCode";
        }
        String hashes = compared.stream().map(DartField::getHash).collect(Collectors.joining(", "));
        return compared.size() > 1 && compared.size() <= 20 ? "Object.hash(" + hashes + ")" : "Object.hashAll([" + hashes + "])";
    }

    public String getText() {
        return getCompared().stream().map(DartField::getText).collect(Collectors.joining(", "));
    }
}
