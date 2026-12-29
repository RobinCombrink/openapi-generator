package org.openapitools.codegen.languages.dartnextgen;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityScheme;
import lombok.Builder;
import lombok.Getter;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

@Getter
public final class DartCredentials {

    @Getter
    @Builder
    public static final class Scheme {
        public static final class SchemeBuilder {
        }

        private final String key;
        private final String name;
        private final List<String> doc;
        private final boolean token;
        private final boolean basic;
        private final boolean scoped;
        private final boolean signed;
        private final boolean external;
        private final String placement;
        private final Set<String> alternatives;

        public String getImplemented() {
            return String.join(", ", alternatives.isEmpty()
                    ? List.of(signed ? "ApiSignature" : "ApiCredential")
                    : withSignature());
        }

        private List<String> withSignature() {
            List<String> all = new ArrayList<>(alternatives);
            if (signed) {
                all.add(0, "ApiSignature");
            }
            return all;
        }

        public boolean isRead() {
            return !external && !signed;
        }

        public String getKeyLiteral() {
            return DartSource.literal(key);
        }
    }

    @Getter
    @Builder
    public static final class Pair {
        private final String name;
        private final List<DartApi.Held> members;
        private final Set<String> alternatives;

        public String getImplemented() {
            return alternatives.isEmpty() ? "ApiCredential" : String.join(", ", alternatives);
        }
    }

    private static final String LEFT_TO_THE_CLIENT = "left to the HTTP client";
    private static final String NO_KIND = "the document gives it no kind the specification defines";

    private final Map<String, SecurityScheme> declared = new LinkedHashMap<>();
    private final UnaryOperator<String> className;
    private final RawParts rawParts;
    private final Set<Requirement.Slot> slots = new LinkedHashSet<>();

    DartCredentials(OpenAPI openAPI, UnaryOperator<String> className, RawParts rawParts) {
        this.className = className;
        this.rawParts = rawParts;
        if (openAPI.getComponents() != null && openAPI.getComponents().getSecuritySchemes() != null) {
            openAPI.getComponents().getSecuritySchemes().forEach(this::declare);
        }
    }

    private void declare(String key, SecurityScheme scheme) {
        if (declared.putIfAbsent(key, scheme) == null && scheme.getType() == null) {
            rawParts.add("security scheme " + key, LEFT_TO_THE_CLIENT, NO_KIND);
        }
    }

    Requirement requirementOf(List<io.swagger.v3.oas.models.security.SecurityRequirement> security) {
        if (security != null) {
            security.forEach(alternative -> alternative.keySet().forEach(scheme -> declare(scheme, new SecurityScheme())));
        }
        Requirement requirement = Requirement.of(security, new ArrayList<>(declared.keySet()));
        slots.addAll(requirement.getRequired());
        slots.addAll(requirement.getOptional());
        return requirement;
    }

    String typeOf(Requirement.Slot slot) {
        return slot.getAlternatives().stream().map(this::typeOf).collect(Collectors.joining("Or"));
    }

    private String typeOf(List<String> together) {
        return together.stream().map(className).collect(Collectors.joining("And"));
    }

    String exampleOf(Requirement.Slot slot) {
        List<String> together = slot.getAlternatives().get(0);
        String members = together.stream().map(this::exampleOf).collect(Collectors.joining(", "));
        return together.size() == 1 ? members : typeOf(together) + "(" + members + ")";
    }

    private String exampleOf(String key) {
        Scheme scheme = schemeOf(key, declared.get(key));
        String name = scheme.getName();
        if (scheme.isExternal()) {
            return name + ".addedByHttpClient()";
        }
        if (scheme.isSigned()) {
            return name + "((request) {})";
        }
        if (scheme.isBasic()) {
            return name + "(() => (username: 'user', password: 'password'))";
        }
        return name + (scheme.isScoped() ? "((scopes) => 'credential')" : "(() => 'credential')");
    }

    int placeOf(Requirement.Slot slot) {
        return new ArrayList<>(declared.keySet()).indexOf(slot.getAlternatives().get(0).get(0));
    }

