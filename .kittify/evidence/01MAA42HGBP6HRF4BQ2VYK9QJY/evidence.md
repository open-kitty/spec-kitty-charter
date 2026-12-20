# Op 01MAA42H: the survivor outcome, follow-up to #817 (#824)

Draft PR #824, commit 710996261.
- The survivor outcome "simplify, remove or move the code" is added to the charter, the tactic (both copies), the ADR-0062 decision-7 annotation and a proposed amendment, service-build.md and the changelog. It is marked Proposed for the Operator at merge and cites the K5 guidance of 2026-12-20.
- It also fixes the tactic YAML parse failure that #817 landed. That was the author's own defect, from #817's last wording fix.
- Checks: charter validate 18/18 tactics and 25/25 generated; bundle compliant on an export; docs checks clean; CI green (9 success, 5 skipped).
