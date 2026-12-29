package org.openapitools.codegen.languages.dartnextgen;

import io.swagger.v3.oas.models.OpenAPI;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

abstract class PreparationOutcome {

    private PreparationOutcome() {
    }

    abstract Set<String> leftOutOrThrow();

    static PreparationOutcome prepared(Set<String> leftOut) {
        return new Prepared(Collections.unmodifiableSet(new LinkedHashSet<>(leftOut)));
    }

    static PreparationOutcome refused(RuntimeException reason) {
        return new Refused(reason);
    }

    static Optional<PreparationOutcome> of(OpenAPI openAPI) {
        return Optional.ofNullable(openAPI.getExtensions())
                .map(extensions -> (PreparationOutcome) extensions.get(Schemas.PREPARED));
    }

    void keepOn(OpenAPI openAPI) {
        openAPI.addExtension(Schemas.PREPARED, this);
    }

    @RequiredArgsConstructor(access = AccessLevel.PRIVATE)
    private static final class Prepared extends PreparationOutcome {
        private final Set<String> leftOut;

        @Override
        Set<String> leftOutOrThrow() {
            return leftOut;
        }
    }

    @RequiredArgsConstructor(access = AccessLevel.PRIVATE)
    private static final class Refused extends PreparationOutcome {
        private final RuntimeException reason;

        @Override
        Set<String> leftOutOrThrow() {
            throw reason;
        }
    }
}
