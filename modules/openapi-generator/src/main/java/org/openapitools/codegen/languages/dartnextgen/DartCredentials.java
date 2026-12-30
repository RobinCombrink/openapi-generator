package org.openapitools.codegen.languages.dartnextgen;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityScheme;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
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
    @Setter(AccessLevel.PACKAGE)
    public static final class Scheme {
        private String key;
        private String name;
        private List<String> doc;
        private boolean token;
        private boolean basic;
        private boolean scoped;
        private boolean signed;
        private boolean external;
        private String placement;
        private Set<String> alternatives;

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
    @Setter(AccessLevel.PACKAGE)
    public static final class Pair {
        private String name;
        private List<DartApi.Held> members;
        private Set<String> alternatives;

        public String getImplemented() {
            return alternatives.isEmpty() ? "ApiCredential" : String.join(", ", alternatives);
        }
    }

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
            rawParts.add(kindlessPartOf(key));
        }
    }

    private static RawPart kindlessPartOf(String key) {
        return new RawPart("security scheme " + key, RawPart.Form.LEFT_TO_THE_HTTP_CLIENT, RawPart.Reason.NO_SECURITY_SCHEME_KIND);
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
                .map(this::pairOf)
                .collect(Collectors.toList());
    }

    private Pair pairOf(List<String> together) {
        Pair pair = new Pair();
        pair.setName(typeOf(together));
        pair.setMembers(together.stream()
                .map(scheme -> new DartApi.Held(className.apply(scheme), StringUtils.uncapitalize(className.apply(scheme))))
                .collect(Collectors.toList()));
        pair.setAlternatives(alternativesWith(together));
        return pair;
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
        Scheme built = new Scheme();
        built.setKey(key);
        built.setName(className.apply(key));
        built.setAlternatives(alternativesWith(List.of(key)));
        if (scheme.getType() == null) {
            notes.add(kindlessPartOf(key).getNote());
            built.setExternal(true);
            built.setDoc(DartSource.paragraphs(notes));
            return built;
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
                built.setScoped(true);
                built.setPlacement(bearer());
                break;
            default:
                notes.add("Only the HTTP client can present a certificate.");
                built.setExternal(true);
        }
        built.setDoc(DartSource.paragraphs(notes));
        return built;
    }

    private static String bearer() {
        return "places.headers['authorization'] = 'Bearer $credential';";
    }

    private static void addHttp(SecurityScheme scheme, Scheme built, List<String> notes) {
        String kind = String.valueOf(scheme.getScheme()).toLowerCase(Locale.ROOT);
        if (kind.equals("bearer")) {
            built.setToken(true);
            built.setPlacement(bearer());
        } else if (kind.equals("basic")) {
            built.setBasic(true);
        } else {
            notes.add("The app writes the signer, which is given the finished request and adds headers to it.");
            notes.add(redirectNote());
            built.setSigned(true);
        }
    }

    private static String redirectNote() {
        return "Where the HTTP client follows a redirect to another host, it sends this along. "
                + "Turn off following redirects to prevent that.";
    }

    private static void addKey(SecurityScheme scheme, Scheme built, List<String> notes) {
        built.setToken(true);
        switch (scheme.getIn()) {
            case QUERY:
                built.setPlacement("places.query.add(" + interpolated(encoded(scheme.getName()) + "=", "${Uri.encodeComponent(credential)}") + ");");
                break;
            case COOKIE:
                notes.add("A browser ignores a cookie set by code. There, use `addedByHttpClient` "
                        + "with an HTTP client that sends credentials, and the browser sends the cookie it holds.");
                built.setPlacement("places.cookies.add(" + interpolated(scheme.getName() + "=", "$credential") + ");");
                break;
            default:
                notes.add(redirectNote());
                built.setPlacement("places.headers[" + DartSource.literal(scheme.getName().toLowerCase(Locale.ROOT)) + "] = credential;");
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
