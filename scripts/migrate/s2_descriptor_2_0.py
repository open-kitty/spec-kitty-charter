#!/usr/bin/env python3
"""Move every pack descriptor in this repository to the descriptor shape 2.0 (ADR-0095; DC-12, DC-21).

Run from anywhere inside the repository, with no dependency beyond the standard library:

    python3 -I scripts/migrate/s2_descriptor_2_0.py           # rewrite the files
    python3 -I scripts/migrate/s2_descriptor_2_0.py --check   # list what would change, write nothing; exit 1 if any

It is mechanical and re-runnable: a second run changes nothing. It edits text, never re-serializes, so comments and
layout stay as written. It reads the files git tracks, and it does three things:

1. **schema_version "2.0".** Every pack descriptor declares `schema_version: "2.0"`: a declared value is rewritten,
   and a descriptor without one gets the line as its first key. A descriptor is found
   - in a `pack.yaml` file (the whole file);
   - in a Gherkin doc string of a `.feature` file, and in a Java text block, as a YAML block whose top-level keys
     include `pack_id` and are descriptor keys (or include `pack_version` and `name` beside an undeclared one);
   - in a Java string literal that starts with `pack_id: ` and whose statement names `pack_version`: the literal gets
     `schema_version: "2.0"\\n` in front.
2. **Settlements carry a version.** An `overrides` entry of the earlier shape, `{artifact, member}`, in a descriptor
   found as above, becomes `{artifact, member, version}`, where `version` is the `pack_version` of the member: the
   descriptor with that `pack_id` in the same scenario, else the same Background, file or repository. When no such
   descriptor is found, or it is found at two versions, the script fails and names the entry: it never guesses. An
   entry in a Java string built at run time cannot be resolved here, so the script names it and fails until it is
   written with its `version`.
3. **org-fragment is drg-fragment.** The file kind token `org-fragment` becomes `drg-fragment` in code, fixtures and
   contract files (`.java`, `.kts`, `.py`, `.json`, `.yaml`, `.yml`, `.feature`). Prose and records (Markdown, the
   CHANGELOGs, `docs/`, `kitty-specs/`, `kitty-ops/`) keep their wording; `org-fragment-missing`, core's code, is
   not the token.

An error-handling fixture that must keep an earlier shape carries the marker `s2-migration: keep` in a comment on the
descriptor's first line or the line before it (YAML `#`, Java `//`); the script leaves that descriptor as written. A
line that names the kind's earlier name on purpose (its history) carries the same marker on it or on the next line.
"""

from __future__ import annotations

import argparse
import re
import subprocess
import sys
from dataclasses import dataclass, field
from pathlib import Path

VERSION = "2.0"
VERSION_LINE = f'schema_version: "{VERSION}"'
KEEP = "s2-migration: keep"
SELF = "scripts/migrate/s2_descriptor_2_0.py"

DESCRIPTOR_KEYS = {
    "schema_version",
    "pack_id",
    "pack_version",
    "parent_pack",
    "name",
    "pack_level",
    "depends_on",
    "overrides",
    "requires_core",
    "pack_drg",
    "mutability_policy",
    "fallback_profile",
}

RENAME = re.compile(r"(?<![\w-])org-fragment(?![\w-])")
RENAME_SUFFIXES = {".java", ".kts", ".py", ".json", ".yaml", ".yml", ".feature"}
RENAME_EXCLUDED_PREFIXES = ("docs/", "kitty-specs/", "kitty-ops/", ".kittify/")

KEY = re.compile(r"^( *)([A-Za-z_][A-Za-z0-9_-]*):(?:\s|$)")
TOP_PACK_ID = re.compile(r"^( *)pack_id:\s*\S")
JAVA_LITERAL = re.compile(r'"pack_id: ')


class MigrationError(Exception):
    """A descriptor the script cannot move without guessing."""


@dataclass
class Block:
    """A descriptor found as a YAML block: its lines [start, end) of one region of a file, at one indentation."""

    path: str
    start: int
    end: int
    indent: int
    scope: tuple[int, int]
    background: tuple[int, int] | None
    keys: dict[str, int] = field(default_factory=dict)


