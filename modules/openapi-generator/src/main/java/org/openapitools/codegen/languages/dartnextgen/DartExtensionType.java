package org.openapitools.codegen.languages.dartnextgen;

import lombok.Getter;
import lombok.experimental.SuperBuilder;

@Getter
@SuperBuilder(toBuilder = true)
public final class DartExtensionType extends DartModel {

    private final DartType valueType;

    @Override
    public boolean isExtensionType() {
        return true;
    }

    @Override
    String exampleFrom(Examples examples) {
        return Examples.within(examples.of(valueType), value -> getName() + "(" + value + ")");
    }

    public String getEncodedValue() {
        return valueType.encode("value");
    }
}
