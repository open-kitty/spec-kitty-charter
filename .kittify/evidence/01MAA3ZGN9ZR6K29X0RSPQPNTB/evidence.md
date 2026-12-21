# Op 01MAA3ZG: no published order of refusals on #818

Done in 77ae11c84, a fast-forward on 568be1f14, on the K5 guidance and the dispatcher's and lander's agreement.
- Five texts now say "refused 409, nothing written; which refusal answers is not contract".
- The 412 half of the order scenario is dropped. The reworked scenario passed when run on its own (6.3 s); the only failure in that filtered run was the switch-gate coverage check.
- The docs checks, cspell and markdownlint are clean.

A side incident while opening this Op: an over-broad `mv kitty-ops/01MA*.jsonl` moved 12 tracked Op records from the main checkout into this worktree. Both checkouts were restored from git before any commit. Nothing was lost or committed.