def indent_of(line: str) -> int:
    return len(line) - len(line.lstrip(" "))


def blank(line: str) -> bool:
    stripped = line.strip()
    return not stripped or stripped.startswith("#")


def scalar(line: str) -> str:
    value = line.split(":", 1)[1].split(" #", 1)[0].strip()
    return value.strip("'\"")


# ---- regions: where a YAML descriptor can stand ------------------------------------------------------------------


def regions(path: str, lines: list[str]) -> list[tuple[int, int]]:
    """The line ranges of a file that hold YAML: the whole file, a feature's doc strings, a Java file's text blocks."""
    if path.endswith("pack.yaml"):
        return [(0, len(lines))]
    if path.endswith(".feature"):
        return delimited(lines, lambda line: line.strip().startswith('"""'), lambda line: line.strip().startswith('"""'))
    if path.endswith(".java"):
        return delimited(lines, lambda line: line.rstrip().endswith('"""'), lambda line: '"""' in line)
    return []


def delimited(lines: list[str], opens, closes) -> list[tuple[int, int]]:
    found = []
    i = 0
    while i < len(lines):
        if opens(lines[i]):
            j = i + 1
            while j < len(lines) and not closes(lines[j]):
                j += 1
            found.append((i + 1, j))
            i = j + 1
        else:
            i += 1
    return found


def feature_scopes(lines: list[str]) -> tuple[list[tuple[int, int]], tuple[int, int] | None]:
    """The scenario sections of a feature file, and its Background section when it has one."""
    heads = [i for i, line in enumerate(lines) if re.match(r"\s*(Scenario|Scenario Outline|Example|Background|Rule):", line)]
    sections = []
    background = None
    for n, head in enumerate(heads):
        end = heads[n + 1] if n + 1 < len(heads) else len(lines)
        sections.append((head, end))
        if re.match(r"\s*Background:", lines[head]):
            background = (head, end)
    return sections, background


def blocks(path: str, lines: list[str]) -> list[Block]:
    """Every descriptor of a file, found as a YAML block."""
    sections, background = feature_scopes(lines) if path.endswith(".feature") else ([], None)
    found = []
    for lo, hi in regions(path, lines):
        seen: set[int] = set()
        for i in range(lo, hi):
            m = TOP_PACK_ID.match(lines[i])
            if not m or i in seen:
                continue
            indent = len(m.group(1))
            # The block is every line around the pack_id at its indentation or deeper; a blank line or a comment
            # does not end it.
            start = i
            while start - 1 >= lo and (blank(lines[start - 1]) or indent_of(lines[start - 1]) >= indent):
                start -= 1
            end = i + 1
            while end < hi and (blank(lines[end]) or indent_of(lines[end]) >= indent):
                end += 1
            keys = {}
            for k in range(start, end):
                km = KEY.match(lines[k])
                if km and len(km.group(1)) == indent:
                    keys.setdefault(km.group(2), k)
            seen.update(range(start, end))
            names = set(keys)
            if "pack_id" not in names:
                continue
            if not (names <= DESCRIPTOR_KEYS or {"pack_version", "name"} <= names):
                continue
            first = min(keys.values())
            if KEEP in lines[first] or (first > 0 and KEEP in lines[first - 1]):
                continue
            scope = next(((a, b) for a, b in sections if a <= i < b), (0, len(lines)))
            found.append(Block(path, start, end, indent, scope, background, keys))
    return found


# ---- the version of a member -------------------------------------------------------------------------------------


@dataclass
class Known:
    """A descriptor's pack_id and pack_version, and where it stands."""

    path: str
    line: int
    pack_id: str
    version: str


def known(path: str, lines: list[str], block: Block) -> Known | None:
    if "pack_id" not in block.keys or "pack_version" not in block.keys:
        return None
    return Known(path, block.keys["pack_id"], scalar(lines[block.keys["pack_id"]]), scalar(lines[block.keys["pack_version"]]))


