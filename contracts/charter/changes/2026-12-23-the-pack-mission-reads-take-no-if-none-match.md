### Fixed

- The pack-scoped mission reads (`getPackMissionType`, `getPackMissionStep`, `getPackMissionSkeleton`) take no
  `If-None-Match`, as their contract has said since #487. Before, a matching `If-None-Match` answered `304`: their
  `ETag` is the pack revision, which does not cover what their body now resolves from the packs a pack depends on. They
  answer `200` with the current body whatever `If-None-Match` says.
