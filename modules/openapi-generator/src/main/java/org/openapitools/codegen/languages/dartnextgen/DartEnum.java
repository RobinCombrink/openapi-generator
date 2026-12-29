package org.openapitools.codegen.languages.dartnextgen;

import lombok.Getter;
import lombok.experimental.SuperBuilder;

import java.util.List;

@Getter
@SuperBuilder(toBuilder = true)
public final class DartEnum extends DartModel {

    private final DartType valueType;
    private final List<Entry> values;
    private final Entry unknownValue;
    private final String expected;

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
