package org.openapitools.codegen.languages.dartnextgen;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.stream.Collectors;

@Getter
@Setter(AccessLevel.PACKAGE)
public final class DartField implements Cloneable {

    static final String DEPRECATED = "@Deprecated('The API marks this as deprecated.')";

    private String name;
    private String key;
    private DartType type;
    @Getter(AccessLevel.NONE)
    private Presence presence;
    private boolean deprecated;
    private List<String> doc;
    private boolean inherited;
    private boolean overriding;
    private boolean widenedCopy;

    @Override
    public DartField clone() {
        try {
            return (DartField) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new IllegalStateException(e);
        }
    }

    public boolean isRequired() {
        return presence.isRequired();
    }

    public boolean isOptional() {
        return presence.isOptional();
    }

    public boolean isKeepingOthers() {
        return getKeeperDecoder() != null;
    }

    public String getKeeperDecoder() {
        return presence.keeperDecoder();
    }

    public String getDefaultValue() {
        return presence.defaultValue();
    }

    public boolean hasDefault() {
        return presence.defaultValue() != null;
    }

    public boolean isFixed() {
        return presence.fixedValue() != null;
    }

    public boolean isDeclared() {
        return !inherited;
    }

    public String getStored() {
        return presence.stored(name);
    }

    public String getDeclaration() {
        return "final " + presence.storedSource(type) + " " + getStored() + ";";
    }

    public String getDefaultGetter() {
        return hasDefault() ? type.getSource() + " get " + name + " => " + getStored() + " ?? " + getDefaultValue() + ";" : null;
    }

    private String requiredOrDeprecated() {
        return presence.isRequiredParameter() ? "required " : deprecation();
    }

    private String deprecation() {
        return deprecated ? DEPRECATED + " " : "";
    }

    public String getParameter() {
        return requiredOrDeprecated() + presence.storedSource(type) + " " + name + presence.parameterDefault();
    }

    public String getFormal() {
        if (inherited) {
            return requiredOrDeprecated() + "super." + name;
        }
        return hasDefault() ? getParameter() : requiredOrDeprecated() + "this." + name + presence.parameterDefault();
    }

    public String getInitializer() {
        return hasDefault() && !inherited ? getStored() + " = " + name : null;
    }

    public String getArgument() {
        return name + ": " + name;
    }

    public String getFixedArgument() {
        String value = presence.fixedValue();
        return name + ": " + (isFixedAtRunTime() ? type.getDecoder() + "(" + value + ")" : value);
    }

    boolean isFixedAtRunTime() {
        return isFixed() && !type.isWrittenAsItIs();
    }

    public String getKeptArgument() {
        return name + ": " + getStored();
    }

    public String getRead() {
        return key == null ? null : presence.read(DartSource.literal(key), type);
    }

    public String getWrite() {
        return key == null ? null : presence.write(DartSource.literal(key), getStored(), type);
    }

    public String getEquality() {
        return type.equality("other." + getStored(), getStored().equals("other") ? "this.other" : getStored());
    }

    public String getHash() {
        return type.hash(getStored());
    }

    private boolean isCopiedAsOptional() {
        return presence.isCopiedAsOptional(type.isNullable() || widenedCopy);
    }

    public String getCopyParameter() {
        if (isCopiedAsOptional()) {
            return deprecation() + "Optional<" + DartType.nullable(type).getSource() + "> " + name + " = const Absent()";
        }
        return deprecation() + presence.source(type) + "? " + name;
    }

    public String getCopyArgument() {
        if (!isCopiedAsOptional()) {
            return name + ": " + name + " ?? " + (hasDefault() ? getStored() : "this." + name);
        }
        return type.isNullable()
                ? name + ": switch (" + name + ") { Present(:final value) => value, Absent() => this." + name + " }"
                : name + ": switch (" + name + ") { Present(:final value?) => value, _ => this." + name + " }";
    }

    public String getEncoded() {
        return type.encode(name);
    }

    public String getNotes() {
        String text = doc == null ? "" : doc.stream().map(line -> line.replaceFirst("^/// ?", "")).collect(Collectors.joining(" "));
        String deprecatedNote = deprecated ? "Deprecated. " : "";
        return (presence.note() + deprecatedNote + text).replace("|", "\\|").trim();
    }

    public String getShownType() {
        return presence.source(type).replace("|", "\\|");
    }

    public String getText() {
        return name + ": $" + (name.contains("$") ? "{" + name + "}" : name);
    }
}
