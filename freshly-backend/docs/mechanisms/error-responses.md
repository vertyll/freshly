# Error responses

What the API answers when it refuses a request: a key and its arguments, which the client
translates for the reader.

Left to Hibernate Validator, a rejected field answers with its default message —
`"size must be between 3 and 50"`. English regardless of `Accept-Language`, absent from the
store so nobody can edit it, and unbranchable without matching prose against it. Half the API
would return keys and half sentences.

Each rejected field carries a key instead, and is named as the client sent it, in `snake_case`:

```json
{
  "type":   "https://github.com/vertyll/freshly/blob/main/freshly-backend/docs/problems.md#validation-failed",
  "title":  "Validation failed",
  "status": 400,
  "code":   "error.common.validationFailed",
  "fields": [
    { "field": "username", "code": "validation.size", "params": { "min": 3, "max": 50 } },
    { "field": "email", "code": "validation.email", "params": {} }
  ]
}
```

**The server sends no text.** The client holds the catalog of the reader's language already, from
`GET /translations/{language}`, so it looks `code` up there and renders the ICU pattern with `params`. A refusal is
the same document in every language: it can be compared, cached and logged, and the wording an administrator changes
reaches the reader without the error path reading the store. `detail`, optional in RFC 9457, is therefore left out.

**`type` is the address of a page that explains the problem.** Each kind has a section in
[Problems](../problems.md), whose heading is also its `title`. A refusal that says no more than its status, such as a
missing permission, has no `type`, which means `about:blank`.

**Keys are derived from the constraint type, not written on the annotation.** The obvious
approach is `@Size(message = "{validation.username.tooLong}")`, and it permanently excludes
that text from the store: Hibernate Validator resolves `{...}` through its own
`ResourceBundle`, not Spring's `MessageSource`. It also means a key per field per
constraint, hundreds of them, each written by hand.

Deriving gives one key per constraint kind interpolated with the constraint's own
attributes. `validation.size` with `min` and `max` covers every `@Size` in the application.

The cost is that a field cannot have bespoke wording. If one ever needs it, the fix is a key
derived from the field name falling back to the generic one — not a message attribute.

`params` travels alongside so that a translation interpolates the numbers rather than hard-coding
them.

No annotation carries a `message` attribute, so there is no
`ValidationMessages_*.properties` to keep in step with anything.

## The id of a request

Every response, a refusal included, returns the id its request was followed by in `X-Flow-ID`, and every line logged for
the request has it, so whoever reports a fault can say which request it was. The id is the one the caller sent, if it is
1 to 128 letters, digits and `/`, `+`, `_`, `-` or `=`, and a new UUID otherwise. `FlowIdFilter` in `shared-web`
takes it before every other filter, and `logging.pattern.correlation` prints it before the name of the logger.
What no request began, a run of a scheduled job, gets an id of its own from `FlowIdSchedulerCustomizer`.
