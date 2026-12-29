package org.openapitools.codegen.dart.nextgen;

import org.openapitools.codegen.languages.dartnextgen.DartField;
import org.openapitools.codegen.languages.dartnextgen.DartModel;
import org.openapitools.codegen.languages.dartnextgen.DartObject;
import org.openapitools.codegen.languages.dartnextgen.DartViews;
import org.testng.annotations.Test;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

public class DartNextgenAllOfTest {

    private static final String[] HEAD = {
            "openapi: 3.1.0",
            "info: {title: Test, version: 1.0.0}",
            "paths: {}",
            "components:",
            "  schemas:",
    };

    private static final String OAK = "Oak: {type: object, required: [oak], properties: {oak: {type: string}}}";
    private static final String PINE = "Pine: {type: object, required: [pine], properties: {pine: {type: string}}}";

    private static DartObject bedOf(String... schemas) {
        return generatedOf(schemas).object("Bed");
    }

    private static GeneratedPackage generatedOf(String... schemas) {
        return GeneratedPackage.from(Stream.concat(Stream.of(HEAD), Stream.of(schemas).map(schema -> "    " + schema))
                .toArray(String[]::new));
    }

    @Test
    public void keepsTheTypeOfAPropertyALaterPartOnlyDescribes() {
        // given
        String described = "Bed: {allOf: [{type: object, properties: {row: {type: integer}}}, "
                + "{properties: {row: {description: The row}}}]}";
        String describedBeside = "Bed: {allOf: [{type: object, properties: {row: {type: integer}}}], "
                + "properties: {row: {description: The row}}}";

        for (String bed : new String[]{described, describedBeside}) {
            // when
            DartObject model = bedOf(bed);

            // then
            assertThat(model.getFields()).extracting(field -> field.getType().getSource()).containsExactly("int?");
        }
    }

    @Test
    public void keepsWhatEachPartSaysOfOneValue() {
        // given
        String bed = "Bed: {type: object, properties: {"
                + "seal: {allOf: [{type: string}, {contentEncoding: base64}]}, "
                + "day: {allOf: [{type: string}, {format: date}]}, "
                + "rows: {allOf: [{type: integer}, {exclusiveMinimum: 0, multipleOf: 5}, {default: 10}]}, "
                + "tags: {allOf: [{type: array}, {items: {type: string}, maxItems: 3, uniqueItems: true}]}}}";

        // when
        DartObject model = bedOf(bed);

        // then
        assertThat(model.getFields()).extracting(field -> field.getType().getSource())
                .containsExactly("Uint8List?", "DateTime?", "int", "Set<String>?");
        assertThat(model.getFields()).extracting(DartField::getDefaultValue).containsExactly(null, null, "10", null);
        assertThat(model.getLimits()).extracting(DartModel.Entry::getValue)
                .containsExactly("NumberLimits(exclusiveMinimum: 0, multipleOf: 5)", "ItemLimits(maxItems: 3)");
    }

    @Test
    public void marksAFieldDeprecatedWhereOnePartIs() {
        // given
        String bed = "Bed: {type: object, properties: {"
                + "row: {allOf: [{type: integer, deprecated: true}, {description: The row}]}, "
                + "shed: {allOf: [{$ref: '#/components/schemas/Oak'}, {deprecated: true}]}, "
                + "note: {allOf: [{type: string}, {description: A note}]}}}";

        // when
        DartObject model = bedOf(bed, OAK);

        // then
        assertThat(model.getFields()).extracting(DartField::isDeprecated).containsExactly(true, true, false);
    }

    @Test
    public void separatesWhatOnePartSaysIsOnlySentOrOnlyReceived() {
        // given
        String[] document = {
                "openapi: 3.1.0",
                "info: {title: Test, version: 1.0.0}",
                "paths:",
                "  /beds:",
                "    post:",
                "      operationId: addBed",
                "      requestBody: {content: {application/json: {schema: {$ref: '#/components/schemas/Bed'}}}}",
                "      responses: {'200': {description: The bed, content: {application/json: {schema: {$ref: '#/components/schemas/Bed'}}}}}",
                "components:",
                "  schemas:",
                "    " + OAK,
                "    Serial: {type: string, readOnly: true}",
                "    Bed:",
                "      type: object",
                "      required: [id, code, tree, serial, row]",
                "      properties:",
                "        id: {allOf: [{type: string, readOnly: true}, {description: The id}]}",
                "        code: {allOf: [{type: string}, {writeOnly: true}]}",
                "        tree: {allOf: [{$ref: '#/components/schemas/Oak'}, {readOnly: true}]}",
                "        serial: {allOf: [{$ref: '#/components/schemas/Serial'}, {description: The serial}]}",
                "        row: {allOf: [{type: integer}, {description: The row}]}",
        };

        // when
        GeneratedPackage generated = GeneratedPackage.from(document);

        // then
        assertThat(generated.object("Bed").getFields()).extracting(DartField::getName).containsExactly("id", "tree", "serial", "row");
        assertThat(generated.object("BedRequest").getFields()).extracting(DartField::getName).containsExactly("code", "row");
    }

