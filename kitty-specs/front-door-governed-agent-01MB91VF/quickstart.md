# Quickstart: check this Mission's outcome

1. **The reference holds.** `./gradlew :deployable:test --tests '*ConfigurationReferenceTest' --tests '*ShippedConfigurationTest'`
   on Java 25 passes; deleting one row of `docs/guides/configuration-reference.md` makes it fail naming the key.
2. **The walk.** In an empty directory, follow `README.md` "Try it", `docs/guides/run-the-service.md` and
   `docs/guides/connect-an-agent-over-mcp.md` on a free port. The guide's check lists your activation.
3. **The docs gates.** `python3 scripts/docs/check_docs.py` (all checks), markdownlint-cli2 and cspell report no error.
4. **No stale front door.** `grep -rn "0\.2\.x" README.md docs/guides` finds nothing that tells a core user to install
   it; `grep -rn "127.0.0.1:8080" README.md docs/guides deploy` finds nothing.
5. **The glossary.** `docs/glossary/` names `general-purpose`, and defines Activation, Selection, Registration, Mission
   and Charter.
