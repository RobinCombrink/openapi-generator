package org.openapitools.codegen.languages.dartnextgen;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.callbacks.Callback;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.parameters.RequestBody;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

final class Received {

    private Received() {
    }

    @Getter
    @RequiredArgsConstructor(access = AccessLevel.PRIVATE)
    static final class Message {
        private final String kind;
        private final String name;
        private final String key;
        private final String expression;
        private final Operation operation;
        private final Operation sender;

        String describe() {
            List<Parameter> parameters = operation.getParameters() == null ? List.of() : operation.getParameters();
            String headers = parameters.stream()
                    .filter(parameter -> "header".equals(parameter.getIn()))
                    .map(parameter -> "`" + parameter.getName() + "`")
                    .collect(Collectors.joining(", "));
            String from = sender == null ? "" : " of `" + sender.getOperationId() + "`";
            return "Sent by the " + kind + " `" + name + "`" + from + (headers.isEmpty() ? "." : ", with the headers " + headers + ".");
        }
    }

    static List<Message> all(OpenAPI openAPI) {
        List<Message> messages = new ArrayList<>();
        if (openAPI.getWebhooks() != null) {
            openAPI.getWebhooks().forEach((name, item) -> addAll(messages, "webhook", name, null, item, null));
        }
        for (Operations.Entry entry : Operations.all(openAPI)) {
            messages.addAll(callbacksOf(openAPI, entry.getOperation()));
        }
        return messages;
    }

    static List<Message> callbacksOf(OpenAPI openAPI, Operation sender) {
        List<Message> messages = new ArrayList<>();
        if (sender.getCallbacks() == null) {
            return messages;
        }
        for (Map.Entry<String, Callback> entry : sender.getCallbacks().entrySet()) {
            Callback callback = resolve(openAPI, entry.getValue());
            callback.forEach((expression, item) -> addAll(messages, "callback", entry.getKey(), expression, item, sender));
        }
        return messages;
    }

    static void describeBodies(OpenAPI openAPI, Schemas schemas) {
        Resolver resolver = Resolver.of(openAPI);
        Map<String, Set<String>> notes = new LinkedHashMap<>();
        for (Message message : all(openAPI)) {
            RequestBody body = resolver.requestBody(message.getOperation().getRequestBody());
            if (body == null || body.getContent() == null) {
                continue;
            }
            for (MediaType mediaType : body.getContent().values()) {
                String key = mediaType.getSchema() == null ? null : schemas.classKey(mediaType.getSchema());
                if (key != null) {
                    notes.computeIfAbsent(key, any -> new LinkedHashSet<>()).add(message.describe());
                }
            }
        }
        notes.forEach((key, sources) -> {
            Schema<?> body = schemas.components().get(key);
            List<String> all = new ArrayList<>(Notes.given(body));
            all.addAll(sources);
            Schemas.extend(body, Schemas.NOTES, all);
        });
    }

    private static Callback resolve(OpenAPI openAPI, Callback callback) {
        String ref = callback.get$ref();
        if (ref == null || openAPI.getComponents() == null || openAPI.getComponents().getCallbacks() == null) {
            return callback;
        }
        return openAPI.getComponents().getCallbacks().getOrDefault(ref.substring(ref.lastIndexOf('/') + 1), callback);
    }

    private static void addAll(List<Message> messages, String kind, String name, String expression, PathItem item, Operation sender) {
        Map<PathItem.HttpMethod, Operation> operations = item.readOperationsMap();
        operations.forEach((method, operation) -> {
            String suffix = operations.size() == 1 ? "" : "_" + method.name().toLowerCase(Locale.ROOT);
            messages.add(new Message(kind, name + suffix, name + suffix + "_" + kind, expression, operation, sender));
        });
    }
}