    @Test
    public void readsAnythingWherePartsGiveTheirPatternsDifferentTypes() {
        // given
        String bed = "Bed: {type: object, properties: {labels: {allOf: ["
                + "{type: object, patternProperties: {'^a': {type: string}}}, {type: object, patternProperties: {'^b': {type: integer}}}]}}}";

        // when
        DartObject model = bedOf(bed);

        // then
        assertThat(model.getFields()).extracting(field -> field.getType().getSource()).containsExactly("Map<String, Object?>?");
    }

    @Test
    public void keepsTheTypeWherePartsGiveTheirPatternsTheSameOne() {
        // given
        String bed = "Bed: {type: object, properties: {labels: {allOf: ["
                + "{type: object, patternProperties: {'^a': {type: string}}}, {type: object, patternProperties: {'^b': {type: string}}}]}}}";

        // when
        DartObject model = bedOf(bed);

        // then
        assertThat(model.getFields()).extracting(field -> field.getType().getSource()).containsExactly("Map<String, String>?");
    }

    @Test
    public void keepsTheChoiceOfAPartAfterARuleAboutFields() {
        // given
        String bed = "Bed: {allOf: [{type: object, properties: {a: {type: integer}, b: {type: integer}}, "
                + "anyOf: [{required: [a]}, {required: [b]}]}, "
                + "{oneOf: [{$ref: '#/components/schemas/Oak'}, {$ref: '#/components/schemas/Pine'}]}]}";

        // when
        GeneratedPackage generated = generatedOf(bed, OAK, PINE);

        // then
        assertThat(generated.getFiles()).containsKeys("lib/src/model/bed_oak.dart", "lib/src/model/bed_pine.dart");
        assertThat(generated.model("Bed").getDoc()).contains("/// At least one of these must be set: `a`, or `b`.");
    }

    @Test
    public void saysTheRuleAboutFieldsOfAPartInsideAPart() {
        // given
        String bed = "Bed: {type: object, allOf: [{allOf: [{oneOf: [{required: [a]}, {required: [b]}]}, {anyOf: [{required: [c]}, {required: [d]}]}]}], "
                + "properties: {a: {type: integer}, b: {type: integer}, c: {type: integer}, d: {type: integer}}}";

        // when
        DartObject model = bedOf(bed);

        // then
        assertThat(model.getDoc()).contains("/// Exactly one of these must be set: `a`, or `b`.",
                "/// At least one of these must be set: `c`, or `d`.");
    }

    @Test
    public void givesAChoiceWithFieldsToTheFamilyItIsIn() {
        // given
        String shed = "Shed: {type: object, required: [kind], discriminator: {propertyName: kind}, properties: {kind: {type: string}}}";
        String bed = "Bed: {allOf: [{$ref: '#/components/schemas/Shed'}], "
                + "oneOf: [{$ref: '#/components/schemas/Oak'}, {$ref: '#/components/schemas/Pine'}]}";

        // when
        GeneratedPackage generated = generatedOf(shed, bed, OAK, PINE);

        // then
        assertThat(generated.getFiles().get("lib/src/model/bed.dart")).contains("sealed class Bed extends Shed", "const Bed._(", ": super._();");
    }

