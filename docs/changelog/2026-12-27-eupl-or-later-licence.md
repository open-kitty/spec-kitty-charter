---
okf_version: "0.2"
title: The repository is licensed under the EUPL-1.2 or later; earlier releases and the clients stay MIT
description: "Charter moves from MIT to the EUPL-1.2 or later, with an output exception and DCO sign-off; earlier releases and the Java and Python clients stay MIT."
doc_status: active
updated: 2026-12-27T00:00:00Z
type: Changelog
kind: Changelog
audience:
  - profile: charter-service-contributor
    guidance_text: Read this before you contribute, reuse the code, or ship a client.
---

# The repository is licensed under the EUPL-1.2 or later

**Charter is now licensed under the [EUPL-1.2](https://github.com/open-kitty/spec-kitty-charter/blob/main/LICENSE)
or, at your option, any later version of the EUPL**, by Open Kitty Community and contributors.
[NOTICE](https://github.com/open-kitty/spec-kitty-charter/blob/main/NOTICE) states the terms.

- **Earlier releases stay MIT.** Every revision of `main` before this change, and the releases made from them, remain
  available under the MIT License. The last MIT releases are `service-v0.1.0-rc.13`, `contract-charter-v0.2.0-rc.13`
  and `contract-packs-v0.1.0-rc.8`. The MIT text, with its Spec Kitty, Inc. and Open Kitty Community notices, is kept
  in `LICENSE-MIT`.
- **The generated clients stay MIT.** The Java client jar and POM and the Python client wheel carry `LICENSE-MIT` and
  declare MIT. *Changed on 2026-12-29: [the clients are under the EUPL too](/changelog/2026-12-29-clients-under-the-eupl/).*
- **Output exception.** Files the tools generate in, or copy into, a user's project may be used on any terms. The
  exception does not cover Charter itself.
- **Contributions** are made under the EUPL-1.2 or later, and every commit is signed off under the
  [Developer Certificate of Origin 1.1](https://github.com/open-kitty/spec-kitty-charter/blob/main/DCO). The pull request
  template asks for it.
- **The service and pack-doctor jars** carry the EUPL `LICENSE` and the `NOTICE` under `META-INF/`.
- **`kernel.validation`**: its copyright holder's grant now covers the EUPL-1.2 or any later version, as Charter is
  licensed (`kernel-validation-ATTRIBUTION.md`).
