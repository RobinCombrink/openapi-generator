package org.openapitools.codegen.languages.dartnextgen;

import java.util.List;

public class NameClashException extends RuntimeException {

    public NameClashException(List<String> clashes) {
        super(String.join(System.lineSeparator(), clashes));
    }
}