    @Test
    public void keepsEveryMemberOfTwoOverlappingChoices() {
        // given
        String wide = "Wide: {type: object, properties: {width: {type: integer}}}";
        String extent = "Long: {type: object, properties: {length: {type: integer}}}";
        String inline = "Bed: {allOf: [{anyOf: [{$ref: '#/components/schemas/Oak'}, {$ref: '#/components/schemas/Pine'}]}, "
                + "{anyOf: [{$ref: '#/components/schemas/Wide'}, {$ref: '#/components/schemas/Long'}]}]}";
        String referred = "Bed: {allOf: [{$ref: '#/components/schemas/Trees'}, {$ref: '#/components/schemas/Sizes'}]}";
        String trees = "Trees: {anyOf: [{$ref: '#/components/schemas/Oak'}, {$ref: '#/components/schemas/Pine'}]}";
        String sizes = "Sizes: {anyOf: [{$ref: '#/components/schemas/Wide'}, {$ref: '#/components/schemas/Long'}]}";

        for (String bed : new String[]{inline, referred}) {
            // when
            GeneratedPackage generated = generatedOf(bed, OAK, PINE, wide, extent, trees, sizes);

            // then
            assertThat(generated.views("Bed").getMemberViews()).extracting(field -> field.getType().getSource())
                    .containsExactly("Oak?", "Pine?", "Wide?", "Long?");
        }
    }

    @Test
    public void keepsTheFieldsBesideTheChoiceOfAPart() {
        // given
        String sizes = "Sizes: {type: object, properties: {depth: {type: integer}}, "
                + "anyOf: [{$ref: '#/components/schemas/Oak'}, {$ref: '#/components/schemas/Pine'}]}";
        String bed = "Bed: {allOf: [{$ref: '#/components/schemas/Sizes'}, {type: object, properties: {row: {type: integer}}}]}";

        // when
        DartViews model = generatedOf(bed, sizes, OAK, PINE).views("Bed");

        // then
        assertThat(model.getMemberViews()).extracting(field -> field.getType().getSource()).containsExactly("Oak?", "Pine?");
        assertThat(model.getFields()).extracting(DartField::getName).containsExactlyInAnyOrder("depth", "row");
    }

    @Test
    public void givesEachMemberOfAChoiceTheOverlappingChoiceBesideIt() {
        // given
        String overlapping = "{anyOf: [{$ref: '#/components/schemas/Wide'}, {$ref: '#/components/schemas/Long'}]}";
        String exclusive = "{oneOf: [{$ref: '#/components/schemas/Oak'}, {$ref: '#/components/schemas/Pine'}]}";
        String wide = "Wide: {type: object, properties: {width: {type: integer}}}";
        String extent = "Long: {type: object, properties: {length: {type: integer}}}";

        for (String parts : new String[]{overlapping + ", " + exclusive, exclusive + ", " + overlapping}) {
            // when
            GeneratedPackage generated = generatedOf("Bed: {allOf: [" + parts + "]}", OAK, PINE, wide, extent);

            // then
            assertThat(generated.union("Bed")).isNotNull();
            assertThat(generated.getFiles().get("lib/src/model/bed_oak.dart")).contains("Wide?", "Long?", "oak");
            assertThat(generated.getFiles().get("lib/src/model/bed_pine.dart")).contains("Wide?", "Long?", "pine");
        }
    }

    @Test
    public void keepsBothChoicesOfAnAllOf() {
        // given
        String bed = "Bed: {allOf: [{oneOf: [{$ref: '#/components/schemas/Oak'}, {$ref: '#/components/schemas/Pine'}]}, "
                + "{oneOf: [{$ref: '#/components/schemas/Wide'}, {$ref: '#/components/schemas/Long'}]}]}";
        String wide = "Wide: {type: object, required: [width], properties: {width: {type: integer}}}";
        String extent = "Long: {type: object, required: [length], properties: {length: {type: integer}}}";

        // when
        GeneratedPackage generated = generatedOf(bed, OAK, PINE, wide, extent);

        // then
        assertThat(generated.getFiles()).containsKeys("lib/src/model/bed_oak_wide.dart", "lib/src/model/bed_oak_long.dart",
                "lib/src/model/bed_pine_wide.dart", "lib/src/model/bed_pine_long.dart");
    }

    @Test
    public void writesAChoiceThatIsAlsoAnObjectAsTheObjectIsWritten() {
        // given
        String bed = "Bed: {allOf: [{$ref: '#/components/schemas/Oak'}, "
                + "{oneOf: [{$ref: '#/components/schemas/Pine'}, {$ref: '#/components/schemas/Wide'}]}]}";
        String wide = "Wide: {type: object, required: [width], properties: {width: {type: integer}}}";

        // when
        String choice = generatedOf(bed, OAK, PINE, wide).getFiles().get("lib/src/model/bed.dart");

        // then
        assertThat(choice).contains("sealed class Bed implements Oak {").contains("  Map<String, Object?> toJson();");
    }
}
