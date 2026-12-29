package org.openapitools.codegen.languages.dartnextgen;

import io.swagger.v3.oas.models.security.SecurityRequirement;
import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Getter
public final class Requirement {

    @Getter
    @EqualsAndHashCode
    public static final class Slot {
        private final List<List<String>> alternatives;

        Slot(List<List<String>> alternatives) {
            this.alternatives = alternatives;
        }

        boolean accepts(Slot given) {
            return alternatives.containsAll(given.alternatives);
        }
    }

    private final List<Slot> required = new ArrayList<>();
    private final List<Slot> optional = new ArrayList<>();
    private final Map<String, List<String>> scopes = new LinkedHashMap<>();

    static Requirement of(List<SecurityRequirement> security, List<String> declared) {
        Requirement requirement = new Requirement();
        if (security == null || security.isEmpty()) {
            return requirement;
        }
        Comparator<String> inOrder = Comparator.comparingInt(declared::indexOf);
        Set<List<String>> alternatives = new LinkedHashSet<>();
        for (SecurityRequirement alternative : security) {
            alternatives.add(alternative.keySet().stream().sorted(inOrder).collect(Collectors.toList()));
            alternative.forEach((scheme, scopes) -> requirement.addScopes(scheme, scopes));
        }
        boolean isOptional = alternatives.remove(List.<String>of());
        if (alternatives.isEmpty()) {
            return requirement;
        }
        Set<String> shared = new LinkedHashSet<>(alternatives.iterator().next());
        alternatives.forEach(shared::retainAll);
        Set<List<String>> rest = alternatives.stream()
                .map(alternative -> alternative.stream().filter(scheme -> !shared.contains(scheme)).collect(Collectors.toList()))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        boolean isRestOptional = rest.remove(List.<String>of());
        shared.forEach(scheme -> (isOptional ? requirement.optional : requirement.required).add(new Slot(List.of(List.of(scheme)))));
        if (!rest.isEmpty()) {
            List<List<String>> ordered = rest.stream()
                    .sorted(Comparator.comparingInt(alternative -> declared.indexOf(alternative.get(0))))
                    .collect(Collectors.toList());
            (isOptional || isRestOptional ? requirement.optional : requirement.required).add(new Slot(ordered));
        }
        return requirement;
    }

    private void addScopes(String scheme, List<String> added) {
        Set<String> all = new TreeSet<>(scopes.getOrDefault(scheme, List.of()));
        all.addAll(added);
        if (!all.isEmpty()) {
            scopes.put(scheme, new ArrayList<>(all));
        }
    }

    boolean isAnonymous() {
        return required.isEmpty() && optional.isEmpty();
    }

    boolean isPrivate() {
        return !required.isEmpty();
    }
}
