package org.openapitools.codegen.options;

import com.google.common.collect.ImmutableMap;
import org.openapitools.codegen.CodegenConstants;
import org.openapitools.codegen.languages.DartNextgenClientCodegen;

import java.util.Map;

public class DartNextgenClientOptionsProvider implements OptionsProvider {
    public static final String PUB_NAME_VALUE = "garden";
    public static final String PUB_VERSION_VALUE = "1.2.3";
    public static final String PUB_DESCRIPTION_VALUE = "A client of the garden";
    public static final String PUB_HOMEPAGE_VALUE = "https://example.com";
    public static final String PUB_REPOSITORY_VALUE = "https://example.com/garden.git";
    public static final String PUB_PUBLISH_TO_VALUE = "none";

    @Override
    public String getLanguage() {
        return "dart-nextgen";
    }

    @Override
    public Map<String, String> createOptions() {
        return new ImmutableMap.Builder<String, String>()
                .put(CodegenConstants.LIBRARY, DartNextgenClientCodegen.DIO_LIBRARY)
                .put(DartNextgenClientCodegen.PUB_NAME, PUB_NAME_VALUE)
                .put(DartNextgenClientCodegen.PUB_VERSION, PUB_VERSION_VALUE)
                .put(DartNextgenClientCodegen.PUB_DESCRIPTION, PUB_DESCRIPTION_VALUE)
                .put(DartNextgenClientCodegen.PUB_HOMEPAGE, PUB_HOMEPAGE_VALUE)
                .put(DartNextgenClientCodegen.PUB_REPOSITORY, PUB_REPOSITORY_VALUE)
                .put(DartNextgenClientCodegen.PUB_PUBLISH_TO, PUB_PUBLISH_TO_VALUE)
                .put(CodegenConstants.ALLOW_UNICODE_IDENTIFIERS, "true")
                .put(CodegenConstants.ENUM_UNKNOWN_DEFAULT_CASE, "true")
                .put(DartNextgenClientCodegen.ONE_OF_UNKNOWN_DEFAULT_CASE, "true")
                .put(DartNextgenClientCodegen.USE_OPTIONAL, "true")
                .put(DartNextgenClientCodegen.PATCH_ONLY, "true")
                .put(DartNextgenClientCodegen.USE_EXTENSION_TYPES, "true")
                .put(DartNextgenClientCodegen.USE_ONE_OF_FOR_ANY_OF, "true")
                .build();
    }

    @Override
    public boolean isServer() {
        return false;
    }
}
