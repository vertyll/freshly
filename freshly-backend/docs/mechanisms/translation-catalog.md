# Translation catalog

Text is data, not a build artifact. Modules ship defaults in files; an administrator
overrides them at runtime; a redeployment never touches an override.

---

## Why the text is data

A `messages_*.properties` file per language holds every context's copy in one place: nobody
owns it, adding a key means editing a file five modules also touch, and — the point —
changing a sentence requires a deployment. A typo in a user-facing error sits there until the
next release.

Here each module ships its defaults in files of its own, `i18n/<context>/<language>.json`, which are stored at start-up,
and an administrator's edit is a separate layer on top. The files hold text only, so a translator can work on them
without reading Java, and the context is in the path because every module is on one classpath.

## The two layers

|             | Source                                                         | Overwritten at start-up |
|-------------|----------------------------------------------------------------|-------------------------|
| `defaults`  | the owning module's `i18n/<context>/<language>.json`           | **yes, always**         |
| `overrides` | an administrator, through `PUT /translations/{key}/{language}` | **never**               |

Resolution is `override → default`, and the client shows the key itself when there is neither. A missing text shows
as its key on purpose: `error.user.notFound` on a screen says
exactly what is missing and where to add it.

The contract between the code and an administrator:

- the code owns the keys, and ships each with a text in at least one of the supported languages;
- an administrator gives the texts of the other supported languages, and may reword any;
- a key or a language is added only in the code, never through the API or an import.

So a module may declare a key in one language only: the application starts, and an administrator fills in the other, one
text at a time or by an import. Each language is on its own, so an override in one does not stop the other from
following its default. A key declared without any text, or with a blank one, stops the start. The build test still
demands a text for every error and permission, in one language at least.

Collapsing these into one map is the obvious simplification, and it destroys the feature.
The first time somebody fixes a typo in the UI and the next release silently reverts it,
nobody edits anything again.

Keeping them apart also buys the other direction: improving the text in the files still
reaches everyone who has not overridden that key.

## Outdated overrides

An override records the default it was written against.

When the module later changes that default, the override keeps winning — it must, or the edit was pointless — but `GET
/translations?status=OUTDATED` lists every override whose source has since changed, each with the default it was written
against in `overridden_default`. Without it, an override written against "Delete account" keeps serving after the source
becomes "Deactivate account", and the two say different things with nobody the wiser.

An administrator who still wants the override saves the same text again, which is then written against the new default;
one who wants the new default clears the override. An override equal to its default is none, and a text filled in where
the language had no default is outdated once the module declares one.

An entry gives its `translations`, one for each language: the `text` readers get, the `default_text`, whether it is
`customized`, the `overridden_default` of an outdated one, and in `override` who worded it and when. A text there is
none of is empty.

`status` also takes `MISSING`, the keys without a text in some language, and `OVERRIDDEN`.

## The message format is ICU

