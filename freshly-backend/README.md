# Freshly — backend

Air quality monitoring. A **modular monolith**: one process, five bounded contexts, each
internally a hexagon.

## Layout

```text
freshly-backend/
├── buildSrc/                    convention plugins + HexagonalClasspathCheck
├── platform/                    not bounded contexts
│   ├── shared-lang/             FRAMEWORK-FREE — errors, paging, VersionGuard, ports
│   ├── shared-authz/            FRAMEWORK-FREE — authorization published language + SPI
│   ├── shared-i18n/             FRAMEWORK-FREE — ICU message patterns
│   ├── shared-infra/            transaction proxy, logger adapter, cache manager, MongoDB indexes
│   ├── shared-web/              problem details, ETag, paging response, annotations
│   ├── shared-security/         filter chain, method security, role extraction
│   └── shared-archunit/         the rules, as tests
├── modules/
│   ├── useraccess/              ← reference module; clone this shape
│   ├── permission/
│   ├── airquality/
│   ├── translation/             editable UI text; see docs/mechanisms/translation-catalog.md
│   └── auth/                    browser sessions on Keycloak's hosted sign-in pages
└── bootstrap/                   the only bootJar; owns application*.yml, profiles: `local` (default) and `prod`
```

Each context is **three Gradle projects**, not one:

```text
<context>-infrastructure ──► <context>-application ──► <context>-domain
```

## Running it

The profile is mandatory: `local` or `prod`. The permission seeder and the translation
registrar populate their collections on first boot.

**Mongo has to run as a replica set**, a single node included. Every inbound port goes through
a transaction, and multi-document transactions are not available on a standalone server — so a
standalone one starts and then fails at the first write. `docker-compose.local.yml` starts it as
one, together with Redis for the sign-in sessions, Keycloak (realm and client secrets from
`keycloak/realm-export.json`) and maildev, which receives Keycloak's e-mails:

```bash
docker compose -f ../docker-compose.local.yml up -d   # Mongo :27017, Redis :6379, Keycloak :9000, maildev :1025/:1080
./gradlew :bootstrap:bootRun
```

The tests start the same MongoDB and Redis with Testcontainers: `TestcontainersConfiguration` names the images at the
tags `docker-compose.local.yml` and the cluster run, so a version change updates all three.

Sign in at <http://localhost:8080/auth/authorize> (register with
`?register=true`); Keycloak's pages handle the rest and send you back to Swagger UI with a
session, so its requests carry your token. The local realm has `admin@freshly.local` (`ADMIN`)
and `user@freshly.local`, both with the password `freshly-local`; e-mails land in maildev at
<http://localhost:1080>. The terms and the privacy policy are served at `/legal/terms.html`
and `/legal/privacy.html`, and Keycloak links them from the terms every new account accepts.

`application-local.yml` holds every value the local profile needs; `application-prod.yml`
holds only `${...}` references to the environment.

What the application waits for is bounded in `application.yml`: MongoDB acknowledges a write once a majority of the
replica set holds it, and connecting, choosing a server and reading a reply have timeouts (`application.mongodb`);
Redis commands and connections have `spring.data.redis.timeout` and `connect-timeout`; Keycloak has the timeouts of
`spring.http.clients`, and GIOŚ its own, `application.airquality.gios`. Requests run on virtual threads.

## Production

The image runs with the `prod` profile, which takes its settings from the environment:

