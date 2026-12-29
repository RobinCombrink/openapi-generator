package org.openapitools.codegen.languages.dartnextgen;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class RawParts {

    private final Set<RawPart> parts = new LinkedHashSet<>();

    String add(RawPart part) {
        parts.add(part);
        return part.getNote();
    }

    public List<RawPart> getAll() {
        return new ArrayList<>(parts);
    }
}
