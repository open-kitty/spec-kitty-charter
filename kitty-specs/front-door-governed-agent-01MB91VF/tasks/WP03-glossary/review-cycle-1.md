---
affected_files: []
cycle_number: 1
mission_slug: front-door-governed-agent-01MB91VF
reproduction_command:
reviewed_at: '2027-01-01T18:54:13Z'
reviewer_agent: claude::reviewer-renata
wp_id: WP03
---

# WP03 review, cycle 1 (lexical-larry, in-session subagent)

0 HIGH, 2 MEDIUM, 4 LOW, 1 NIT. All folded in `2a6b7ee20`, one corrected on evidence.

1. MEDIUM, docsite.md diagram sentence. Reviewer: no page has a PlantUML fence, so build mode never fails. Evidence
   against: a local build that found Chromium stopped on the pack-schema pages with `PlantUML failed to render`
   (`ECONNREFUSED`). Folded: the PlantUML stage exists only in build mode, the server's default URL is named, and client
   mode has no PlantUML stage.
2. MEDIUM, Selection: Mission types are `selected.mission_type` (`missionTypes` is refused); `reason` `selected` only
   when nothing else puts the artifact in force.
3. LOW, Activation: created by `PUT` or `POST`; a preset is applied to an existing one.
4. LOW, Fallback profile: `foundation` names and locks `generic-agent`.
5. LOW, Charter service: the token is needed for `/api/v1` and `/mcp`, not for the health check.
6. LOW, the guides' lowercase "the charter service": aligned in five guides.
7. NIT, Charter service: a process is started from the jar, not the jar.

Out of scope, to file: `docs/architecture/offering-and-activation.md` still names `missionTypes` in six places.
