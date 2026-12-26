---
okf_version: "0.2"
title: The docsite moves to Doc Kitty 0.9.1 and the Open Kitty theme
description: "The site pins @open-kitty/doc-toolkit 0.9.1 and wears the Open Kitty theme from @open-kitty/design 0.1.1; the Brain Kitty logo is retired in favor of the Open Kitty shield."
doc_status: active
updated: 2026-12-26T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0003-docs-follow-doc-kitty
  - guides/docsite
audience:
  - profile: charter-service-contributor
    guidance_text: Read this before you change the docsite's theme or its toolkit pin.
---

# The docsite moves to Doc Kitty 0.9.1 and the Open Kitty theme

**The docsite runs on the released Doc Kitty 0.9.1 and wears the Open Kitty look** (Operator instruction,
26 December 2026).

- **Toolkit:** `site/package.json` pins `@open-kitty/doc-toolkit` 0.9.1, relocked with npm. The site keeps listing
  the add-ons it uses at the versions the toolkit pins: `starlight-openapi` 0.27.0 and `@astrojs/markdown-satteri`
  0.4.4 for the contract reference, `playwright` 1.62.1 for build-mode diagrams. The diagram cache key in the
  `docs-site` workflow moves to 0.9.1 with the pin.
- **Theme:** the site passes `openKittyTheme` from `@open-kitty/design` 0.1.1 in place of the toolkit's Spec Kitty
  theme. Pages show the Open Kitty shield as logo and favicon and use its self-hosted typefaces.
- **Logo:** the Brain Kitty logo (`site/src/assets/brain-kitty.png`) is removed: the product-line logos are no
  longer used (Operator, 26 December 2026). The product line names in the docs are unchanged.
- **Javadoc:** the aggregated Javadoc's stylesheet copies the colors and type stacks of `@open-kitty/design` 0.1.1,
  so it matches the docsite. It ships no font files.
- **Credits:** the [docs home](/) credits the Open Kitty shield and the two typefaces.
