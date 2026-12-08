# Convention File Schemas

Tagger and Digger publish JSON schemas for their convention files. Point your editor at a schema to get key
completion, descriptions, defaults, and errors for misspelled keys, wrong types, and regexes that are missing a
required named group before you run either tool.

| File                                       | Schema                       |
|--------------------------------------------|------------------------------|
| `.tagger`                                  | `tagger.schema.json`         |
| `.digger`                                  | `digger.schema.json`         |
| `.ze-great-tools`, `.zegreattools`, `.zgt` | `ze-great-tools.schema.json` |

The shared schema combines the Tagger and Digger schemas, so it accepts every setting of both tools and flags any
other key. The schemas use JSON Schema draft 2019-09.

## Schema URLs

Every release attaches the schemas as assets. Use the latest release:

```text
https://github.com/robertfmurdock/ze-great-tools/releases/latest/download/tagger.schema.json
```

Or pin a release by its version:

```text
https://github.com/robertfmurdock/ze-great-tools/releases/download/<version>/tagger.schema.json
```

The schemas are also checked into the repository's `schemas` directory, so they are available at any tag:

```text
https://raw.githubusercontent.com/robertfmurdock/ze-great-tools/<version>/schemas/tagger.schema.json
```

Replace `tagger.schema.json` with `digger.schema.json` or `ze-great-tools.schema.json` as needed. The shared schema
refers to the other two by relative path, so keep all three at the same location if you host copies yourself.

## Referencing a Schema

Add a `$schema` key to the file:

```json
{
  "$schema": "https://github.com/robertfmurdock/ze-great-tools/releases/latest/download/ze-great-tools.schema.json",
  "releaseBranch": "main",
  "minorRegex": "\\[minor\\]|feat:"
}
```

Digger, and Tagger when reading `.digger` or a shared file, ignore unknown keys, so `$schema` works in those files with
every release that reads them (3.10.0 and later). Tagger rejects unknown keys in `.tagger`; it accepts `$schema` there starting with release 3.11.0. On
older Tagger releases, map the schema in your editor instead of adding `$schema` to `.tagger`.

## Mapping a Schema in Your Editor

Because convention files have no `.json` extension, you can also associate a schema with the file name.

**VS Code** (`settings.json`):

```json
{
  "files.associations": {
    ".tagger": "json",
    ".digger": "json",
    ".ze-great-tools": "json",
    ".zegreattools": "json",
    ".zgt": "json"
  },
  "json.schemas": [
    {
      "fileMatch": [
        ".tagger"
      ],
      "url": "https://github.com/robertfmurdock/ze-great-tools/releases/latest/download/tagger.schema.json"
    },
    {
      "fileMatch": [
        ".digger"
      ],
      "url": "https://github.com/robertfmurdock/ze-great-tools/releases/latest/download/digger.schema.json"
    },
    {
      "fileMatch": [
        ".zgt",
        ".ze-great-tools",
        ".zegreattools"
      ],
      "url": "https://github.com/robertfmurdock/ze-great-tools/releases/latest/download/ze-great-tools.schema.json"
    }
  ]
}
```

**IntelliJ IDEA**: register the files as JSON under *Settings | Editor | File Types | JSON*, then add each schema URL
and its file name under *Settings | Languages & Frameworks | Schemas and DTDs | JSON Schema Mappings*.

The schemas describe what each file may contain. The tools still validate settings at runtime and report errors that
name the file or setting.
