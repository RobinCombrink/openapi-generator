package org.openapitools.codegen.languages.dartnextgen;

import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.servers.ServerVariable;
import lombok.Builder;
import lombok.Getter;
import org.apache.commons.lang3.StringUtils;

import java.net.URI;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;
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

    private static final Pattern HAS_WORD = Pattern.compile("[\\p{L}\\p{N}]");

    private final List<Address> addresses = new ArrayList<>();
    private final Set<String> documentAddresses = new LinkedHashSet<>();
    private final List<String> relative = new ArrayList<>();
    private final Set<String> unlistedDefaults = new LinkedHashSet<>();
    private final DartNames names;

    DartServers(List<Server> servers, DartNames names) {
        this.names = names;
        if (servers == null) {
            return;
        }
        servers.stream().filter(server -> !isAbsolute(server)).forEach(server -> relative.add(server.getUrl()));
        List<Server> absolute = servers.stream().filter(DartServers::isAbsolute).collect(Collectors.toList());
        List<String> serverNames = namesOf(absolute);
        for (int index = 0; index < absolute.size(); index++) {
            addresses.add(addressOf(absolute.get(index), serverNames.get(index)));
            documentAddresses.addAll(combinations(absolute.get(index)));
        }
    }

    private List<String> namesOf(List<Server> servers) {
        List<String> chosen = servers.stream().map(this::nameOf).collect(Collectors.toList());
        for (Function<Server, String> longer : List.<Function<Server, String>>of(
                this::hostName, this::addressName, this::nameWithPort, this::nameWithScheme)) {
            List<String> earlier = List.copyOf(chosen);
            for (int index = 0; index < chosen.size(); index++) {
                if (Collections.frequency(earlier, earlier.get(index)) > 1) {
                    chosen.set(index, longer.apply(servers.get(index)));
                }
            }
        }
        NameRegistry registry = NameRegistry.ofMembers();
        for (int index = 0; index < chosen.size(); index++) {
            registry.claim(chosen.get(index), "server " + servers.get(index).getUrl(), "a description of up to three words");
        }
        registry.refuseClashes();
        return chosen;
    }

    static boolean isAbsolute(Server server) {
        return server.getUrl() != null && server.getUrl().matches("(?i)^(https?|\\{[^}]+}):?//.*");
    }

    static String filled(Server server) {
        String url = server.getUrl();
        if (server.getVariables() != null) {
            for (Map.Entry<String, ServerVariable> variable : server.getVariables().entrySet()) {
                url = url.replace("{" + variable.getKey() + "}", assumedValueOf(variable.getValue()));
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
            Set<String> values = valuesOf(variable.getValue());
            urls = urls.stream()
                    .flatMap(url -> values.stream().map(value -> url.replace("{" + variable.getKey() + "}", String.valueOf(value))))
                    .collect(Collectors.toList());
        }
        return urls;
    }

    private static Set<String> valuesOf(ServerVariable variable) {
        Set<String> values = new LinkedHashSet<>(variable.getEnum() == null ? List.of() : variable.getEnum());
        values.add(assumedValueOf(variable));
        return values;
    }

    private static String assumedValueOf(ServerVariable variable) {
        boolean isListedOnly = variable.getDefault() == null && variable.getEnum() != null && !variable.getEnum().isEmpty();
        return isListedOnly ? variable.getEnum().get(0) : String.valueOf(variable.getDefault());
    }

    private Address addressOf(Server server, String name) {
        Map<String, Variable> variables = new LinkedHashMap<>();
        if (server.getVariables() != null) {
            server.getVariables().forEach((key, variable) -> variables.put(key, variableOf(name, key, variable)));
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
        boolean isShort = description != null && HAS_WORD.matcher(description).find() && description.trim().split("\\s+").length <= 3;
        if (isShort) {
            return nameOf(description);
        }
        return hostName(server);
    }

    private String hostName(Server server) {
        URI address = addressOf(server);
        return nameOf(String.valueOf(address.getHost() == null ? address.getAuthority() : address.getHost()));
    }

    private String addressName(Server server) {
        return nameOf(hostName(server) + "_" + addressOf(server).getPath());
    }

    private String nameWithPort(Server server) {
        URI address = addressOf(server);
        String port = address.getPort() < 0 ? "" : "_" + address.getPort();
        return nameOf(hostName(server) + port + "_" + address.getPath());
    }

    private String nameWithScheme(Server server) {
        return nameOf(StringUtils.defaultString(addressOf(server).getScheme()) + "_" + nameWithPort(server));
    }

    private static URI addressOf(Server server) {
        return URI.create(filled(server).replaceAll("[{} ]", ""));
    }

    private String nameOf(String text) {
        return names.fieldName(text.replaceAll("[^\\p{L}\\p{N}]+", "_").replaceAll("^_|_$", ""));
    }

    private Variable variableOf(String server, String key, ServerVariable variable) {
        String name = names.fieldName(key);
        String assumed = assumedValueOf(variable);
        if (variable.getEnum() == null || variable.getEnum().isEmpty()) {
            return Variable.builder()
                    .name(name)
                    .values(List.of())
                    .defaultValue(DartSource.literal(assumed))
                    .build();
        }
        if (!variable.getEnum().contains(assumed)) {
            unlistedDefaults.add("The default `" + assumed + "` of the server variable `" + key
                    + "` is not in its enum, and was added to it.");
        }
        boolean isShared = addresses.stream().flatMap(address -> address.getVariables().stream())
                .anyMatch(other -> ("Server" + StringUtils.capitalize(name)).equals(other.getEnumName()));
        String enumName = "Server" + (isShared ? StringUtils.capitalize(server) : "") + StringUtils.capitalize(name);
        NameRegistry registry = NameRegistry.ofMembers();
        List<DartModel.Entry> values = new ArrayList<>();
        for (String value : valuesOf(variable)) {
            String valueName = names.enumValueName(value, true);
            registry.claim(valueName, "value " + value + " of the server variable " + key,
                    "--enum-name-mappings '" + value + "=otherName'");
            values.add(new DartModel.Entry(valueName, DartSource.literal(value)));
        }
        registry.refuseClashes();
        return Variable.builder()
                .name(name)
                .enumName(enumName)
                .values(values)
                .defaultValue(enumName + "." + names.enumValueName(assumed, true))
                .doc(DartSource.docLines(variable.getDescription()))
                .build();
    }

    private static String templateOf(String url, Map<String, Variable> variables) {
        String source = DartSource.literal(url);
        for (Map.Entry<String, Variable> variable : variables.entrySet()) {
            String value = variable.getValue().getName() + (variable.getValue().getEnumName() == null ? "" : ".value");
            source = source.replace("{" + variable.getKey() + "}", "${" + value + "}");
        }
        return source.replaceAll("\\$\\{(\\w+)}(?!\\w)", "\\$$1");
    }

    public boolean isListed() {
        return !addresses.isEmpty();
    }
}
