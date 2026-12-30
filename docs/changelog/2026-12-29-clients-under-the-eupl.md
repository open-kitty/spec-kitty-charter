---
okf_version: "0.2"
title: The Java and Python clients are licensed under the EUPL-1.2 or later
description: "From 0.2.0 on, the published Java and Python clients have Charter's own license, the EUPL-1.2 or later. Client releases up to 0.2.0-rc.13 stay MIT."
doc_status: active
updated: 2026-12-29T00:00:00Z
type: Changelog
kind: Changelog
audience:
  - profile: charter-service-contributor
    guidance_text: Read this before you ship a client, or software that contains one.
---

# The Java and Python clients are licensed under the EUPL-1.2 or later

**From `0.2.0` on, the published Java and Python clients are under the
[EUPL-1.2](https://github.com/open-kitty/spec-kitty-charter/blob/main/LICENSE) or, at your option, any later version**, as
the rest of Charter. They were MIT. The Operator decided it on 29 December 2026: "It's simpler to have everything be EUPL
1.2".

- **Check this before you upgrade** if you distribute software that contains a client.
- **A client you generate yourself** from the published contract may be used on any terms. The output exception in
  [NOTICE](https://github.com/open-kitty/spec-kitty-charter/blob/main/NOTICE) now says so.
- **Earlier client releases stay MIT**, up to and including `0.2.0-rc.13`.
- **In the packages:** the jars, the Python wheel and the container image carry `LICENSE`, `NOTICE` and `LICENSE-MIT`, the
  text that `NOTICE` names for the earlier MIT releases. The clients' metadata and source
  headers name the EUPL-1.2 or later.
- **The Maven packages and the container image** now say "or later" in their metadata too.
