---
title: Raw parts of a dart-nextgen package
---

`dart-nextgen` generates every operation and schema of a document. A part it has no form for is left raw: the app writes or reads that part itself. Each raw part has a doc comment saying why, and is listed at the end of generation.

What is raw:

- A schema is the JSON as it stands: `$dynamicRef` is not supported
- A schema is the JSON as it stands: its `allOf` combines schemas no Dart class can
- A schema is the JSON as it stands: the document gives a type that does not exist
- A parameter is a `String` sent as given: the specification does not define `spaceDelimited` for it
- A parameter is a `String` sent as given: the specification does not define the style `matrix` in the query
- A parameter is a `String` sent as given: the specification does not define `deepObject` for a single value
- A parameter is a `String` sent as given: the specification does not define how a list or an object inside another is written here
- A parameter is a `String` sent as given: `application/xml` is not written in a parameter
- A body, or a field of a form, is a `String` sent as given: classes are not written as XML
- An answer is the XML as text: classes are not read from XML
- A body, or a field of a form, is a `String` sent as given: classes are not written as `text/plain`
- An answer is the text as it arrives: classes are not read from `text/plain`
- A body is an `UploadFile` sent as given: `multipart/mixed` is not written
- An answer is the bytes as they arrive: `multipart/mixed` is not read
- A body, or a part of a multipart form, is an `UploadFile` sent as given: `application/yaml` is not written
- An answer is the bytes as they arrive: `application/yaml` is not read
- An answer is the bytes as they arrive: the document cannot say what each item of `text/event-stream` is
- A schema is the JSON as it stands: the document lacks `#/components/schemas/Nowhere`
- A security scheme is left to the HTTP client: the document gives it no kind the specification defines

The media types, styles and names above are examples: any other of the same kind is treated the same way.

The specification does not allow some of these. Generation then stops, unless it runs with `--skip-validate-spec`.
