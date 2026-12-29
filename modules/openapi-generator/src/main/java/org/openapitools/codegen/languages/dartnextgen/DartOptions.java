package org.openapitools.codegen.languages.dartnextgen;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public final class DartOptions {
    private String enumUnknownDefaultCaseName;
    private boolean oneOfUnknownDefaultCase;
    private boolean useExtensionTypes;
    private boolean useOptional;
    private boolean patchOnly;
    private boolean useEnumExtension;
    private boolean sortParamsByRequiredFlag;
    private boolean sortModelPropertiesByRequiredFlag;
    private boolean ensureUniqueParams;
    private boolean prependFormOrBodyParameters;
    private boolean disallowAdditionalPropertiesIfNotPresent;
}
