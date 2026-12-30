package org.openapitools.codegen.languages.dartnextgen;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter(AccessLevel.PACKAGE)
public abstract class DartModel {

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

    private String key;
    private String name;
    private String fileName;
    private List<String> doc;
    private boolean deprecated;
    private boolean numbered;
    private List<Entry> limits;

    private String example;
    private boolean exampleCertain;
    private boolean holdingFiles;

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
