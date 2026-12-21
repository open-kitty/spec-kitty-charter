# Op 01MAA59W: fix the tactic YAML that #817 landed (split from #824)

Commit f433fb69a fixes it: two copies plus the manifest re-stamp.
- charter validate: 18/18 tactics and 25/25 generated.
- Every charter-pack and generated YAML file parses.
- The bundle is compliant on an export.

Cause: #817's last wording fix was not parsed or validated before it was pushed.
