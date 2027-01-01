---
affected_files: []
cycle_number: 1
mission_slug: front-door-governed-agent-01MB91VF
reproduction_command:
reviewed_at: '2027-01-01T18:40:04Z'
reviewer_agent: claude::reviewer-renata
wp_id: WP02
---

# WP02 review, cycle 1 (reviewer-renata, in-session subagent)

0 HIGH, 2 MEDIUM, 7 LOW, 1 NIT. All folded in `51eaa97ab`.

1. MEDIUM, connect-an-agent-over-mcp: "connect by `localhost`, `127.0.0.1` or `[::1]`". The jar listens on
   `127.0.0.1` only, so `[::1]` (and `localhost` resolved to `::1` first) is refused the connection. Fix: connect to
   `127.0.0.1`; name the other two as accepted `Host` names.
2. MEDIUM, README / run-the-service upgrader route: core's guide says `pack_level: project`, which decides nothing
   here (ADR-0095); glossaries are missing from what to re-author. Fix: say so; add glossary terms.
3. LOW, the 403 with no `code` also answers an `Origin` or `Sec-Fetch-Site` header.
4. LOW, the digest strips `\n` while the helper strips all whitespace: use `tr -d '[:space:]'`.
5. LOW, `> scoped-tokens` overwrites an existing list: use `>>`.
6. LOW, the qualification claims a restart and the stdin-header curl the walk record does not show: record the
   re-check in the walk record.
7. LOW, the switch Javadocs still say a flag is read at every request.
8. LOW, the removed `charter.registration.enabled` row said it needs `charter.config-root`: keep that.
9. LOW, the usability scripts' examples use port 8080.
10. NIT, "each redirect target is checked again" sits in the deadline bullet.
