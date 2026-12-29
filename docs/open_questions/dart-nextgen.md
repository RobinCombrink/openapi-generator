# dart-nextgen: design questions

Every question about the generator here is settled. Two questions about the shared core are still to be raised upstream, each once its text has permission: the placeholder that `enumUnknownDefaultCase` writes, and a setting for lists in `deepObject`. Each entry gives the decision, its reason and the alternative it was chosen over.

## Does the generator need a normaliser of its own?

**Decided:** yes, limited to what must happen before the core's inline resolver: naming inline schemas, and putting `oneOf`, `anyOf` and `allOf` into one form. Splitting request classes and working out tag values run in `preprocessOpenAPI`, as other generators' own steps do. The core's pipeline is otherwise used as it is.

**Why:** the inline resolver merges identical inline schemas and numbers unnamed union members, and `preprocessOpenAPI` runs after it.

**Instead:** bypass the core's normaliser, resolver and models altogether; or accept the core's names and merging, which changes the decisions on models and `oneOf`.

## What happens when two names in a document become one name in Dart?

**Decided:** generation stops, and the message names both and the setting that renames one of them. This also covers `_type` beside `type`, the enum values `-createdAt` and `createdAt`, and two sets of limits that would share a class name.

**Why:** a number added instead would move when the document changes, and silently rename a class an app uses.

**Instead:** number the second name with a warning. Of the core's 378 test documents that parse as valid, 7 are refused for this.

## What are servers whose names clash called?

**Decided:** each is named from its address: by its host, then with its path, then with its port, then with its scheme, until the names differ. Where even those match, generation stops and names both.

**Why:** an address stays the same when the document lists another server before it.

**Instead:** number the second one, which gives an address another name when the document's order changes.

## What does a server variable's default become when its `enum` lacks it?

**Decided:** a value of the generated enum, and its default. A warning names the variable.

**Why:** the document's own address uses that value, so a client built from the variables and one built from the address then agree. OpenAPI 3.0 only advises that the `enum` holds the default, so such a document is valid there.

**Instead:** take the first value of the `enum`, which sends requests to another server than the document's address; or refuse the document.

## When is an operation's own server used?

**Decided:** only where the client was given one of the document's addresses.

**Why:** a test server or a proxy then gets every request.

**Instead:** always, which sends some requests past the address the app chose.

## What happens when an operation id is repeated?

**Decided:** validation refuses such a document. With `--skip-validate-spec` the second one gets `_0`, as in the core's other generators.

**Why:** whoever skips validation asks for a broken document to go on.

**Instead:** refuse it there too, naming both operations.

## How are names of list items, map values and roles made?

**Decided:** the parent's name, then the property, then the role, as in `ShedDoor` or `AddPhotoRequest`. A mapped parent name carries over to what is named after it.

**Why:** one pattern then covers properties, operations, items and values.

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

**Decided:** `legacyDiscriminatorBehavior` of both generators; `serializationLibrary` and `useFinalProperties` of `dart`; and `serializationLibrary`, `dateLibrary`, `equalityCheckMethod`, `finalProperties` and `skipCopyWith` of `dart-dio`. Every other one works, and where today's generators accept an option without using it, it has an effect here: `pubAuthor` and `pubAuthorEmail` appear in the README. `disallowAdditionalPropertiesIfNotPresent` is off unless set, although the core's default is on. `ensureUniqueParams=false` stops generation where two parameters share a name.

**Why:** an app moving from another generator keeps its settings. `legacyDiscriminatorBehavior` returns to an older way of finding a choice's members, which this generator never had. The others choose how `dart` and `dart-dio` write a model, and a model here is written in one way: its fields are final, it has `copyWith` and equality, and it needs no other package for JSON or dates. Refusing unlisted fields by default would break an app as soon as its server adds one.

**Instead:** leave out every option that changes only names or layout.

## What stability does the generator state?

**Decided:** beta.

**Why:** nobody outside its own tests has used it.

**Instead:** stable, the core's default, or experimental.

## How is a type from the app's type mapping read and written?

**Decided:** with its own `fromJson` constructor and `toJson` method.

**Why:** that is the convention of the generated classes and of most Dart packages.

**Instead:** let the mapping name two functions.

## What type has a date, a time or base64 that the document fixes to one value?

**Decided:** `String`, holding the document's text. Another value from a server is kept and sent back. A child of a family keeps the type its parent gives the field.

**Why:** the document allows that text alone, and a `DateTime` writes `2024-03-01T08:00:00Z` as `2024-03-01T08:00:00.000Z`. Nothing is decoded, so the constructor is `const` and cannot throw. In an OpenAPI 3.0 document the parser has already turned the text into a date, so `.500Z` arrives as `.5Z` and `+00:00` as `Z`: the same moment, in other text.

**Instead:** a `DateTime` or bytes, decoded when the object is made.

## What does a schema the core skips become?

**Decided:** the generator gives the core a stand-in for it, so that it gets its class and files.

**Why:** the core writes no file for some choices and maps, and this generator needs a class for each.

**Instead:** write these files itself, outside the core's own steps.

## How are members told apart when they all list the same tag values?

**Decided:** by the member schema's own name.

**Why:** the lists say nothing about which member is meant.

**Instead:** try each member in turn.

## What does a choice with fields of its own become when a member is not an object?

**Decided:** a sealed class, as for any choice. The members that are objects have the fields, and the others are wrapped without them. Where the schema also says `type: object`, a member that is not an object is left out with a warning.