    public List<String> getSealedTypes() {
        return slots.stream().filter(slot -> slot.getAlternatives().size() > 1).map(this::typeOf).distinct().collect(Collectors.toList());
    }

    private Set<String> alternativesWith(List<String> together) {
        return slots.stream()
                .filter(slot -> slot.getAlternatives().size() > 1 && slot.getAlternatives().contains(together))
                .map(this::typeOf)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    public List<Pair> getPairs() {
        return slots.stream()
                .flatMap(slot -> slot.getAlternatives().stream())
                .filter(together -> together.size() > 1)
                .distinct()
                .map(together -> Pair.builder()
                        .name(typeOf(together))
                        .members(together.stream()
                                .map(scheme -> new DartApi.Held(className.apply(scheme), StringUtils.uncapitalize(className.apply(scheme))))
                                .collect(Collectors.toList()))
                        .alternatives(alternativesWith(together))
                        .build())
                .collect(Collectors.toList());
    }

    public List<Scheme> getSchemes() {
        return declared.entrySet().stream().map(entry -> schemeOf(entry.getKey(), entry.getValue())).collect(Collectors.toList());
    }

    public boolean hasSchemes() {
        return !declared.isEmpty();
    }

    public boolean hasBasic() {
        return getSchemes().stream().anyMatch(Scheme::isBasic);
    }

    public boolean hasSigned() {
        return getSchemes().stream().anyMatch(Scheme::isSigned);
    }

    private Scheme schemeOf(String key, SecurityScheme scheme) {
        List<String> notes = new ArrayList<>();
        notes.add(scheme.getDescription());
        Scheme.SchemeBuilder built = Scheme.builder().key(key).name(className.apply(key)).alternatives(alternativesWith(List.of(key)));
        if (scheme.getType() == null) {
            notes.add(RawParts.noteOf(LEFT_TO_THE_CLIENT, NO_KIND));
            return built.external(true).doc(DartSource.paragraphs(notes)).build();
        }
        switch (scheme.getType()) {
            case APIKEY:
                addKey(scheme, built, notes);
                break;
            case HTTP:
                addHttp(scheme, built, notes);
                break;
            case OAUTH2:
            case OPENIDCONNECT:
                built.scoped(true).placement(bearer());
                break;
            default:
                notes.add("Only the HTTP client can present a certificate.");
                built.external(true);
        }
        return built.doc(DartSource.paragraphs(notes)).build();
    }

    private static String bearer() {
        return "places.headers['authorization'] = 'Bearer $credential';";
    }

    private static void addHttp(SecurityScheme scheme, Scheme.SchemeBuilder built, List<String> notes) {
        String kind = String.valueOf(scheme.getScheme()).toLowerCase(Locale.ROOT);
        if (kind.equals("bearer")) {
            built.token(true).placement(bearer());
        } else if (kind.equals("basic")) {
            built.basic(true);
        } else {
            notes.add("The app writes the signer, which is given the finished request and adds headers to it.");
            notes.add(redirectNote());
            built.signed(true);
        }
    }

    private static String redirectNote() {
        return "Where the HTTP client follows a redirect to another host, it sends this along. "
                + "Turn off following redirects to prevent that.";
    }

    private static void addKey(SecurityScheme scheme, Scheme.SchemeBuilder built, List<String> notes) {
        built.token(true);
        switch (scheme.getIn()) {
            case QUERY:
                built.placement("places.query.add(" + interpolated(encoded(scheme.getName()) + "=", "${Uri.encodeComponent(credential)}") + ");");
                break;
            case COOKIE:
                notes.add("A browser ignores a cookie set by code.");
                built.placement("places.cookies.add(" + interpolated(scheme.getName() + "=", "$credential") + ");");
                break;
            default:
                notes.add(redirectNote());
                built.placement("places.headers[" + DartSource.literal(scheme.getName().toLowerCase(Locale.ROOT)) + "] = credential;");
        }
    }

    private static String interpolated(String text, String expression) {
        String literal = DartSource.literal(text);
        return literal.substring(0, literal.length() - 1) + expression + "'";
    }

    private static String encoded(String name) {
        return java.net.URLEncoder.encode(name, java.nio.charset.StandardCharsets.UTF_8).replace("+", "%20");
    }
}
