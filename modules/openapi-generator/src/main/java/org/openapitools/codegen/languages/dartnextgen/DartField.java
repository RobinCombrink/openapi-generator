package org.openapitools.codegen.languages.dartnextgen;

import lombok.Builder;
import lombok.Getter;

import java.util.List;
import java.util.stream.Collectors;

@Getter
@Builder(toBuilder = true)
public final class DartField {

    static final String DEPRECATED = "@Deprecated('The API marks this as deprecated.')";

    private final String name;
    private final String key;
    private final DartType type;
    private final boolean required;
    private final boolean optional;
    private final String defaultValue;
    private final String fixedValue;
    private final boolean deprecated;
    private final List<String> doc;
    private final boolean inherited;
    private final boolean overriding;
    private final boolean widenedCopy;
    private final boolean keepingOthers;

    public boolean hasDefault() {
        return defaultValue != null;
    }

    public boolean isFixed() {
        return fixedValue != null;
    }

    public boolean isDeclared() {
        return !inherited;
    }

    public String getStored() {
        return hasDefault() ? "_" + name : name;
    }

    private String storedSource() {
        if (optional) {
            return "Optional<" + type.getSource() + ">";
        }
        return hasDefault() ? DartType.nullable(type).getSource() : type.getSource();
    }

    public String getDeclaration() {
        return "final " + storedSource() + " " + getStored() + ";";
    }

    public String getDefaultGetter() {
        return hasDefault() ? type.getSource() + " get " + name + " => " + getStored() + " ?? " + defaultValue + ";" : null;
    }

    private boolean isRequiredParameter() {
        return required && !keepingOthers;
    }

    private String requiredOrDeprecated() {
        return isRequiredParameter() ? "required " : deprecation();
    }

    private String deprecation() {
        return deprecated ? DEPRECATED + " " : "";
    }

    private String parameterDefault() {
        if (optional) {
            return " = const Absent()";
        }
        return keepingOthers ? " = const {}" : "";
    }

    public String getParameter() {
        return requiredOrDeprecated() + storedSource() + " " + name + parameterDefault();
    }

    public String getFormal() {
        String required = requiredOrDeprecated();
        if (inherited) {
            return required + "super." + name;
        }
        return hasDefault() ? required + storedSource() + " " + name : required + "this." + name + parameterDefault();
    }

    public String getInitializer() {
        return hasDefault() && !inherited ? getStored() + " = " + name : null;
    }

    public String getArgument() {
        return name + ": " + name;
    }

    public String getFixedArgument() {
        return name + ": " + (isFixedAtRunTime() ? type.getDecoder() + "(" + fixedValue + ")" : fixedValue);
    }

    boolean isFixedAtRunTime() {
        return isFixed() && !type.isWrittenAsItIs();
    }

    public String getKeptArgument() {
        return name + ": " + getStored();
    }

    public String getRead() {
        String literal = DartSource.literal(key);
        if (optional) {
            return "reader.presence(" + literal + ", " + type.getDecoder() + ")";
        }
        String method = required ? "required" : "optional";
        String nullableType = !required && decodesNull() ? "<" + type.getSource() + ">" : "";
        return "reader." + method + nullableType + "(" + literal + ", " + decoder() + ")";
    }

    private boolean decodesNull() {
        return explicitNull || type.getNonNull().getSource().endsWith("?");
    }

    private String decoder() {
        return required || hasDefault() || explicitNull ? type.getDecoder() : type.getNonNull().getDecoder();
    }

    private final boolean explicitNull;

    public String getWrite() {
        String literal = DartSource.literal(key);
        if (optional) {
            return "if (" + getStored() + " case Present(:final value)) " + literal + ": " + type.encode("value");
        }
        if (required) {
            return literal + ": " + type.encode(getStored());
        }
        DartType present = type.getNonNull();
        return present.isWrittenAsItIs()
                ? literal + ": ?" + getStored()
                : "if (" + getStored() + " case final value?) " + literal + ": " + present.encode("value");
    }

    public String getEquality() {
        return type.equality("other." + getStored(), getStored().equals("other") ? "this.other" : getStored());
    }

    public String getHash() {
        return type.hash(getStored());
    }

    private boolean isCopiedAsOptional() {
        return !optional && !hasDefault() && (type.isNullable() || widenedCopy);
    }

    public String getCopyParameter() {
        if (isCopiedAsOptional()) {
            return deprecation() + "Optional<" + DartType.nullable(type).getSource() + "> " + name + " = const Absent()";
        }
        return deprecation() + (optional ? storedSource() : type.getSource()) + "? " + name;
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
        String optionalNote = required ? "" : hasDefault() ? "Optional, `" + defaultValue + "` where left out. " : "Optional. ";
        String deprecatedNote = deprecated ? "Deprecated. " : "";
        return (optionalNote + deprecatedNote + text).replace("|", "\\|").trim();
    }

    public String getShownType() {
        return (optional ? storedSource() : type.getSource()).replace("|", "\\|");
    }

    public String getText() {
        return name + ": $" + (name.contains("$") ? "{" + name + "}" : name);
    }
}
