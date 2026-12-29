package org.openapitools.codegen.languages.dartnextgen;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

final class NameRegistry {

    private final Map<String, String> locationsByName = new HashMap<>();

    void claim(String name, String location, String setting) {
        String first = locationsByName.putIfAbsent(name.toLowerCase(Locale.ROOT), location);
        if (first != null) {
            throw new NameClashException(name, first, location, setting);
        }
    }
}