def version_of(member: str, entry: Block, line: int, index: list[Known]) -> str:
    """The pack_version of the member, from the nearest scope that holds it; never a guess."""
    same_file = [k for k in index if k.path == entry.path and k.pack_id == member]
    scopes = [
        [k for k in same_file if entry.scope[0] <= k.line < entry.scope[1]],
        [k for k in same_file if entry.background and entry.background[0] <= k.line < entry.background[1]],
        same_file,
        [k for k in index if k.pack_id == member],
    ]
    for candidates in scopes:
        versions = sorted({k.version for k in candidates})
        if len(versions) == 1:
            return versions[0]
        if len(versions) > 1:
            raise MigrationError(
                f"{entry.path}:{line + 1}: the member {member} stands at the versions {', '.join(versions)}; write the "
                "entry's version by hand"
            )
    raise MigrationError(f"{entry.path}:{line + 1}: no descriptor of the member {member} is found; write the entry's version by hand")


# ---- the rewrite of one descriptor -------------------------------------------------------------------------------


def migrate_block(lines: list[str], block: Block, index: list[Known]) -> list[tuple[int, list[str]]]:
    """The edits of one descriptor, as (line, replacement lines) pairs, applied bottom-up by the caller."""
    edits: list[tuple[int, list[str]]] = []
    pad = " " * block.indent
    if "overrides" in block.keys:
        edits.extend(settlement_edits(lines, block, index))
    if "schema_version" in block.keys:
        k = block.keys["schema_version"]
        if scalar(lines[k]) != VERSION:
            edits.append((k, [pad + VERSION_LINE]))
    else:
        first = min(block.keys.values())
        edits.append((first, [pad + VERSION_LINE, lines[first]]))
    return edits


def settlement_edits(lines: list[str], block: Block, index: list[Known]) -> list[tuple[int, list[str]]]:
    head = block.keys["overrides"]
    later = [k for k in block.keys.values() if k > head]
    stop = min(later) if later else block.end
    edits = []
    flow = lines[head].split(":", 1)[1].strip()
    if flow.startswith("["):
        edits.extend(flow_edits(lines, head, block, index))
        return edits
    k = head + 1
    while k < stop:
        line = lines[k]
        stripped = line.lstrip()
        if stripped.startswith("- {"):
            edits.extend(flow_edits(lines, k, block, index))
            k += 1
            continue
        if stripped.startswith("- "):
            item_indent = indent_of(line) + 2
            fields = {}
            j = k
            while j < stop:
                text = lines[j].lstrip()
                if j > k and (text.startswith("- ") or indent_of(lines[j]) < item_indent) and lines[j].strip():
                    break
                body = text[2:] if j == k else text
                fm = re.match(r"([a-z_]+):\s*(.*)$", body)
                if fm:
                    fields[fm.group(1)] = (j, fm.group(2).strip().strip("'\""))
                j += 1
            if "member" in fields and "version" not in fields and "replaces" not in fields:
                version = version_of(fields["member"][1], block, k, index)
                last = max(line_no for line_no, _ in fields.values())
                edits.append((last, [lines[last], " " * item_indent + "version: " + version]))
            k = j
            continue
        k += 1
    return edits


def flow_edits(lines: list[str], k: int, block: Block, index: list[Known]) -> list[tuple[int, list[str]]]:
    line = lines[k]

    def add_version(m: re.Match) -> str:
        body = m.group(1)
        entries = dict(
            (part.split(":", 1)[0].strip(), part.split(":", 1)[1].strip().strip("'\""))
            for part in body.split(",")
            if ":" in part
        )
        if "member" not in entries or "version" in entries or "replaces" in entries:
            return m.group(0)
        return "{" + body.rstrip() + ", version: " + version_of(entries["member"], block, k, index) + "}"

    rewritten = re.sub(r"\{([^{}]*)\}", add_version, line)
    return [(k, [rewritten])] if rewritten != line else []


# ---- Java string literals ----------------------------------------------------------------------------------------


