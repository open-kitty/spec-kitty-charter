# Discovery: Front door to a governed agent

Mission `front-door-governed-agent-01MB91VF`, software-dev, target branch `mission/front-door-governed-agent`.
Issues: #944, #945 (filed for this Mission), #230, #932, #234. Grounded on main `b7ea025ab` (2027-01-01).

## Sources read

- `AGENTS.md`, `.kittify/charter/charter.md`, `docs/development/issue-tracker.md`, `docs/plans/milestones.md`.
- Charter service (MCP, contract `0.3.0`): `get_guidance` for `spec-kitty-charter`, software-dev/specify
  (revision `sha256:044eb143…`, fingerprint `sha256:a38958b2…`); `SPEC_KITTY_DOCS_CONVENTIONS` (active, required).
- Wayfinder `docs/README.md` on origin/main. Nothing here changes a contract between components, so no ADR there
  bears on a decision (ADR-0005/0006: Charter owns its own configuration and documentation).
- Core `v4.0.0`: release notes; `docs/guides/how-to/governance/connect-to-a-charter-service.md`;
  `docs/guides/how-to/installation/upgrade-to-4-0.md` section 3 ("Re-author governance and template overrides").
- Charter `v0.3.0` release page; Open Packs `v0.8.1` release page.
- The walk: [research/walk-2027-01-01.md](research/walk-2027-01-01.md).

## What main already delivers (PR #941, merged 2027-01-01 16:11 UTC)

The brief was written against an older main. PR #941 already:

- rewrote README "Using it with Spec Kitty": core 4.0.0 reads `0.3.x`, install `spec-kitty-cli[charter]==4.0.0`,
  link to core's connection guide (`README.md`, "Using it with Spec Kitty");
- rewrote `run-the-service.md:68` ("Spec Kitty 4.0.0 reads final `0.3.x` releases");
- routed `.kittify/charter-packs` users to core's upgrade guide (`run-the-service.md:472-477`);
- added `run-the-service.md:95-100` "Give a client less than the full token" (points at the container page for format
  and scopes);
- moved the MCP guide's examples to `18080` (`connect-an-agent-over-mcp.md:46-63`).

#944 and #945 were re-scoped by comment to what is left.

## Decisions

- **D1. The Mission runs in its own clone** (Operator, 2027-01-01), not the T3 worktree: `mission create` works in
  the repository root checkout, which the parallel session shares. Found afterwards: `mission create
  --owned-checkout <path>` would have let a linked worktree own the Mission; noted for the Operator.