**Why:** `properties` says nothing about a value that is not an object, so text without the fields is valid.

**Instead:** raw JSON, which loses types the document gives; or the fields on the choice itself, `null` for text, which hides the difference between text and an object that lacks them.

## Can `copyWith` change the kind of a family's parent?

**Decided:** no. A child has its own `copyWith`, and the parent's leaves the kind out.

**Why:** changing it would make a value whose class and kind disagree.

**Instead:** leave `copyWith` off a parent.

## Where do the exceptions of an operation with several tags stand?

**Decided:** in the file of its first tag, and the other tags' classes use them from there.

**Why:** there is one set of exceptions for an operation, and a file has to hold it.

**Instead:** a file for exceptions alone.

## What is a success class called when there is only one success?

**Decided:** there is none. The body's class is named after the operation, without the status.

**Why:** the operation returns the body itself.

**Instead:** always add the status, which would change nothing when a second success is added.

## What does an operation offering both a form and a form with files become?

**Decided:** the form with files alone, where both have the same schema. Where that schema is also used elsewhere, it keeps its name there, and the class for the form with files ends in `Form`.

**Why:** only that form can send a file, and a file field is an `UploadFile` in it and text everywhere else.

**Instead:** a method for each form.

## What does a `style` that its place does not allow become?

**Decided:** the parameter is raw, a `String` sent as given, with a warning.

**Why:** the specification gives no result for it.

**Instead:** fall back to the place's default style.

## What does `allowReserved` leave as it is?

**Decided:** in a query, every reserved character of RFC 3986, and an escape such as `%2F` that the app wrote. Everything else is escaped. The parameter's doc comment says that `&` and `#` in a value change the address unless the app escapes them, and that a server may read `+` as a space. In a form body it leaves nothing: every value is escaped.

**Why:** the document asks for these characters to be sent as they are, and only the app knows which of them it means as text. A server decodes every field of a form, so escaping loses nothing there, while a bare `&` would start another field.

**Instead:** escape the characters that a query reads as its own structure, which sends another value than the document allows.

## Are the headers an `encoding` gives a part of a form sent?

**Decided:** no. The operation's doc comment and a warning name the part and its headers. A `Content-Type` among them is ignored without either, as the specification says, and the `contentType` of the `encoding` is sent.

**Why:** RFC 7578 says that a part of `multipart/form-data` must not have any other header.

**Instead:** send them as the document asks, or leave them out without saying so.

## How does an app reach what only its HTTP client knows?

**Decided:** `rawResponse`, on an `ApiResponse` and on every `ApiException`, is the object the client returned. Its type is `http.BaseResponse` or Dio's `Response<Object?>`, named by one alias. The status and headers are read from it.

**Why:** building an `http.Response` from it loses the address a redirect ended at, and whatever a platform's own client adds.

**Instead:** the rebuilt `http.Response`, which keeps the body's text but cannot stand for a download that is still arriving; or a type parameter for the client on `ApiResponse`, which every signature would carry although a package has one client.

## Where is the body of a failure?

**Decided:** in `body`, on every failure. It is decoded where the document describes it, and a `ReceivedBody` with the text and bytes everywhere else: an undocumented status, a body that could not be decoded, and a failure described without a body. With Dio, JSON in a `ReceivedBody` has been decoded and written again, and JSON that Dio could not decode leaves it empty: the failure is then an `UndecodableBodyException` whose `statusCode` is 0 and whose `headers` are empty.

**Why:** what a server sent against its document is what an app needs to see, and it is read the same way through both clients. Dio drops the whole answer when its own decoding fails, and that stays as Dio has it, as in `dart-dio`.

**Instead:** no `body` where the document describes none, which hides what was sent there; or, with Dio, read the answer in a decoder of the generator's own, which keeps the status, headers and text, but decodes every JSON answer more slowly and never in the background.

## How is a body read whose charset Dart does not know?

**Decided:** as UTF-8. Bytes that are not UTF-8 give an `UndecodableBodyException`, whose `body` holds them. UTF-16 and ISO-2022-JP can be valid UTF-8 byte for byte, so text in these is misread without a failure.

**Why:** an answer that is UTF-8 or ASCII under a name Dart does not know is then read rightly.

**Instead:** fail on every unknown charset, which refuses those answers too; or add a package that knows more of them.

## How does an app tell which JSON did not fit?

**Decided:** the `cause` of an `UndecodableBodyException`, and what `fromJson` throws, is a `JsonMismatch` wherever the JSON was read but does not fit. It names the type, the path inside it and the problem, and is a `FormatException` too.

**Why:** an app can report or handle the place without reading a message, whose wording may change.

**Instead:** a plain `FormatException` with a message; or also a list of the members of a choice that fitted, which no one has asked for.

## What is a number outside a strict limit called?

**Decided:** `NotGreaterThan` for `exclusiveMinimum` and `NotLessThan` for `exclusiveMaximum`. `TooSmall` and `TooLarge` stand for `minimum` and `maximum`.

**Why:** each names the comparison that failed, so a message to the user can say whether the limit itself is allowed.

**Instead:** `TooSmall` and `TooLarge` with a flag, which is easily overlooked.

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

**Decided:** one branch of small commits while the work is local, and a stack split by feature before any pull request.

**Why:** a reviewer can take in one feature at a time, and nothing is gained by splitting earlier.

**Instead:** one pull request for everything.
