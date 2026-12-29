---
okf_version: "0.2"
title: Security updates of dependencies
description: The service moves to Spring Boot 4.1.4, with Tomcat 11.0.30 and Jackson 3.1.9, and the Python client requires urllib3 2.8.0 or later.
doc_status: active
updated: 2026-12-29T00:00:00Z
type: Changelog
kind: Changelog
related:
  - guides/service-build
  - guides/generate-a-client
audience:
  - profile: contract-consumer
    guidance_text: Read this if you install the Python client, or generate your own; the urllib3 it accepts changes.
  - profile: charter-service-contributor
    guidance_text: Read this for which advisories the update closes and whether they could reach the service.
---

# 2026-12-29 — Security updates of dependencies

**The service and the Python client no longer bring, or accept, a library version with a known advisory.**

- **The service runs on Spring Boot 4.1.4** (was 4.1.1). Its jar holds Tomcat 11.0.30 (was 11.0.24) and Jackson 3.1.9
  (was 3.1.5).
- **Tomcat: five critical advisories closed.** They are in DIGEST and FORM login, security constraints, `RewriteValve`
  and the server name check of TLS over HTTP/2. The service uses none of these: it checks its token itself and speaks
  plain HTTP/1.1.
- **Jackson: seven high or moderate advisories closed.** The one closest to the service is slow parsing of a very long
  number written as text. Only a client with a valid token could try it.
- **The Python client requires `urllib3>=2.8.0`** (was `>=2.7.0`, a version with three known advisories). The set CI
  installs already pinned 2.8.0. If you [generate your own client](/guides/generate-a-client/), ask for that version.
