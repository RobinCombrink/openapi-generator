package org.openapitools.codegen.languages.dartnextgen;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class RawParts {

    private final Set<String> parts = new LinkedHashSet<>();

    String add(String location, String form, String reason) {
        parts.add(location + " is " + form + ": " + reason);
        return noteOf(form, reason);
    }

    static String noteOf(String form, String reason) {
        return "This is " + form + ", since " + reason + ".";
    }

    public List<String> getAll() {
        return new ArrayList<>(parts);
    }
}