| Variable                                                                | Purpose                                                                                |
|-------------------------------------------------------------------------|----------------------------------------------------------------------------------------|
| `MONGO_HOST`, `MONGO_PORT`, `MONGO_DATABASE`, `MONGO_REPLICA_SET_NAME`  | MongoDB, reached over TLS                                                              |
| `MONGO_USERNAME`, `MONGO_PASSWORD`, `MONGO_AUTH_DATABASE`               | its account, and the database that keeps it                                            |
| `REDIS_HOST`, `REDIS_PORT`, `REDIS_PASSWORD`                            | Redis, which holds the sessions, reached over TLS                                      |
| `INTERNAL_CA_CERT`                                                      | the certificate those of MongoDB and Redis are verified against, `file:` before a path |
| `KEYCLOAK_REALM_URL`                                                    | the realm at its public address                                                        |
| `KEYCLOAK_BACKCHANNEL_REALM_URL`                                        | the same realm at Keycloak's in-cluster address                                        |
| `KEYCLOAK_CLIENT_SECRET`                                                | the client that signs people in                                                        |
| `KEYCLOAK_ADMIN_CLIENT_SECRET`                                          | the client that manages accounts                                                       |
| `AUTH_CALLBACK_URL`, `AUTH_POST_LOGIN_URL`                              | where Keycloak returns and where it lands                                              |
| `CORS_ALLOWED_ORIGINS`                                                  | the origins whose pages may call the API                                               |
| `CURSOR_KEY`                                                            | the AES key that seals cursors: `openssl rand -base64 32`                              |
| `API_PUBLIC_URL`                                                        | where clients reach the API, which the links between pages begin with                  |
| `AIRQUALITY_SYNC_ENABLED`                                               | whether the measurements are fetched on a schedule                                     |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM` | SMTP                                                                                   |

None has a default, so the application does not start without one.

## API documentation

```bash
./gradlew docs   # Javadoc of the platform libraries: build/docs/javadoc/index.html
```

The same site is published to GitHub Pages by `.github/workflows/javadoc.yml` on every push to `main`
that touches `platform/`.

An air quality level may gain a value without the API being broken, so the OpenAPI description lists the values as
`examples` after the words "Extensible enum.", not as a closed `enum`: a client has a default for one it does not
know. `OpenEnumerations` does it, for the types `OpenApiModels` names.

`ApiDescriptionTest` writes the description to `bootstrap/build/openapi/openapi.json`, and CI lints it with Spectral
by the rules in `config/spectral/ruleset.yaml`, most of which follow the Zalando guidelines. By hand, after the tests:

```bash
npx --yes @stoplight/spectral-cli@6.17.1 lint bootstrap/build/openapi/openapi.json --ruleset config/spectral/ruleset.yaml --fail-severity warn
```

## Verifying the architecture

```bash
./gradlew checkHexagonalDependencies   # framework on an inner classpath -> build fails
./gradlew checkArchitecture            # the above, plus every module's ArchUnit tests
./gradlew checkNullMarkedPackages      # a package carrying code but no @NullMarked
```

The first two overlap deliberately. The Gradle task reads the resolved `compileClasspath`
and catches frameworks arriving transitively; ArchUnit works at class level and catches what
a classpath cannot express — a `@Document` on a domain model, a port declared as a class,
one module reaching into another's internals.

The third guards a different kind of failure. NullAway checks exactly what JSpecify marks,
and a package does not mark its subpackages — so a package added without a
`package-info.java` is silently not checked, and the build stays green.

See `docs/hexagonal-layering.md` for the rules and what the framework-free constraint
buys.

## Comments

`platform/` carries Javadoc and nothing else: it is a published language used by every
module, and a caller reads it without reading the implementation. Modules, `bootstrap` and the
build scripts carry a comment only where the code cannot say why it is as it is — a type, a
method name and an error constant say what a paragraph would repeat, and a paragraph that drifts
is worse than no paragraph. Wider decisions live in the module READMEs and `docs/`.

## Module boundaries

A module may reach another **only** through that module's inbound ports, and **only**
from its own infrastructure layer, where an anti-corruption adapter translates.

Today `auth` is the only context that reaches another — `useraccess` — via
`auth-infrastructure/acl`. `AuthArchitectureTest` declares that neighbor and the rules
enforce the boundary.

## Where to start reading

| If you want to understand           | Read                                     |
|-------------------------------------|------------------------------------------|
| The shape every module follows      | `modules/useraccess/` and its README     |
| Why the inner layers have no Spring | `docs/hexagonal-layering.md`             |
| How a browser signs in              | `modules/auth/README.md`                 |
| What is shared, and why             | `docs/shared-modules.md`                 |
| How text is stored and edited       | `docs/mechanisms/translation-catalog.md` |
| Known limitations of the design     | `docs/known-limitations.md`              |

Every module has a README covering the decisions specific to it.

## Documentation checks

The Markdown is formatted and linted with [markright](https://github.com/vertyll/markright), at the version the
[Docs workflow](../.github/workflows/docs.yml) pins. Install that version, from an archive of its
[release](https://github.com/vertyll/markright/releases) or with `cargo install --locked markright@VERSION`, then run:

```bash
markright fmt
markright check
```

`fmt` rewrites what it can; `check` reports the rest and fails on any issue, as the workflow does on every push and
pull request, and `check --fix` does both in one run. [`.markright.toml`](../.markright.toml) chooses the formatters
and linters and what each one skips.