- **D2. #944 is what is left on main.** (a) A route for upgraders who had `.kittify/charter/charter.md`: core 4.0.0
  no longer reads it; re-author what still applies as a project pack (`run-the-service.md` "Add your project's own
  pack") or contribute reusable content to Open Packs, as core's upgrade guide section 3 says. (b) Release procedure
  step 4 (`service-build.md`, "Step 4: Write the release page") asks the page to say which Spec Kitty core release
  reads it. (c) The `v0.3.0` release page still says "If you use Spec Kitty core with Charter, stay on `0.2.x`";
  this Mission drafts the replacement, and the Operator applies it (a release page is published text).
- **D3. #945: the MCP guide is self-contained for the jar.** It makes the agent's token and its digest line, starts
  (or restarts) the jar with `CHARTER_SCOPED_TOKENS`, connects, asks `list_activations` and shows the answer, and has
  a troubleshooting section from the refusals the walk reproduced. The scope table stays in the container guide's
  "Scoped tokens"; the MCP guide names the two scopes it needs and why.
- **D4. One host port, `18080`.** The compose example publishes `127.0.0.1:18080:8080`; the container guide's
  host-side commands use `18080`; inside the container the port stays `8080` (`application-container.yaml`, the
  `EXPOSE`). `generate-a-client.md` uses `18080`. No test pins the compose host port
  (`ShippedConfigurationTest` checks image, env file, profile and the secrets mount only).
- **D5. #230 follows the issue: generated metadata, a reference page, a test.** `spring-boot-configuration-processor`
  on `:packs` and `:deployable` generates `META-INF/spring-configuration-metadata.json` for the six
  `@ConfigurationProperties` records. The keys read with `@Value` or by hand (`charter.token`,
  `charter.scoped-tokens`, `charter.insecure-no-token`, `charter.api.base-path`, `charter.container.secrets-dir`)
  are declared in `additional-spring-configuration-metadata.json`. A test in `:deployable` reads the merged metadata
  from the classpath and the reference page's table, and fails on a key missing on either side, a type or default
  that disagrees, or a secret shown with a default. The three hand-kept lists become links to the page.
- **D6. #932: correct the source, rebuild.** `site/.contextive/definitions.yaml` names Open Packs' aggregator
  `built-in` as current in several definitions (lines 25, 113, 125, 333, 522 at `b7ea025ab`; some mention "built-in"
  as the retired level label, which stays). Add canonical terms: Activation, Selection, Registration, Mission, and
  Charter (the service). Rebuild `docs/glossary/` with the pinned toolkit.
- **D7. #234: the image is published; narrow the issue.** `ghcr.io/open-kitty/spec-kitty-charter/charter-service:0.3.0`
  is public: anonymous pull token, tags `0.2.0` and `0.3.0`, index `sha256:b561499b…` for linux/amd64 and
  linux/arm64, with a Sigstore bundle of SLSA provenance v1 as its referrer. Delivered from the issue: the build on a
  pinned Temurin 25 base (`deploy/image/Dockerfile:8`), non-root user `65532`, fixed port, container profile only,
  secrets by env or `configtree`, release job with `packages: write` on that job (`release-packages.yml`), no
  `latest` by decision (same file, header), compose example and how-to, smoke test (`scripts/release/smoke-image.sh`),
  rehearsal builds without publishing. Left: **an SBOM** (`build-image.sh:26` passes `--sbom=false`), and **git in
  the image** (the git pack source needs git 2.43.0+; `run-in-a-container.md:183` says to build on top). #234 is
  narrowed to those two; no change to the image in this Mission.

## Configuration inventory (for #230)

From the code at `b7ea025ab`; file:line references are in the subagent inventory summarized here.

- `@ConfigurationProperties`: `charter` (`StorageProperties`: `config-root`; `CharterProperties`: `worktree-id`),
  `charter.registration` (`enabled`, `staging-dir`), `charter.guide-fetch` (`allowed-hosts`, `timeout`, `max-size`,
  `max-redirects`), `charter.pack-sources.{https,git,filesystem}.*`, `charter.container` (`allowed-hosts`).
- Read another way: `charter.token`, `charter.scoped-tokens`, `charter.insecure-no-token` (`GuardWiring`),
  `charter.api.base-path` (`@Value`, default `/api/v1`, about 45 sites), `charter.container.secrets-dir`
  (placeholder in `application-container.yaml:10`), the `--configRootLocation` alias (`application.yaml:52`).
- Spring keys the shipped yaml sets or the start-up checks refuse (`server.address`, `server.port`,
  `management.*`, `spring.jmx.enabled`, …): listed on the page as "what the service sets and refuses", not as
  service keys, and outside the metadata test.
- Guides wrong about behaviour: `service-build.md:437-438` and `run-in-a-container.md:179` say a source flag "is
  read at every request"; the switches are built once at start (`RegistrationWiring.java:62-63`,
  `PackSourceWiring.java:60-71`), so a change needs a restart. `run-in-a-container.md:164` says the start stops when
  the configuration root is unset; it always falls back to `${user.home}/.spec-kitty/charter`, and the container
  check refuses a root that is not an existing absolute directory.

## Configuration to report (not repaired)

- `spec-kitty --version` is 4.0.0; `.kittify/metadata.yaml` in the T3 worktree said 4.0.0rc10 (main has since been
  upgraded to 4.0.0 by `1950c1d0e`).
- The root checkout's local git identity is `spec-kitty auto-rebase`; commits here use the global identity.
- No service listens on `18080` on this machine; the shared Charter answers on `18190`.

## Open questions

- **Q1 (plan).** Does the configuration processor take descriptions from record `@param` javadoc under Spring Boot
  4.1.4? If not, descriptions come from the page only, and the test compares key, type and default.
- **Q2 (Operator, after the Mission).** Apply the drafted `v0.3.0` release page text.
- **Q3 (Operator, on #234).** Add git to the published image, or keep "build on top" as the decision.

## Plan point (2027-01-01)

- **Q1** stays open into implement: whether the processor takes record `@param` javadoc as descriptions. The test
  compares key, type and default only, so the answer changes no design.
- **Adversarial challenge of the dependency decision** (plan prompt, `adversarial-squad-deployment`): deferred to the
  review before merge, where one lens takes the build change and its supply-chain evidence (plan.md, "Supply chain").
  Reason: the processor comes from the release train the build already verifies, declares no dependency, and runs
  only at compile time; a separate squad now would review a design the Operator has just confirmed. Disposition of
  its findings is recorded in the review comment.
