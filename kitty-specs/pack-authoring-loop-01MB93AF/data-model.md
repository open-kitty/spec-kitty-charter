# Data model: the pack-authoring loop

Nothing is stored. These are the values the new operations answer.

## PackCheck (answer of both checks)

| Member | Meaning | Rule |
|---|---|---|
| `valid` | Whether a registration, or a single-item write, would accept the draft now | True exactly when `problems` and `notChecked` are both empty |
| `problems` | The problems, in the order of the checks | Each is the problem a registration answers for the fault, with its code, violations and packs |
| `notChecked` | The checks that were not made, each with the reason | Empty when every check ran |
| `diagnostics` | Findings that do not make the draft invalid, such as `file_not_held` | As a registration answers them |
| `_links` | `pack`, when a pack is stored under the identifier | |

## The checks, in order

| Check | Asks | Needs |
|---|---|---|
| `content` | Are the files well formed, and do they follow the pack rules? | an archive that can be opened |
| `identity` | May this pack have this identity and name here? | a readable `pack.yaml` |
| `version` | Does the version move forward? (whole pack only) | `identity` |
| `mutability` | Do the packs involved permit these changes? | `content` |
| `inbound` | Does another pack still refer to something the draft removes? (whole pack only) | `content` |
| `closure` | Do the draft and the stored packs still fit together? | `content`, `identity` |

Invariants:

- A check that could not run is in `notChecked`, never silently absent.
- An empty `problems` with a non-empty `notChecked` is not a valid draft.
- For one state of the stored packs, `valid` and the outcome of a registration agree.

## PackTemplate (answer of both template reads)

The members of `MissionSkeleton`, without the Mission Type: name, path, content, encoding (`text` or `base64`), sha256, size
and links.

## Pack archive

Entries are the files the pack revision covers, below one directory named after the pack identifier. They are in path order, with one fixed
time, no owner and one mode. Nothing else is in the archive.
