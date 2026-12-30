# Problems

The kinds of problem the API answers with. The `type` of a problem document (RFC 9457) is the address of its section
here, its `title` is the heading, and its `code` is the key of the text a client shows: [Error
responses](mechanisms/error-responses.md).

A refusal that says no more than its status, such as a path that leads nowhere or a missing permission, has no
section: its type is `about:blank`, and the status says it all.

An address here is part of the API: a heading is never changed once released.

## Airquality data not found

**Status 404**, code `error.airquality.dataNotFound`. There are no measurements for what was asked. Ask for another
station or other days.

## Airquality invalid coordinates

**Status 400**, code `error.airquality.invalidCoordinates`. The coordinates are not on the globe. Send a latitude from
-90 to 90 and a longitude from -180 to 180.

## Airquality invalid date range

**Status 400**, code `error.airquality.invalidDateRange`. The first day is after the last one. Swap them.

## Airquality provider response invalid

**Status 502**, code `error.airquality.providerResponseInvalid`. The air quality service answered with data that
cannot be read. Send the same request later.

## Airquality provider unavailable

**Status 502**, code `error.airquality.providerUnavailable`. The air quality service did not answer. Send the same
request later.

## Airquality station not found

**Status 404**, code `error.airquality.stationNotFound`. There is no such station, or there is none any more. Read the
list of stations again and use an identifier from there.

## Already exists

**Status 409**, code `error.common.alreadyExists`. What was to be added is there already; two requests added it at
once. Read the one there is.

## Concurrent modification

**Status 409**, code `error.common.concurrentModification`. Somebody else changed the same entry at the same time.
Read it again and repeat the change.

## Malformed if match

**Status 400**, code `error.common.malformedIfMatch`. The `If-Match` header does not carry one version this API
issued. Send the `ETag` of the last answer as it is.

## Permission blank role

**Status 400**, code `error.permission.blankRole`. The name of the role is blank. Name the role.

## Permission role not found

**Status 404**, code `error.permission.roleNotFound`. The role has no permissions here. Read the list of roles again.

## Permission unknown permission

**Status 400**, code `error.permission.unknownPermission`. No module declares this permission. Use one of the
permissions the API lists.

## Translation blank override

**Status 400**, code `error.translation.blankOverride`. The new text is blank. Send a text, or remove the change to
return to the default one.

## Translation import rejected

**Status 400**, code `error.translation.importRejected`. The spreadsheet has errors, listed row by row, and nothing
was imported. Correct the rows and send the file again.

## Translation import too large

**Status 400**, code `error.translation.importTooLarge`. The spreadsheet has more rows than `limit` of the parameters.
Send it in parts.

## Translation import unreadable

**Status 400**, code `error.translation.importUnreadable`. The file cannot be read as a spreadsheet. Export the texts,
change them in that file and send it.

## Translation import wrong columns

**Status 400**, code `error.translation.importWrongColumns`. The first row of the sheet does not name the columns in
`expected` of the parameters. Keep the first row of the export as it is.

## Translation invalid key format

**Status 400**, code `error.translation.invalidKeyFormat`. The key is not made of segments joined by dots. Use a key
of the catalog.

## Translation invalid pattern

**Status 400**, code `error.translation.invalidPattern`. The text is not a valid ICU message; `reason` in the
parameters says why. Correct its syntax, such as an unclosed brace.

## Translation key not found

**Status 404**, code `error.translation.keyNotFound`. There is no such key in the catalog, or there is none any more.
Read the catalog again and use an identifier from there.

## Translation override not found

**Status 404**, code `error.translation.overrideNotFound`. The key has no changed text in this language. Nothing is
left to remove.

## Translation unattributable author

**Status 400**, code `error.translation.unattributableAuthor`. The access token names no user, so the change has no
author. Sign in as a person whose token carries a username.

## Translation unknown placeholders

**Status 400**, code `error.translation.unknownPlaceholders`. The text uses arguments its message is not given;
`placeholders` in the parameters names them. Use only the arguments of the default text.

## Translation unsupported language

**Status 400**, code `error.translation.unsupportedLanguage`. The application is not translated into this language.
Use one of the languages the API lists.

## Unreadable body

**Status 400**, code `validation.unreadableBody`. The body of the request cannot be read: it is not valid JSON, or a
value has another type. Send a body as the description of the API gives it.

## User already active

**Status 409**, code `error.user.alreadyActive`. The user is active already. Nothing is left to do.

## User already exists

**Status 409**, code `error.user.alreadyExists`. The account of this person has been added before. Change the one
there is.

## User already inactive

**Status 409**, code `error.user.alreadyInactive`. The user is turned off already. Nothing is left to do.

## User not found

**Status 404**, code `error.user.notFound`. There is no such user, or there is none any more. Read the list of users
again and use an identifier from there.

## User roles empty

**Status 400**, code `error.user.rolesEmpty`. A user has to have a role. Name at least one.

## User self deactivation

**Status 409**, code `error.user.selfDeactivation`. An administrator cannot turn off their own account. Ask another
administrator.

## User unknown roles

**Status 400**, code `error.user.unknownRoles`. The identity provider has no such roles; `roles` in the parameters
names them. Use the roles it has.

## Validation failed

**Status 400**, code `error.common.validationFailed`. Fields of the request are not valid; `fields` names each with
the key of its text. Correct those fields and send the request again.

## Version mismatch

**Status 412**, code `error.common.versionMismatch`. The entry has changed since the version in `If-Match` was read.
Read it again and decide whether the change still holds.
