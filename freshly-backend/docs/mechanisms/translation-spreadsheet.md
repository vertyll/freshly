# Translation spreadsheet

How the catalog travels to a translator and back without freezing defaults as overrides.

For a translator who does not want an admin screen, and for reviewing a few hundred strings
at once.

`GET /api/translations/export` downloads it (`translations:read`) and `POST /api/translations/import` applies an
edited copy (`translations:edit`); both are in the Swagger UI.

The sheet has the columns `key, module, en, pl`, always under these names, one row per key, sorted by module then key.
Cells carry the **effective** text — the override if there is one, the default otherwise — and an overridden cell is
shaded, so a reviewer can see what has been edited without a second column saying so. The header row and the key column
are frozen.

**The header row is fixed, and never translated.** An import checks it before anything else, so
it must not depend on who exported the file or in what language they were working. A file with other columns is refused
with `error.translation.importWrongColumns`, which names those it must have.

## What the import does with a cell

| Cell                                                  | Outcome                                    |
|-------------------------------------------------------|--------------------------------------------|
| Equal to the text the catalog has                     | unchanged, and not checked                 |
| Equal to the default                                  | the override is **cleared**, not rewritten |
| Anything else                                         | saved as an override                       |
| Blank, where the language has a default               | an error                                   |
| Blank, where the language has no default              | the text is missing; an override goes away |
| Not a compilable ICU pattern, or with the wrong forms | an error, with the reason                  |
| With a placeholder no default of the key uses         | an error, with the placeholder             |

A row whose key no module declares, or whose key is in the file twice, is an error of the whole row.

The second line is the one worth dwelling on. Export writes the effective text, so a file that
is downloaded and re-uploaded unchanged would otherwise turn **every default in the catalog
into an override** in one request. From then on, improving the source text in code would
never reach anyone. Treating "same as the default" as "no override" is what makes a round trip
a no-op.

## All of the file or nothing

Every row is checked before anything is stored. When anything is wrong the import answers `400` with
`error.translation.importRejected`, and its `params` list every error at once, so the file is corrected once rather
than one upload at a time:

```json
{
  "count": 1,
  "rejections": [
    { "row": 57, "key": "validation.size", "language": "pl",
      "code": "error.translation.unknownPlaceholders",
      "params": { "key": "validation.size", "language": "pl", "placeholders": "limit" } }
  ]
}
```

`row` is the number the spreadsheet shows, and `language` is `null` when the error concerns the whole row. A rejection
carries a `code` and its parameters rather than a sentence, like every other error in this API, so a client translates
it the same way it translates everything else.

An import that was taken answers with the number of keys it changed and did not, `updated` and `unchanged`. A key that
is not in the file keeps its texts.

**Keys still cannot be created this way.** A row with an invented key is refused, exactly as `PUT` refuses one.
