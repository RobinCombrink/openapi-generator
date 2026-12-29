package org.openapitools.codegen.languages.dartnextgen;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.links.Link;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import lombok.RequiredArgsConstructor;

import java.util.Map;

@RequiredArgsConstructor(staticName = "of")
final class Resolver {

    private final OpenAPI openAPI;

    RequestBody requestBody(RequestBody body) {
        return body == null ? null : follow(body, body.get$ref(), components().getRequestBodies());
    }

    ApiResponse response(ApiResponse response) {
        return follow(response, response.get$ref(), components().getResponses());
    }

    Parameter parameter(Parameter parameter) {
        return follow(parameter, parameter.get$ref(), components().getParameters());
    }

    Header header(Header header) {
        return follow(header, header.get$ref(), components().getHeaders());
    }

    Link link(Link link) {
        return follow(link, link.get$ref(), components().getLinks());
    }

    private Components components() {
        return openAPI.getComponents() == null ? new Components() : openAPI.getComponents();
    }

    private static <T> T follow(T part, String ref, Map<String, T> shared) {
        if (ref == null || shared == null) {
            return part;
        }
        return shared.getOrDefault(ref.substring(ref.lastIndexOf('/') + 1), part);
    }
}
