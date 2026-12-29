# dart-nextgen: open questions

Each question was decided while building, and is listed to be confirmed or changed before landing.

## Does the generator need a normaliser of its own?

**Decided:** yes, limited to what must happen before the core's inline resolver: naming inline schemas, and putting `oneOf`, `anyOf` and `allOf` into one form. Splitting request classes and working out tag values run in `preprocessOpenAPI`, as other generators' own steps do. The core's pipeline is otherwise used as it is.

**Why:** the inline resolver merges identical inline schemas and numbers unnamed union members, and `preprocessOpenAPI` runs after it.

**Instead:** bypass the core's normaliser, resolver and models altogether; or accept the core's names and merging, which changes the decisions on models and `oneOf`.

## What happens when two names in a document become one name in Dart?

**Decided:** generation stops, and the message names both and the setting that renames one of them. This also covers `_type` beside `type`, the enum values `-createdAt` and `createdAt`, and two sets of limits that would share a class name.

**Why:** the epic asks for it. A number added instead would move when the document changes.

**Instead:** number the second name with a warning. Of the core's 378 test documents that parse as valid, 7 are refused for this.

## What happens when an operation id is repeated?

**Decided:** validation refuses such a document. With `--skip-validate-spec` the second one gets `_0`, as in the core's other generators.

**Why:** the epic lets a broken document go on when validation is skipped.

**Instead:** refuse it there too, naming both operations.

## How are names of list items, map values and roles made?

**Decided:** the parent's name, then the property, then the role, as in `ShedDoor` or `AddPhotoRequest`. A mapped parent name carries over to what is named after it.

**Why:** the issues give the pattern for properties and operations and leave the others open.

**Instead:** add a word such as `Item` or `Value` for each level.

## How are ALL_CAPS names written?

**Decided:** as ordinary words, so `IN_STOCK` becomes `inStock`.

**Why:** Dart's own style for constants.

**Instead:** keep them, as today's `dart` does for some.

## What do two parameters with one name in different places become?

**Decided:** the first keeps the name, and the next gets its place as a prefix, as in `id` and `headerId`.

**Why:** a path parameter always comes first, and is the one most calls are about.

**Instead:** treat it as a clash and ask for a mapping.

## Which of today's Dart options are left out?

**Decided:** `useEnumExtension`, `pubLibrary`, `pubAuthor`, `pubAuthorEmail`, `sourceFolder`, `sortParamsByRequiredFlag`, `sortModelPropertiesByRequiredFlag` and `ensureUniqueParams` do not exist here.

**Why:** they would do nothing. The issues settle the order of parameters and the layout, and pub.dev no longer reads authors.

**Instead:** accept and ignore them, so an old configuration still runs.

## What stability does the generator state?

**Decided:** beta.

**Why:** nobody outside its own tests has used it.

**Instead:** stable, the core's default, or experimental.

## How is a type from the app's type mapping read and written?

**Decided:** with its own `fromJson` constructor and `toJson` method.

**Why:** that is the convention of the generated classes and of most Dart packages.

**Instead:** let the mapping name two functions.

## What does a schema the core skips become?

**Decided:** the generator gives the core a stand-in for it, so that it gets its class and files.

**Why:** the core writes no file for some choices and maps, and this generator needs a class for each.

**Instead:** write these files itself, outside the core's own steps.

## How are members told apart when they all list the same tag values?

**Decided:** by the member schema's own name.

**Why:** the lists say nothing about which member is meant.

**Instead:** try each member in turn.

## What does a choice with fields of its own become when a member is not an object?

**Decided:** raw JSON, with a warning.

**Why:** text or a list has nowhere to put the fields.

**Instead:** drop the fields and keep the choice.

## Can `copyWith` change the kind of a family's parent?

**Decided:** no. A child has its own `copyWith`, and the parent's leaves the kind out.

**Why:** changing it would make a value whose class and kind disagree.

**Instead:** leave `copyWith` off a parent.

## Where do the exceptions of an operation with several tags stand?

**Decided:** in the file of its first tag, and the other tags' classes use them from there.

**Why:** the issue asks for one set, and a file has to hold it.

**Instead:** a file for exceptions alone.

## What is a success class called when there is only one success?

**Decided:** there is none. The body's class is named after the operation, without the status.

**Why:** the operation returns the body itself.

**Instead:** always add the status, which would change nothing when a second success is added.

## What does an operation offering both a form and a form with files become?

**Decided:** two classes: the plain form keeps the schema's name, and the one with files ends in `Form`.

**Why:** a file field is an `UploadFile` in one and text in the other.

**Instead:** one class for both, with the file as an `UploadFile`, which a plain form cannot send.

## What does a `style` that its place does not allow become?

**Decided:** the parameter is raw, a `String` sent as given, with a warning.

**Why:** the specification gives no result for it.

**Instead:** fall back to the place's default style.

## Is the raw response on `ApiResponse`?

**Decided:** no. It has the body, status and headers, and only an exception holds the client's own response.

**Why:** `ApiResponse` is the same for both HTTP clients, as the issues ask.

**Instead:** add it, typed by the client's alias.

## Does the case of a header's name matter when reading it?

**Decided:** no, for described headers and for text by name.

**Why:** HTTP ignores it, and the two clients differ in what they keep.

**Instead:** lower case only.

## Is the generated code formatted?

**Decided:** no. The generator leaves formatting to `dart format`, through the core's own `DART_POST_PROCESS_FILE`.

**Why:** the core has a setting for it, and the generator cannot assume Dart is installed.

**Instead:** format the samples in the repository, which then differ from what the generator writes.

## Are generated tests written again?

**Decided:** no, the core leaves an existing test file alone.

**Why:** it does so for every generator, so that a filled-in test survives.

**Instead:** overwrite them, since these ones are complete.

## What does a generated test check where a choice's members have no names or tags?

**Decided:** only that the example is written, since reading it back may fit several members.

**Why:** the example alone cannot say which member it is.

**Instead:** search for an example that fits one member.

## Which samples are in the repository?

**Decided:** one small document per feature, both Petstore documents, and one suite of behaviour tests over them. The features that touch the wire are also generated with `library=dio`, and the suite runs against both.

**Why:** a whole second set would only repeat files that a Java test already compares.

**Instead:** every sample for both clients.

## Where is the list of what becomes raw?

**Decided:** in `docs/dart-nextgen-raw-parts.md`, and a test compares it with the warnings.

**Why:** the generator's own page is generated and would lose it.

**Instead:** put it in the package's README.

## Is this one branch or a stack of pull requests?

**Decided:** one branch of small commits.

**Why:** the session may push to one branch.

**Instead:** split it by feature before landing, as the epic describes. The commits are ordered for that.

## What waits for permission upstream?

**Decided:** nothing was filed or offered. The placeholder that `enumUnknownDefaultCase` writes and a setting for lists in `deepObject` are the two questions to raise.

**Why:** issue #2471 asks for explicit permission for each text.

**Instead:** nothing to choose here until a text is ready.
