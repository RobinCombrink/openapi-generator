package org.openapitools.codegen.dart.nextgen;

import org.testng.annotations.Test;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

public class DartNextgenUnstatedPropertiesTest {

    private static final String OPTION = "disallowAdditionalPropertiesIfNotPresent";
    private static final String[] HEAD = {
            "openapi: 3.1.0",
            "info: {title: Test, version: 1.0.0}",
            "paths: {}",
            "components:",
            "  schemas:",
    };

    private static GeneratedPackage strict(String... schemas) {
        return GeneratedPackage.from(configurator -> configurator.addAdditionalProperty(OPTION, true), documentOf(schemas));
    }

    private static String[] documentOf(String... schemas) {
        return Stream.concat(Stream.of(HEAD), Stream.of(schemas).map(schema -> "    " + schema)).toArray(String[]::new);
    }

    private static String keysAllowedIn(GeneratedPackage generated, String model) {
        return generated.object(model).isClosed() ? generated.object(model).getKnownKeys() : "any";
    }

    @Test
    public void readsAPropertyTheSchemaDoesNotNameUnlessToldToRefuseIt() {
        // given
        String bed = "Bed: {type: object, properties: {row: {type: integer}}}";

        // when
        GeneratedPackage open = GeneratedPackage.from(documentOf(bed));
        GeneratedPackage strict = strict(bed);

        // then
        assertThat(keysAllowedIn(open, "Bed")).isEqualTo("any");
        assertThat(keysAllowedIn(strict, "Bed")).isEqualTo("const {'row'}");
    }

    @Test
    public void keepsThePropertiesOfASchemaThatStatesItTakesOthers() {
        // given
        String bed = "Bed: {type: object, properties: {row: {type: integer}}, additionalProperties: {type: string}}";

        // when
        GeneratedPackage strict = strict(bed);

        // then
        assertThat(keysAllowedIn(strict, "Bed")).isEqualTo("any");
    }

    @Test
    public void readsTheOtherPropertiesOfAChoiceAsTheTypeItGivesThem() {
        // given
        String[] document = {
                "openapi: 3.1.0",
                "info: {title: Test, version: 1.0.0}",
                "paths: {}",
                "components:",
                "  schemas:",
                "    Email: {type: object, required: [kind, email], properties: {kind: {const: email}, email: {type: string}}}",
                "    Phone: {type: object, required: [kind, phone], properties: {kind: {const: phone}, phone: {type: string}}}",
                "    Any: {type: object, required: [id], properties: {id: {type: string}}, additionalProperties: {type: string}, "
                        + "anyOf: [{$ref: '#/components/schemas/Email'}, {$ref: '#/components/schemas/Phone'}]}",
                "    One: {type: object, required: [id, kind], properties: {id: {type: string}, kind: {type: string}}, "
                        + "additionalProperties: {type: integer}, discriminator: {propertyName: kind}, "
                        + "oneOf: [{$ref: '#/components/schemas/Email'}, {$ref: '#/components/schemas/Phone'}]}",
        };

        // when
        GeneratedPackage generated = GeneratedPackage.from(
                configurator -> configurator.addAdditionalProperty("oneOfUnknownDefaultCase", "true"), document);

        // then
        assertThat(generated.getFiles().get("lib/src/model/any.dart")).contains("reader.others(const {'id'}, decodeString)");
        assertThat(generated.getFiles().get("lib/src/model/one.dart")).containsPattern("reader\\.others\\(const \\{[^}]*}, decodeInt\\)");
    }

    @Test
    public void allowsThePropertiesOfEveryPartOfAnAllOf() {
        // given
        String bed = "Bed: {type: object, properties: {row: {type: integer}}}";
        String raised = "Raised: {allOf: [{$ref: '#/components/schemas/Bed'}, {type: object, properties: {height: {type: integer}}}]}";

        // when
        GeneratedPackage strict = strict(bed, raised);

        // then
        assertThat(keysAllowedIn(strict, "Raised")).isEqualTo("const {'row', 'height'}");
    }

    @Test
    public void refusesOnlyInTheLastKindOfAFamily() {
        // given
        String plant = "Plant: {type: object, required: [kind], properties: {kind: {type: string}, name: {type: string}}, "
                + "discriminator: {propertyName: kind}}";
        String tree = "Tree: {allOf: [{$ref: '#/components/schemas/Plant'}, {type: object, properties: {height: {type: integer}}}]}";

        // when
        GeneratedPackage strict = strict(plant, tree);

        // then
        assertThat(keysAllowedIn(strict, "Plant")).isEqualTo("any");
        assertThat(keysAllowedIn(strict, "Tree")).isEqualTo("const {'kind', 'name', 'height'}");
    }

    @Test
    public void allowsTheTagAMemberOfAOneOfDoesNotName() {
        // given
        String mail = "Mail: {type: object, properties: {address: {type: string}}}";
        String call = "Call: {type: object, properties: {number: {type: string}}}";
        String reminder = "Reminder: {oneOf: [{$ref: '#/components/schemas/Mail'}, {$ref: '#/components/schemas/Call'}], "
                + "discriminator: {propertyName: kind}}";

        // when
        GeneratedPackage strict = strict(mail, call, reminder);

        // then
        assertThat(keysAllowedIn(strict, "Mail")).isEqualTo("const {'kind', 'address'}");
    }

    @Test
    public void allowsWhatAnotherMemberOfAnAnyOfNames() {
        // given
        String mail = "Mail: {type: object, properties: {address: {type: string}}}";
        String call = "Call: {type: object, properties: {number: {type: string}}}";
        String contact = "Contact: {anyOf: [{$ref: '#/components/schemas/Mail'}, {$ref: '#/components/schemas/Call'}]}";

        // when
        GeneratedPackage strict = strict(mail, call, contact);

        // then
        assertThat(strict.model("Contact").isViews()).isTrue();
        assertThat(keysAllowedIn(strict, "Mail")).isEqualTo("any");
        assertThat(keysAllowedIn(strict, "Call")).isEqualTo("any");
    }

    @Test
    public void allowsWhatAConditionNames() {
        // given
        String bed = "Bed: {type: object, properties: {row: {type: integer}}, "
                + "dependentSchemas: {row: {properties: {column: {type: integer}}}}}";

        // when
        GeneratedPackage strict = strict(bed);

        // then
        assertThat(keysAllowedIn(strict, "Bed")).isEqualTo("any");
    }

    @Test
    public void refusesAPropertyBesideTheOnlyOneAroundAnObject() {
        // given
        String colour = "Colour: {oneOf: [{type: object, required: [rgb], properties: {rgb: {type: object, "
                + "properties: {red: {type: integer}}}}}, {type: string}]}";

        // when
        GeneratedPackage open = GeneratedPackage.from(documentOf(colour));
        GeneratedPackage strict = strict(colour);

        // then
        assertThat(open.object("ColourRgb").getKeyAround()).isNull();
        assertThat(strict.object("ColourRgb").getKeyAround()).isEqualTo("const {'rgb'}");
    }

    @Test
    public void keepsAnObjectWithoutNamedPropertiesAsAMap() {
        // given
        String bed = "Bed: {type: object, properties: {notes: {type: object}}}";

        // when
        GeneratedPackage strict = strict(bed);

        // then
        assertThat(strict.object("Bed").getFields()).singleElement()
                .satisfies(field -> assertThat(field.getType().getSource()).startsWith("Map<String, "));
    }
}
