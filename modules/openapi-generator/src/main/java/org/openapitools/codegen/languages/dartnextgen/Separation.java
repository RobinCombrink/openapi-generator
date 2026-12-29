package org.openapitools.codegen.languages.dartnextgen;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.openapitools.codegen.utils.ModelUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@SuppressWarnings("rawtypes")
final class Separation {

    private final OpenAPI openAPI;

    Separation(OpenAPI openAPI) {
        this.openAPI = openAPI;
    }

    void run() {
        Operations.all(openAPI).forEach(this::takeSharedParameters);
        Components components = openAPI.getComponents();
        components.getSchemas().replaceAll((key, schema) -> (Schema) SchemaCopy.deep(schema));
        components.getSchemas().forEach((key, schema) -> dropPartsLeadingTo(key, schema));
        if (components.getParameters() != null) {
            components.getParameters().replaceAll((key, parameter) -> copyOf(parameter));
        }
        if (components.getRequestBodies() != null) {
            components.getRequestBodies().replaceAll((key, body) -> copyOf(body));
        }
        if (components.getResponses() != null) {
            components.getResponses().replaceAll((key, response) -> copyOf(response));
        }
        Operations.all(openAPI).forEach(entry -> separate(entry.getOperation()));
        Received.all(openAPI).forEach(message -> separate(message.getOperation()));
        numberRepeatedOperations();
    }

    private void dropPartsLeadingTo(String key, Schema<?> schema) {
        if (schema.getAllOf() != null) {
            schema.getAllOf().removeIf(part -> leadsTo(key, part, new HashSet<>()));
        }
    }

    private boolean leadsTo(String key, Schema<?> part, Set<String> seen) {
        String target = Schemas.keyOf(part);
        if (key.equals(target)) {
            return true;
        }
        if (target != null && !seen.add(target)) {
            return false;
        }
        Schema<?> schema = target == null ? part : openAPI.getComponents().getSchemas().get(target);
        return schema != null && Schemas.parts(schema).stream().anyMatch(inner -> leadsTo(key, inner, seen));
    }

    private void numberRepeatedOperations() {
        Set<String> used = new HashSet<>();
        for (Operations.Entry entry : Operations.all(openAPI)) {
            String id = entry.getOperation().getOperationId();
            if (id == null) {
                continue;
            }
            String unique = id;
            for (int number = 0; !used.add(unique); number++) {
                unique = id + "_" + number;
            }
            entry.getOperation().setOperationId(unique);
        }
    }

    private void takeSharedParameters(Operations.Entry entry) {
        List<Parameter> shared = entry.getPathItem().getParameters();
        if (shared == null) {
            return;
        }
        Operation operation = entry.getOperation();
        List<Parameter> own = operation.getParameters() == null ? List.of() : operation.getParameters();
        List<Parameter> all = shared.stream()
                .filter(parameter -> own.stream().noneMatch(other -> areSame(parameter, other)))
                .collect(Collectors.toCollection(ArrayList::new));
        all.addAll(own);
        operation.setParameters(all);
    }

    private boolean areSame(Parameter one, Parameter other) {
        Parameter first = ModelUtils.getReferencedParameter(openAPI, one);
        Parameter second = ModelUtils.getReferencedParameter(openAPI, other);
        return first.getName() != null && first.getName().equals(second.getName())
                && first.getIn() != null && first.getIn().equals(second.getIn());
    }

    private static void separate(Operation operation) {
        if (operation.getParameters() != null) {
            operation.setParameters(operation.getParameters().stream()
                    .map(Separation::copyOf)
                    .collect(Collectors.toCollection(ArrayList::new)));
        }
        if (operation.getRequestBody() != null) {
            operation.setRequestBody(copyOf(operation.getRequestBody()));
        }
        if (operation.getResponses() != null) {
            ApiResponses responses = new ApiResponses();
            operation.getResponses().forEach((status, response) -> responses.addApiResponse(status, copyOf(response)));
            responses.setExtensions(operation.getResponses().getExtensions());
            operation.setResponses(responses);
        }
    }

    private static Parameter copyOf(Parameter source) {
        Parameter copy = new Parameter()
                .name(source.getName())
                .in(source.getIn())
                .description(source.getDescription())
                .required(source.getRequired())
                .deprecated(source.getDeprecated())
                .allowEmptyValue(source.getAllowEmptyValue())
                .style(source.getStyle())
                .explode(source.getExplode())
                .allowReserved(source.getAllowReserved())
                .schema(source.getSchema() == null ? null : SchemaCopy.deep(source.getSchema()))
                .examples(source.getExamples())
                .content(copyOf(source.getContent()));
        copy.set$ref(source.get$ref());
        copy.setExample(source.getExample());
        copy.setExtensions(source.getExtensions());
        return copy;
    }

    private static RequestBody copyOf(RequestBody source) {
        RequestBody copy = new RequestBody()
                .description(source.getDescription())
                .required(source.getRequired())
                .content(copyOf(source.getContent()));
        copy.set$ref(source.get$ref());
        copy.setExtensions(source.getExtensions());
        return copy;
    }

    private static ApiResponse copyOf(ApiResponse source) {
        ApiResponse copy = new ApiResponse()
                .description(source.getDescription())
                .headers(source.getHeaders())
                .content(copyOf(source.getContent()));
        copy.setLinks(source.getLinks());
        copy.set$ref(source.get$ref());
        copy.setExtensions(source.getExtensions());
        return copy;
    }

    private static Content copyOf(Content source) {
        if (source == null) {
            return null;
        }
        Content copy = new Content();
        for (Map.Entry<String, MediaType> entry : source.entrySet()) {
            copy.addMediaType(entry.getKey(), entry.getValue() == null ? new MediaType() : copyOf(entry.getValue()));
        }
        return copy;
    }

    private static MediaType copyOf(MediaType source) {
        MediaType copy = new MediaType()
                .schema(source.getSchema() == null ? null : SchemaCopy.deep(source.getSchema()))
                .examples(source.getExamples())
                .encoding(source.getEncoding());
        if (source.getExampleSetFlag()) {
            copy.setExample(source.getExample());
        }
        copy.setExtensions(source.getExtensions());
        return copy;
    }
}
