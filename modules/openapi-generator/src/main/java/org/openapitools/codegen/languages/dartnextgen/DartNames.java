package org.openapitools.codegen.languages.dartnextgen;

import io.swagger.v3.oas.models.media.Schema;

import java.util.Map;

public interface DartNames {

    void useGivenNames(Map<String, String> namesByKey);

    String modelName(String key);

    String modelFileName(String key);

    String className(String name);

    String fieldName(String property);

    String headerName(String header);

    String enumValueName(String value, boolean isText);

    String operationName(String operationId);

    String parameterName(String name);

    String apiName(String tag);

    String apiFileName(String tag);

    String mappedType(Schema<?> schema);

    String mappedSchema(String key);

    boolean isMapped(String key);
}