Patterns are [ICU MessageFormat](https://unicode-org.github.io/icu/userguide/format_parse/messages/),
checked here by ICU4J and rendered by the client, not in the format of the JDK's `java.text.MessageFormat`.

Plurals are the reason. Polish selects between `one`, `few` and `many` by a rule on the last
digits — 1 stacja, 2 stacje, 5 stacji, 22 stacje — and the JDK's `ChoiceFormat` picks a branch
by numeric threshold, so the rule has to be written out by hand and is still wrong at 22. ICU
carries the CLDR rules:

```text
Znaleziono {count, plural, one{# stację} few{# stacje} many{# stacji} other{# stacji}}.
```

Two more differences earn their keep.

**Arguments are named.** A translator editing `validation.size` sees `od {min} do {max}` and
does not have to work out which of two numbers `{0}` is. With the JDK formatter the two would be
told apart only by the iteration order of the constraint's attribute map, which is a way to
produce a sentence that is confidently wrong rather than obviously broken.

**An apostrophe only escapes before a brace.** `don't` survives. The JDK formatter renders it
as `dont`, silently, in exactly the languages that use apostrophes — which forces anything
built on it to skip formatting altogether when no arguments are passed.

`IcuMessages` in `platform/shared-i18n` is the one place ICU is named. It has two jobs:
compile-check a pattern and report the placeholder names it uses.

### Patterns are checked three times

| When                                        | By what                                      | On failure                      |
|---------------------------------------------|----------------------------------------------|---------------------------------|
| Build                                       | `ErrorMessageCoverageTest`                   | the build fails                 |
| Start-up, as a module declares its defaults | `TranslationKey.declare` / `refreshDefaults` | the application does not start  |
| Save, from the admin screen or an import    | `TranslationKey.override`                    | 400; an import is refused whole |

An unbalanced brace does not fail quietly — it throws when the message is rendered, which is
usually on an error path, in a request nobody was looking at.

The check covers the plural forms too. A plural must have every form its language has, `one`, `few`, `many` and `other`
in Polish, `one` and `other` in English, and no other, so a missing `many` or a misspelled `fwe` is refused; `other`
alone is enough where the wording does not depend on the number.

The build test also checks that a key uses **the same placeholders in every language**. The
call site passes one set of arguments; a Polish string naming `{limit}` where the English one
names `{max}` renders the placeholder literally, and only for Polish readers.

### An override may not invent a placeholder

`TranslationKey.override` refuses text with a placeholder no default of the key uses: nobody
fills it in, and it renders as a literal `{limit}`, although the translation looks saved cleanly. Leaving one out is
fine, as "Too short" says enough without `{min}`, and so is reordering — that is the point of naming them.

The defaults of all languages count, as the code fills in the same placeholders whatever the language; a text in a
language without a default is checked by those of the others. Whether a text without a placeholder still says enough is
for the person who writes it: no check can tell.

The rule lives in the aggregate rather than in a service, so the admin endpoint and the
spreadsheet import cannot disagree about it. The grammar itself arrives as a method argument
(`MessageGrammar`), which keeps ICU out of the domain while leaving the invariant where it
belongs.

## Spreadsheet import and export

A translator can export the catalog to a spreadsheet and import it back: [Translation
spreadsheet](translation-spreadsheet.md).

## Migrations: the three things registration cannot do

Renaming, retiring or moving a key between modules is a migration: [Translation migrations](translation-migrations.md).

## Keys nobody declares any more

After every catalog has registered, whatever is stored and was not declared is marked an
orphan, and `GET /translations/orphans` lists it in `items`.

Marked, not deleted: the defaults are gone but somebody's override may not be, and deleting
it would throw away work to save a row. Retiring a key is a deliberate act — that is what
the migration is for.

The sweep runs only once every catalog has registered: a refused one stops the start before it, so no key of a broken
module is ever taken for an orphan.

## Shape

```text
platform/shared-i18n/
└── IcuMessages             validate, placeholders — the only place ICU is named

platform/shared-lang/i18n/
├── TranslationCatalogue            SPI — a module declares its defaults
├── TranslationMigration            SPI — a module declares a one-off change
└── TranslationMigrationOperations  rename, retire, reassign

platform/shared-web/i18n/
├── TranslationFiles              reads `i18n/<context>/<language>.json`, refusing a key written twice
└── PlatformTranslationCatalogue  the platform's own keys

modules/translation/
├── translation-domain/          TranslationKey, SupportedLanguage, MessageGrammar, TranslationError
├── translation-application/     bundle, resolve, list, override, register, import, export
└── translation-infrastructure/  Mongo, controllers, catalogue registrar, resolver,
                                 ICU grammar adapter, POI spreadsheet
```

The platform does not depend on the module, and `platformDoesNotDependOnAnyModule` enforces it: it declares its own
keys through the same SPI as every module, and never asks for a text.

Each context keeps its own keys in its own `i18n/<context>` files, which its `*TranslationCatalogue` names, exactly as
it declares its own permissions. Adding a key touches one module.

## The API

The endpoints are in the Swagger UI. Three things about them are not visible there:

**The bundle is public and has to be.** The sign-in page needs its labels before anyone has
signed in.

**The ETag is not decoration.** A bundle is a few hundred keys and every page load needs all
of them. `Cache-Control: no-cache` makes a browser ask each time, so a correction is never
shown late, and the second request onward is an empty 304 until somebody edits
something; without it, this feature is a tax on every request. The tag is a hash of the
resolved content, not a timestamp — so it changes when the text does and not when a redeployment
rewrites identical defaults.

**The bundle's address accepts two letters and nothing else.** The endpoint is public, so whatever path it has is what
the filter chain permits — and a plain single-segment variable matches any single segment, including `orphans`,
which would then reach method security unauthenticated: one layer where the design intends two.
`PublicEndpointRegistry` cannot catch this, because a pattern is correct in isolation and wrong beside its siblings.
`{language:[a-z][a-z]}` matches a language code and no sibling, and `FreshlyApplicationTest` pins it.

Keys cannot be created through the API at all; see
[the module](../../modules/translation/README.md#keys-cannot-be-created-through-the-api).

## The language of a request

The bundle's address names the language, and every other answer carries keys, so no answer depends on
`Accept-Language` and none needs `Vary`. The one use of the header is the sign-in, whose language goes to Keycloak as
`ui_locales`. Languages are named by the BCP 47 tags `en` and `pl`; a tag with a country, such as `pl-PL`, is for a
client that writes dates and numbers.

## Decisions worth knowing

**No fallback to another language.** A key with no Polish text renders as the key, not as
the English. A Polish reader silently served English cannot tell that from a translation
somebody chose; a raw key is visibly wrong and names what to fix. Nor does a miss throw — on
the error path that would bury the error being reported under a 500.

**Registration runs on every start-up.** Same reasoning as `PermissionSeeder`: a module
deployed after the store was first populated would otherwise never register, and its keys
would resolve to themselves forever with nothing reporting it. Safe only because
registration touches `defaults` alone.

**One context may not declare another's key.** `TranslationKey.refreshDefaults` refuses it,
and `ErrorMessageCoverageTest` fails the build first. Unchecked, two modules would overwrite
each other's text on alternate boots — a fault that presents as a caching bug.

**A refused default stops the start.** Registration collects every refusal of a module and fails with all of them, by
key and reason, before it stores any text of that module. An application that started without some of its texts would
show their keys to readers, with only a line in the log to say why. The usual cause, besides a broken pattern, is a key
that moved between modules, which is a [migration](translation-migrations.md).

**One cache, single-instance-correct.** Bundles are cached in memory and evicted wholesale on any edit; why that is
safe only on one instance is in
[the module](../../modules/translation/docs/mechanisms/translation-caches.md).

**The client renders errors, not the server.** A problem document carries `code` and `params`, and the client, which
holds the catalog already, translates them: [Error responses](error-responses.md).

**Not multi-tenant.** One set of overrides for the installation. Adding a discriminator "in
case" would put a field in the key of every lookup on the hot path for a requirement that
does not exist. If it ever does, `TranslationKey`'s identity changes and the collection needs
a migration — the honest cost, written down.

## Field validation carries keys too

A rejected field carries a key too: [Error responses](error-responses.md).
