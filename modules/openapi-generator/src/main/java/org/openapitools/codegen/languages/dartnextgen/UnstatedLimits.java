package org.openapitools.codegen.languages.dartnextgen;

import io.swagger.v3.oas.models.media.Schema;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

final class UnstatedLimits {

    private final Schemas schemas;
    private final Set<String> readBesideOthers = new LinkedHashSet<>();

    UnstatedLimits(Schemas schemas) {
        this.schemas = schemas;
        schemas.components().values().stream()
                .filter(schema -> schema.get$ref() == null && schemas.kind(schema) == Schemas.Kind.VIEWS)
                .forEach(this::addMembers);
    }

    private void addMembers(Schema<?> choice) {
        schemas.members(choice).stream().map(schemas::classKey).filter(key -> key != null).forEach(this::add);
    }

    private void add(String key) {
        if (!readBesideOthers.add(key)) {
            return;
        }
        Schema<?> schema = schemas.components().get(key);
        Schemas.Kind kind = schemas.kind(schema);
        if (kind == Schemas.Kind.UNION || kind == Schemas.Kind.VIEWS) {
            addMembers(schema);
        }
        childrenOf(key).forEach(this::add);
    }

    private List<String> childrenOf(String key) {
        return schemas.components().keySet().stream()
                .filter(other -> key.equals(schemas.familyParentOf(other)))
                .collect(Collectors.toList());
    }

    boolean refuseOthers(String key) {
        return !readBesideOthers.contains(key)
                && childrenOf(key).isEmpty()
                && !namesFieldsElsewhere(schemas.components().get(key), 0);
    }

    private boolean namesFieldsElsewhere(Schema<?> schema, int depth) {
        Schema<?> target = schemas.resolved(schema);
        boolean isConditional = target.getIf() != null || target.getThen() != null || target.getElse() != null
                || target.getDependentSchemas() != null;
        boolean isChoice = !Schemas.choices(target).isEmpty() && !Schemas.isRuleAboutFields(target);
        boolean allowsMore = target.getUnevaluatedProperties() != null && !Schemas.isFalse(target.getUnevaluatedProperties());
        return isConditional || isChoice || allowsMore
                || depth < 50 && Schemas.parts(target).stream().anyMatch(part -> namesFieldsElsewhere(part, depth + 1));
    }
}
