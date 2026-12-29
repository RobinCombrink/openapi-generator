# dart-nextgen: open questions

Each question was decided while building, and is listed to be confirmed or changed before landing.

## Does the generator need a normaliser of its own?

**Decided:** yes, limited to what must happen before the core's inline resolver: naming inline schemas, and putting `oneOf`, `anyOf` and `allOf` into one form. Splitting request classes and working out tag values run in `preprocessOpenAPI`, as other generators' own steps do. The core's pipeline is otherwise used as it is.

**Why:** the inline resolver merges identical inline schemas and numbers unnamed union members, and `preprocessOpenAPI` runs after it.

**Instead:** bypass the core's normaliser, resolver and models altogether; or accept the core's names and merging, which changes the decisions on models and `oneOf`.
