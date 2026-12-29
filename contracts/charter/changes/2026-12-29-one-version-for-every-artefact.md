### Changed

- **`getInfo` reports one version three times** (ADR-0103). From 0.2.0 on, one Charter release `v<version>` publishes the
  service, both contracts and the clients at the same version, so `contractVersion`, `packsContractVersion` and
  `serviceVersion` are equal. Their descriptions say so; no field, type or operation changes, and a generated client need
  not regenerate for it. A development build now reports its `-SNAPSHOT` as `packsContractVersion`, where it named the last
  packs contract release.
