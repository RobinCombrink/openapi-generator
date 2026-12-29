package org.openapitools.codegen.languages.dartnextgen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class NameRegistry {

    private final Map<String, String> locationsByName = new HashMap<>();
    private final List<String> clashes = new ArrayList<>();
    private final boolean ignoresCase;

    private NameRegistry(boolean ignoresCase) {
        this.ignoresCase = ignoresCase;
    }

    static NameRegistry ofFiles() {
        return new NameRegistry(true);
    }

    static NameRegistry ofMembers() {
        return new NameRegistry(false);
    }

    boolean claim(String name, String location, String setting) {
        String first = locationsByName.putIfAbsent(ignoresCase ? name.toLowerCase(Locale.ROOT) : name, location);
        if (first != null) {
            clashes.add("Both " + first + " and " + location + " are named " + name + " in Dart. "
                    + "Give one of them another name with " + setting + ".");
        }
        return first == null;
    }

    void refuseClashes() {
        if (!clashes.isEmpty()) {
            throw new NameClashException(clashes);
        }
    }
}
