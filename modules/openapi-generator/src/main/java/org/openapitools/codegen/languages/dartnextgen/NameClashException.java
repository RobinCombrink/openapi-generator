package org.openapitools.codegen.languages.dartnextgen;

public class NameClashException extends RuntimeException {

    public NameClashException(String name, String first, String second, String setting) {
        super("Both " + first + " and " + second + " are named " + name + " in Dart. "
                + "Give one of them another name with " + setting + ".");
    }
}
