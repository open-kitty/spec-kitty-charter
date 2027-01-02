# Data model: the pack-authoring loop

Nothing is stored. These are the values the new operations answer.

## PackCheck (answer of both checks)

| Member | Meaning | Rule |
|---|---|---|
| `valid` | Whether the draft causes no problem, and everything was checked | True exactly when `problems` is empty and `completeness` is `complete` |
| `completeness` | `complete`, or `partial` when a check was not made | ADR-0101 |
| `problems` | The problems the draft causes, in the order of the checks | Each is the problem a registration answers for the fault, with its code, violations and packs |
| `existingProblems` | Item check only: the problems the stored pack has without the draft | Never makes the draft invalid |
| `notChecked` | The checks that were not made, each with the reason | Empty when `completeness` is `complete` |
| `diagnostics` | Findings that do not make the draft invalid, such as `file_not_held` | As a registration answers them |
| `_links` | `pack`, when a pack is stored under the identifier | |

## The checks, in order

| Check | Asks | Needs |
|---|---|---|
| `content` | Are the files well formed, and do they follow the pack rules? | an archive that can be opened |
| `location` | Can the service write a pack here? | nothing |
| `identity` | May this pack have this identity and name here? | a readable `pack.yaml` |
| `version` | Does the version move forward? (whole pack only) | `content`, and the stored pack |
| `mutability` | Do the packs involved permit these changes? | `content`, and the stored pack |
| `inbound` | Does another pack still refer to something the draft removes? | `content`, and the stored pack |
| `closure` | Do the draft and the stored packs still fit together? | `content`, `identity` |
| `activations` | Do the stored activations still work with it? | `closure` |

Invariants:

- The stored pack is looked up once, apart from the identity check, so a faulty identity does not hide the later checks.
- A whole draft that equals the stored pack is valid after `version`, as its registration ends `unchanged` there.
- A fault that `inbound` reports is not reported again by `closure`.
- A check that could not run, in whole or in part, is in `notChecked`.
- For one state of the stored packs and activations, `valid` of a whole draft and the outcome of its registration agree.

## PackTemplate (answer of both template reads)

Name, path, content, encoding (`text` or `base64`), sha256, size and links, as `MissionSkeleton` has them. A Mission Type's
template also links its Mission Type.

## Pack archive

Entries are the files the pack revision covers, below one directory named after the pack identifier. They are in path order, with one fixed
time, no owner and one mode. Nothing else is in the archive.