def java_literal_edits(path: str, lines: list[str]) -> tuple[list[str], list[str]]:
    """Each string literal that starts a descriptor gets the version line in front; and the dynamic old entries."""
    problems = []
    out = list(lines)
    for i, line in enumerate(lines):
        kept = KEEP in line or (i > 0 and KEEP in lines[i - 1])
        if kept:
            continue
        statement = " ".join(lines[i : i + 3])
        if JAVA_LITERAL.search(line) and "pack_version" in statement and "schema_version" not in line:
            out[i] = JAVA_LITERAL.sub(lambda m: '"schema_version: \\"2.0\\"\\npack_id: ', line, count=1)
        if re.search(r'member: "\s*\+', line) and "version:" not in line and "version:" not in lines[min(i + 1, len(lines) - 1)]:
            problems.append(f"{path}:{i + 1}: an overrides entry built at run time names no version; write it by hand")
    return out, problems


# ---- the run -----------------------------------------------------------------------------------------------------


def tracked(root: Path) -> list[str]:
    listed = subprocess.run(["git", "ls-files", "-z"], cwd=root, check=True, capture_output=True).stdout
    return sorted(name for name in listed.decode("utf-8").split("\0") if name)


def candidates(files: list[str]) -> list[str]:
    return [f for f in files if f.endswith("pack.yaml") or f.endswith(".feature") or f.endswith(".java")]


def run(root: Path, check: bool) -> int:
    files = tracked(root)
    texts: dict[str, list[str]] = {}
    found: dict[str, list[Block]] = {}
    index: list[Known] = []
    for path in candidates(files):
        if path.startswith(RENAME_EXCLUDED_PREFIXES):
            continue
        file = root / path
        if file.is_symlink() or not file.is_file():
            continue
        try:
            text = file.read_text(encoding="utf-8")
        except UnicodeDecodeError:
            continue  # a fixture that is not text is an error-handling fixture: left as it is
        lines = text.split("\n")
        texts[path] = lines
        found[path] = blocks(path, lines)
        index.extend(k for k in (known(path, lines, b) for b in found[path]) if k)

    changed: dict[str, str] = {}
    problems: list[str] = []
    for path, lines in texts.items():
        edits: list[tuple[int, list[str]]] = []
        for block in found[path]:
            try:
                edits.extend(migrate_block(lines, block, index))
            except MigrationError as error:
                problems.append(str(error))
        out = list(lines)
        for line_no, replacement in sorted(edits, key=lambda e: e[0], reverse=True):
            out[line_no : line_no + 1] = replacement
        if path.endswith(".java"):
            out, dynamic = java_literal_edits(path, out)
            problems.extend(dynamic)
        if out != lines:
            changed[path] = "\n".join(out)

    for path in files:
        if path == SELF or path.startswith(RENAME_EXCLUDED_PREFIXES) or Path(path).suffix not in RENAME_SUFFIXES:
            continue
        if Path(path).name.upper().startswith("CHANGELOG"):
            continue
        current = changed.get(path)
        if current is None:
            file = root / path
            if file.is_symlink() or not file.is_file():
                continue
            try:
                current = file.read_text(encoding="utf-8")
            except UnicodeDecodeError:
                continue
        renamed = "\n".join(
            line if KEEP in line or (n + 1 < len(lines) and KEEP in lines[n + 1]) else RENAME.sub("drg-fragment", line)
            for lines in [current.split("\n")]
            for n, line in enumerate(lines)
        )
        if renamed != current:
            changed[path] = renamed

    if problems:
        print("\n".join(problems), file=sys.stderr)
        print(f"{len(problems)} descriptor(s) cannot be moved without guessing; nothing was written", file=sys.stderr)
        return 2
    for path in sorted(changed):
        print(path)
        if not check:
            (root / path).write_text(changed[path], encoding="utf-8")
    print(f"{len(changed)} file(s) {'would change' if check else 'changed'}", file=sys.stderr)
    return 1 if check and changed else 0


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__.split("\n\n", 1)[0])
    parser.add_argument("--check", action="store_true", help="list the files that would change; write nothing")
    args = parser.parse_args()
    top = subprocess.run(["git", "rev-parse", "--show-toplevel"], check=True, capture_output=True, text=True)
    return run(Path(top.stdout.strip()), args.check)


if __name__ == "__main__":
    sys.exit(main())
