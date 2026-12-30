package org.openapitools.codegen.languages.dartnextgen;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter(AccessLevel.PACKAGE)
public final class DartEnum extends DartModel {

    private DartType valueType;
    private List<Entry> values;
    private Entry unknownValue;
    private String expected;

    @Override
    public boolean isEnumeration() {
        return true;
    }

    @Override
    String exampleFrom(Examples examples) {
        return getName() + "." + values.get(0).getName();
    }

    public String getExpectedLiteral() {
        return DartSource.literal(expected);
    }
}
