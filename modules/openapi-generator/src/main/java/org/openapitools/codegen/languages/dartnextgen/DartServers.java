package org.openapitools.codegen.languages.dartnextgen;

import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.servers.ServerVariable;
import lombok.Builder;
import lombok.Getter;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Getter
public final class DartServers {

    @Getter
    @Builder
    public static final class Variable {
        private final String name;
        private final String enumName;
        private final List<DartModel.Entry> values;
        private final String defaultValue;
        private final List<String> doc;

        public String getParameter() {
            return (enumName == null ? "String" : enumName) + " " + name + " = " + defaultValue;
        }
    }

    @Getter
    @Builder
    public static final class Address {
        private final String name;
        private final String literal;
        private final List<String> doc;
        private final List<Variable> variables;
        private final String template;

        public boolean isVariable() {
            return !variables.isEmpty();
        }
    }

    private final List<Address> addresses = new ArrayList<>();
    private final Set<String> documentAddresses = new LinkedHashSet<>();
    private final List<String> relative = new ArrayList<>();
    private final DartNames names;

    DartServers(List<Server> servers, DartNames names) {
        this.names = names;
        if (servers == null) {
            return;
        }
        NameRegistry registry = new NameRegistry();
        Set<String> taken = new LinkedHashSet<>();
        for (Server server : servers) {
            if (!isAbsolute(server)) {
                relative.add(server.getUrl());
                continue;
            }
            Address address = addressOf(server, taken);
            registry.claim(address.getName(), "server " + server.getUrl(), "a short description in the document");
            addresses.add(address);
            documentAddresses.addAll(combinations(server));
        }
    }

    static boolean isAbsolute(Server server) {
        return server.getUrl() != null && server.getUrl().matches("(?i)^(https?|\\{[^}]+}):?//.*");
    }

    static String filled(Server server) {
        String url = server.getUrl();
        if (server.getVariables() != null) {
            for (Map.Entry<String, ServerVariable> variable : server.getVariables().entrySet()) {
                url = url.replace("{" + variable.getKey() + "}", String.valueOf(variable.getValue().getDefault()));
            }
        }
        return url;
    }

    private static List<String> combinations(Server server) {
        List<String> urls = List.of(server.getUrl());
        if (server.getVariables() == null) {
            return urls;
        }
        for (Map.Entry<String, ServerVariable> variable : server.getVariables().entrySet()) {
            Set<String> values = new LinkedHashSet<>();
            values.add(variable.getValue().getDefault());
            if (variable.getValue().getEnum() != null) {
                values.addAll(variable.getValue().getEnum());
            }
            urls = urls.stream()
                    .flatMap(url -> values.stream().map(value -> url.replace("{" + variable.getKey() + "}", String.valueOf(value))))
                    .collect(Collectors.toList());
        }
        return urls;
    }

    private Address addressOf(Server server, Set<String> taken) {
        String name = nameOf(server);
        for (int number = 2; !taken.add(name); number++) {
            name = nameOf(server) + number;
        }
        String finalName = name;
        Map<String, Variable> variables = new LinkedHashMap<>();
        if (server.getVariables() != null) {
            server.getVariables().forEach((key, variable) -> variables.put(key, variableOf(finalName, key, variable)));
        }
        return Address.builder()
                .name(name)
                .literal(DartSource.literal(filled(server)))
                .doc(DartSource.docLines(server.getDescription()))
                .variables(new ArrayList<>(variables.values()))
                .template(templateOf(server.getUrl(), variables))
                .build();
    }

    private String nameOf(Server server) {
        String description = server.getDescription();
        boolean isShort = description != null && !description.isBlank() && description.trim().split("\\s+").length <= 3;
        if (isShort) {
            return names.fieldName(description.trim().replaceAll("[^A-Za-z0-9]+", "_").replaceAll("_$", ""));
        }
        String host = URI.create(filled(server).replaceAll("[{} ]", "")).getHost();
        return names.fieldName(String.valueOf(host).replaceAll("[^A-Za-z0-9]+", "_"));
    }

    private Variable variableOf(String server, String key, ServerVariable variable) {
        String name = names.fieldName(key);
        if (variable.getEnum() == null || variable.getEnum().isEmpty()) {
            return Variable.builder()
                    .name(name)
                    .values(List.of())
                    .defaultValue(DartSource.literal(String.valueOf(variable.getDefault())))
                    .build();
        }
        boolean isShared = addresses.stream().flatMap(address -> address.getVariables().stream())
                .anyMatch(other -> ("Server" + raised(name)).equals(other.getEnumName()));
        String enumName = "Server" + (isShared ? raised(server) : "") + raised(name);
        List<DartModel.Entry> values = variable.getEnum().stream()
                .map(value -> new DartModel.Entry(names.enumValueName(value, true), DartSource.literal(value)))
                .collect(Collectors.toList());
        String chosen = values.stream()
                .filter(value -> value.getValue().equals(DartSource.literal(String.valueOf(variable.getDefault()))))
                .map(DartModel.Entry::getName)
                .findFirst()
                .orElse(values.get(0).getName());
        return Variable.builder()
                .name(name)
                .enumName(enumName)
                .values(values)
                .defaultValue(enumName + "." + chosen)
                .doc(DartSource.docLines(variable.getDescription()))
                .build();
    }

    private static String raised(String name) {
        return name.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + name.substring(1);
    }

    private static String templateOf(String url, Map<String, Variable> variables) {
        String source = DartSource.literal(url);
        for (Map.Entry<String, Variable> variable : variables.entrySet()) {
            String value = variable.getValue().getName() + (variable.getValue().getEnumName() == null ? "" : ".value");
            source = source.replace("{" + variable.getKey() + "}", "${" + value + "}");
        }
        return source;
    }

    public boolean isListed() {
        return !addresses.isEmpty();
    }
}
