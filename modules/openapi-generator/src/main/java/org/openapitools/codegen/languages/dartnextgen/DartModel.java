package org.openapitools.codegen.languages.dartnextgen;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.util.List;

@Getter
@SuperBuilder(toBuilder = true)
public abstract class DartModel {

    public abstract static class DartModelBuilder<C extends DartModel, B extends DartModelBuilder<C, B>> {
    }

    @Getter
    @RequiredArgsConstructor
    public static final class Entry {
        private final String name;
        private final String value;
        private final List<String> doc;

        public String getPattern() {
            return DartSource.patternOf(value);
        }

        public String getNotes() {
            return DartSource.undocumented(doc).replaceAll("\\s+", " ").replace("|", "\\|").trim();
        }

        Entry(String name, String value) {
            this(name, value, List.of());
        }
    }

    private final String key;
    private final String name;
    private final String fileName;
    private final List<String> doc;
    private final boolean deprecated;
    private final boolean numbered;
    private final List<Entry> limits;

    private final String example;
    private final boolean exampleCertain;
    private final boolean holdingFiles;

    DartModel(DartModelBuilder<?, ?> builder) {
        this.key = builder.key;
        this.name = builder.name;
        this.fileName = builder.fileName;
        this.doc = builder.doc;
        this.deprecated = builder.deprecated;
        this.numbered = builder.numbered;
        this.limits = builder.limits;
        this.example = builder.example;
        this.exampleCertain = builder.exampleCertain;
        this.holdingFiles = builder.holdingFiles;
    }

    abstract DartModelBuilder<?, ?> toBuilder();

    abstract String exampleFrom(Examples examples);

    public boolean isEnumeration() {
        return false;
    }

    public boolean isExtensionType() {
        return false;
    }

    public boolean isObject() {
        return false;
    }

    public boolean isUnion() {
        return false;
    }

    public boolean isViews() {
        return false;
    }

    public String getDocumentation() {
        return doc.isEmpty() ? null : DartSource.undocumented(doc);
    }

    public boolean hasListed() {
        return !getListed().isEmpty();
    }

    public List<DartField> getListed() {
        return List.of();
    }

    public String getLimitsName() {
        String limitsName = name + "Limits";
        return ReservedNames.isClass(limitsName) ? limitsName + "_" : limitsName;
    }

    public boolean isLimited() {
        return !limits.isEmpty();
    }
}
