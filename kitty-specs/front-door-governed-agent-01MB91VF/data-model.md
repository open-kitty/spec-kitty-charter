# Data model: the configuration reference

The reference page and `ConfigurationReferenceTest` share one record per key.

## Configuration key (a row of the page's "Service keys" table)

| Column | Meaning | Rule the test checks |
|---|---|---|
| Key | Canonical kebab form, in backticks, for example `charter.registration.enabled` | Every `charter.*` name in the merged metadata has exactly one row, and every row names a key in the metadata |
| Type | The metadata `type` with packages stripped: `Boolean`, `Integer`, `String`, `Path`, `Duration`, `DataSize`, `List<String>` | Equal to the stripped metadata type |
| Default | The metadata `defaultValue` as written in a property file (`false`, `60s`, `32MB`), `empty` for an empty list, `—` for none | Equal to the metadata default; `—` and `empty` mean the metadata has none or an empty list |
| Profile | `any`, or `container` for a key bound only under that profile | Not checked (the metadata has no profile) |
| Secret | `yes` or `no` | A `yes` row shows `—` as its default |
| Environment variable | The form a reader should use, for example `CHARTER_REGISTRATION_ENABLED`; where only one form works, that one (`CHARTER_CONTAINER_SECRETS_DIR`) | Not checked: two forms can bind, and the page names the one the walk or the code confirms |
| Meaning | One or two sentences | Not checked |

## Where the metadata comes from

- `spring-boot-configuration-processor` writes `META-INF/spring-configuration-metadata.json` into the jar of each module
  with `@ConfigurationProperties` records (`:packs`, `:deployable`).
- `service/deployable/src/main/resources/META-INF/additional-spring-configuration-metadata.json` declares the keys read
  by `@Value` or by hand: `charter.token`, `charter.scoped-tokens`, `charter.insecure-no-token`,
  `charter.api.base-path`, `charter.container.secrets-dir`. The processor merges it into `:deployable`'s file.
- The test reads every `META-INF/spring-configuration-metadata.json` on its classpath and keeps the `properties` whose
  `name` starts with `charter.`.

## Outside the check

A second table lists the Spring keys the shipped `application.yaml` sets and the start-up checks refuse
(`server.address`, `server.port`, `management.*`, `spring.jmx.enabled`, …). They are Spring's keys, not the service's,
so the test does not hold them; the table says so.
