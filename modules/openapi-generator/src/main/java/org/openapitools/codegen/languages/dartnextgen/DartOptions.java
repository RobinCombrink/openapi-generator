package org.openapitools.codegen.languages.dartnextgen;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public final class DartOptions {
    private final boolean enumUnknownDefaultCase;
    private final boolean oneOfUnknownDefaultCase;
    private final boolean useExtensionTypes;
    private final boolean useOptional;
    private final boolean patchOnly;
}
