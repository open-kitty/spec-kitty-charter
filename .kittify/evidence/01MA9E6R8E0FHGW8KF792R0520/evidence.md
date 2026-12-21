# Op 01MA9E6R: review findings on #817

An opposed-lens subagent reviewed #817 and found 1 HIGH, 3 MEDIUM, 4 LOW and 3 NIT. All are fixed in 89d84303e; the review comment on #817 lists them.

Further evidence gathered:
- The two red runs, 45101937079 and 45618347444, each failed on `:routing` at 83.5 % against an unmeasured floor of 90, plus a timed-out packs shard. Their job logs show this.
- No group with a measured floor has fallen below it in this workflow's 12 runs.
- The independent probe changes the `readBack` reading: with the mutant, pack-validation's gate still turns a broken tactic red, with another reason.

Not checked: the `READ_BACK_FAILED` and `pack.yaml` paths, and the open-packs testing doctrine after open-packs#326.
