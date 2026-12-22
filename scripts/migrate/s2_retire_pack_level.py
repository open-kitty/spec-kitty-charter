#!/usr/bin/env python3
"""Remove the retired pack level from this repository's Java test sources, mechanically (ADR-0095; design §14.5).

Run from anywhere inside the repository, with no dependency beyond the standard library:

    python3 -I scripts/migrate/s2_retire_pack_level.py           # rewrite the files
    python3 -I scripts/migrate/s2_retire_pack_level.py --check   # list what would change, write nothing; exit 1 if any

Then format with `./gradlew spotlessApply`: the script edits text and never re-flows a line.

It is mechanical and re-runnable: a second run changes nothing, since every edit removes what it matches. It reads the
`.java` files git tracks under `service/*/src/test/`, `service/*/src/testFixtures/` and `client-java/src/test/`, and
the `expected.json` of the planted packs and load fixtures, and it changes only the shape WP07 removed from main code,
never an assertion's meaning:

1. **The `PackLevel` import goes**, and so does a declaration whose type is `PackLevel` or `Optional<PackLevel>` (a
   local variable or a field, on its own statement), and a formal parameter of either type.
2. **The constructors lose their level argument, by arity**: `new ConfiguredPack(id, level)` becomes
   `new ConfiguredPack(id)`, `new PackLocation(name, level, root)` becomes `new PackLocation(name, root)`, and
   `new PackRoot(name, level, locator)` becomes `new PackRoot(name, locator)`, whatever the level argument is.
3. **Records WP07 narrowed lose the removed component, by arity**: `MergedClosure.Winner` (5 to 4, its `level`),
   `EffectivePrompt` (4 to 3, its `diagnostics`), `PromptFacts.DeclaredSlot` (2 to 1, its `holdsText`),
   `WholePackStore.LoadedPack` (7 to 6, its `warnings`) and `PackSetVerdict.PackResult` (6 to 4, its `level` and its
   `setCheck`); `PromptSlotRules.faults(parse, versioned)` loses its `versioned` flag and
   `StoreRead.assembly(..., warnings)` its `warnings`.
4. **A level argument goes from any other call**: `PackLevel.X`, `Optional.of(PackLevel.X)`,
   `Optional.<PackLevel>empty()` and `ExamplePacks.level(...)` (or `Optional.of` of it), except as an argument of a
   collection factory or an assertion (`List.of`, `Map.of`, `tuple`, `assertThat`, `isEqualTo` and the like), which
   states a level outcome and is left for judgement. An argument that is a variable, or `Optional.empty()`, goes only
   from a call to a method of these sources whose declaration had a `PackLevel` parameter at that position, with that
   arity, when the variable (its `orElse(...)`, or an accessor of that name) is declared with a level type in the same
   file; `Optional.empty()` goes only when that method is declared in the same file.
5. **A descriptor built from a level carries no label**: `Optional.of(level.token())`, where `level` is declared with a
   level type, becomes `Optional.empty()`: `pack_level` is optional, and a label has no meaning to compose by.
6. **An overload that only supplied a level goes**: once its level parameter is gone it has the signature of the
   method it called. When one of two methods of a class with the same signature only calls itself with its own
   parameters, or has the same body as the earlier one, it goes, with its Javadoc.
7. **A pack-doctor value loses its level suffix**: in a source that passes `"--pack"` or `"remediate"`, the
   concatenated suffix `x + ":built-in"` (or `:org`, `:project`) becomes `x.toString()`, a literal `":org=` becomes
   `"=`, and `x + ":" + ExamplePacks.level(name).token()` becomes `x.toString()`: pack-doctor takes `<dir>[=<id>]`.
8. **A fixture's expectation names no level**: in the `expected.json` of a planted pack
   (`service/packs/src/testFixtures/resources/planted/`) or a load fixture (`service/packs/src/test/resources/
   load-fixtures/`), the `"configuredLevel"` member and the `"level"` of its `"load"` or `"pack"` object go, since
   nothing configures, stores or loads a pack at a level. The file is rewritten as it was laid out (two-space JSON).

What it leaves, for judgement: a test that asserts a level outcome, reads a level (`level()`, `fromToken`, `token()`),
iterates over the levels, or names a retired code. Those fail to compile after the run, so none is missed.
"""

from __future__ import annotations

import argparse
import json
import re
import subprocess
import sys
from pathlib import Path

SCOPES = (re.compile(r"^service/[^/]+/src/(test|testFixtures)/.*\.java$"), re.compile(r"^client-java/src/test/.*\.java$"))
PLANT_EXPECTATION = re.compile(
    r"^service/packs/src/(?:testFixtures/resources/planted|test/resources/load-fixtures)/[^/]+/expected\.json$"
)
KEEP = "s2-migration: keep"
CLI = re.compile(r'"--pack"|"remediate"')
OPERAND = r"([\w.]+(?:\([^()]*\))?)"
CLI_SUFFIX = re.compile(OPERAND + r'\s*\+\s*":(?:built-in|org|project)"(?=[\s,);}])')
CLI_SUFFIX_BEFORE_ID = re.compile(r'"(?::(?:built-in|org|project))=')
CLI_LEVEL_OF = re.compile(OPERAND + r'\s*\+\s*":"\s*\+\s*(?:ExamplePacks\.)?level\([^()]*\)(?:\.token\(\))?')

IMPORT = re.compile(r"^import ai\.speckitty\.charter\.kernel\.domain\.PackLevel;\n", re.M)
LEVEL_TYPE = r"(?:PackLevel|Optional<PackLevel>)"
DECLARATION = re.compile(
    r"^[ \t]*(?:(?:private|protected|public|static|final)\s+)*" + LEVEL_TYPE + r"\s+\w+\s*=[^;]*;[ \t]*\n", re.M
)
PARAMETER = re.compile(r"^(?:@\w+\s+)*(?:final\s+)?" + LEVEL_TYPE + r"\s+(\w+)$")
PARAMETER_NAMES = re.compile(LEVEL_TYPE + r"\s+(\w+)\s*[,)]")
CONSTANT = r"(?:[a-z][\w]*\.)*PackLevel\.[A-Z_]+"
EXAMPLE_LEVEL = r"ExamplePacks\.level\([^()]*\)"
CERTAIN = re.compile(
    rf"^(?:{CONSTANT}|Optional\.of\(\s*(?:{CONSTANT}|{EXAMPLE_LEVEL})\s*\)|Optional\.<PackLevel>empty\(\)|{EXAMPLE_LEVEL})$"
)
LABEL = re.compile(r"^Optional\.of\((\w+)\.token\(\)\)$")
NOT_A_LEVEL_SLOT = {
    "of", "ofEntries", "entry", "put", "asList", "copyOf", "assertThat", "isEqualTo", "isNotEqualTo", "contains",
    "containsExactly", "containsExactlyInAnyOrder", "containsOnly", "hasValue", "isIn", "isSameAs", "add", "equals",
    "orElse", "orElseGet", "or", "tuple",
}

# callee pattern -> (arity before, indices to drop)
ARITY = (
    (re.compile(r"new\s+(?:[\w.]+\.)?ConfiguredPack$"), 2, (1,), None),
    (re.compile(r"new\s+(?:[\w.]+\.)?PackLocation$"), 3, (1,), None),
    (re.compile(r"new\s+(?:[\w.]+\.)?PackRoot$"), 3, (1,), None),
    (re.compile(r"new\s+(?:MergedClosure\.)?Winner$"), 5, (3,), "MergedClosure"),
    (re.compile(r"new\s+EffectivePrompt$"), 4, (3,), None),
    (re.compile(r"new\s+(?:PromptFacts\.)?DeclaredSlot$"), 2, (1,), None),
    (re.compile(r"new\s+(?:WholePackStore\.)?LoadedPack$"), 7, (6,), None),
    (re.compile(r"new\s+(?:PackSetVerdict\.)?PackResult$"), 6, (2, 5), None),
    (re.compile(r"PromptSlotRules\.faults$"), 2, (1,), None),
    (re.compile(r"StoreRead\.assembly$"), 5, (4,), None),
)


def tracked(top: Path, scopes) -> list[Path]:
    out = subprocess.run(["git", "ls-files"], cwd=top, check=True, capture_output=True, text=True).stdout
    return [top / line for line in out.splitlines() if any(scope.match(line) for scope in scopes)]


def code_mask(text: str) -> list[bool]:
    """True for each character that is code: not in a comment, a string, a text block or a character literal."""
    mask = [True] * len(text)
    i, n = 0, len(text)
    while i < n:
        if text.startswith("//", i):
            j = text.find("\n", i)
            j = n if j < 0 else j
        elif text.startswith("/*", i):
            j = text.find("*/", i + 2)
            j = n if j < 0 else j + 2
        elif text.startswith('"""', i):
            j = i + 3
            while j < n and not (text.startswith('"""', j) and text[j - 1] != "\\"):
                j += 1
            j = min(n, j + 3)
        elif text[i] in "\"'":
            quote, j = text[i], i + 1
            while j < n and text[j] != quote:
                j += 2 if text[j] == "\\" else 1
            j = min(n, j + 1)
        else:
            i += 1
            continue
        for k in range(i, j):
            mask[k] = False
        i = j
    return mask


def arguments(text: str, mask: list[bool], open_at: int) -> tuple[list[tuple[int, int]], int] | None:
    """The top-level argument spans of the parenthesised list opening at open_at, and the index of its ')'."""
    depth, angle, start, spans = 0, 0, open_at + 1, []
    i = open_at
    while i < len(text):
        if not mask[i]:
            i += 1
            continue
        c = text[i]
        if c in "([{":
            depth += 1
        elif c in ")]}":
            depth -= 1
            if depth == 0:
                if text[start:i].strip():
                    spans.append((start, i))
                return spans, i
        elif c == "<" and depth == 1 and re.match(r"[\w.]", text[i - 1]) and re.match(r"[\sA-Z?>]", text[i + 1]):
            angle += 1
        elif c == ">" and depth == 1 and angle > 0:
            angle -= 1
        elif c == "," and depth == 1 and angle == 0:
            spans.append((start, i))
            start = i + 1
        i += 1
    return None


def callee(text: str, open_at: int) -> str:
    match = re.search(r"((?:new\s+)?[\w.]+(?:<[^<>()]*>)?)\s*$", text[max(0, open_at - 200) : open_at])
    return re.sub(r"<[^<>()]*>$", "", match.group(1)) if match else ""


def without(text: str, spans: list[tuple[int, int]], drop: set[int]) -> tuple[int, int, str]:
    """The span from the first argument's start to the last one's end, and its text without the dropped arguments."""
    kept = [text[a:b].strip() for k, (a, b) in enumerate(spans) if k not in drop]
    return spans[0][0], spans[-1][1], ", ".join(kept)


def level_methods(files: dict[Path, str]) -> dict[tuple[str, int], set[int]]:
    """Each method of the sources with a PackLevel parameter: (name, arity) -> the parameter positions."""
    found: dict[tuple[str, int], set[int]] = {}
    for text in files.values():
        mask = code_mask(text)
        for match in re.finditer(r"\b(\w+)\s*\(", text):
            open_at = match.end() - 1
            if not mask[open_at] or match.group(1) in ("if", "for", "while", "switch", "catch", "return"):
                continue
            parsed = arguments(text, mask, open_at)
            if parsed is None:
                continue
            spans, _ = parsed
            positions = {k for k, (a, b) in enumerate(spans) if PARAMETER.match(text[a:b].strip())}
            if positions:
                found.setdefault((match.group(1), len(spans)), set()).update(positions)
    return found


def edit_at(text: str, mask: list[bool], open_at: int, methods: dict, own: dict, names: set[str]) -> str | None:
    """The text after the edit the rules make to the list opening at open_at, or None when no rule applies."""
    parsed = arguments(text, mask, open_at)
    if parsed is None or not parsed[0]:
        return None
    spans, _ = parsed
    args = [re.sub(r"\s+", " ", text[a:b].strip()) for a, b in spans]
    name = callee(text, open_at)
    simple = name.split(".")[-1].split()[-1] if name else ""
    drop: set[int] = set()
    for pattern, arity, positions, needs in ARITY:
        if pattern.search(name) and len(args) == arity and (needs is None or needs in text):
            drop |= set(positions)
    if not drop:
        drop |= {k for k, arg in enumerate(args) if PARAMETER.match(arg)}
    if not drop and (simple not in NOT_A_LEVEL_SLOT or (simple == "add" and len(args) > 2)):
        drop |= {k for k, arg in enumerate(args) if CERTAIN.match(arg)}
    if not drop:
        here = own.get((simple, len(args)), set())
        for k in methods.get((simple, len(args)), set()):
            bare = re.sub(
                r"^Optional\.of\((\w+)\)$|^(\w+)\.orElse(?:Throw)?\([^()]*\)$|^\w+(?:\.\w+\(\))*\.(\w+)\(\)$",
                r"\1\2\3",
                args[k])
            if bare in names or (args[k] == "Optional.empty()" and k in here):
                drop.add(k)
    if not drop:
        labels = [k for k, arg in enumerate(args) if (m := LABEL.match(arg)) and m.group(1) in names]
        if labels:
            a, b = spans[labels[0]]
            return text[:a] + re.match(r"\s*", text[a:b]).group(0) + "Optional.empty()" + text[b:]
        return None
    first, last, body = without(text, spans, drop)
    return text[:first] + body + text[last:]


HEADER = re.compile(
    r"^[ \t]*(?:@\w+[ \t]+)*(?:(?:private|protected|public|static|final|synchronized)\s+)*"
    r"(?:<[^>]*>\s+)?[\w.<>\[\]?, ]+?\s+(\w+)\s*\(",
    re.M,
)


def methods_of(text: str, mask: list[bool]) -> list[dict]:
    """Each method declaration: name, parameter types, the enclosing brace, the body and the span to delete."""
    opener: dict[int, int] = {}
    stack: list[int] = []
    for i, c in enumerate(text):
        if not mask[i]:
            continue
        if c == "{":
            opener[i] = stack[-1] if stack else -1
            stack.append(i)
        elif c == "}" and stack:
            stack.pop()
    found = []
    for match in HEADER.finditer(text):
        open_at = match.end() - 1
        if not mask[open_at] or match.group(1) in ("if", "for", "while", "switch", "catch", "return", "new"):
            continue
        parsed = arguments(text, mask, open_at)
        if parsed is None:
            continue
        spans, close = parsed
        brace = re.match(r"\s*(?:throws\s+[\w.,\s]+)?\{", text[close + 1 :])
        if brace is None:
            continue
        body_open = close + brace.end()
        parsed_body = arguments(text, mask, body_open)
        if parsed_body is None:
            continue
        end = parsed_body[1]
        params = [text[a:b].strip() for a, b in spans]
        start = text.rfind("\n", 0, match.start()) + 1
        doc = re.search(r"(?:^[ \t]*/\*\*(?:(?!\*/).)*\*/[ \t]*\n)$", text[:start], re.M | re.S)
        if doc:
            start = doc.start()
        stop = text.find("\n", end) + 1
        if text[stop : stop + 1] == "\n":
            stop += 1
        found.append({
            "name": match.group(1),
            "types": tuple(re.sub(r"\s+", " ", p.rsplit(None, 1)[0]) for p in params),
            "names": [p.rsplit(None, 1)[-1] for p in params],
            "parent": opener.get(body_open, -1),
            "body": re.sub(r"\s+", " ", text[body_open + 1 : end]).strip(),
            "span": (start, stop),
        })
    return found


def without_twins(text: str) -> str:
    """The text without an overload that only supplied a level: it now has the signature of the one it called."""
    mask = code_mask(text)
    found = methods_of(text, mask)
    doomed = []
    for k, method in enumerate(found):
        for other in found[:k] + found[k + 1 :]:
            if (other["name"], other["types"], other["parent"]) != (method["name"], method["types"], method["parent"]):
                continue
            calls_itself = method["body"] == f"return {method['name']}({', '.join(method['names'])});"
            identical_later = method["body"] == other["body"] and found.index(other) < k
            if calls_itself or identical_later:
                doomed.append(method["span"])
                break
    for start, stop in sorted(set(doomed), reverse=True):
        text = text[:start] + text[stop:]
    return text


def kept(pattern: re.Pattern, replacement, text: str) -> str:
    """The text with each match replaced, except on a line marked to keep, or after a line so marked."""

    def replace(match: re.Match) -> str:
        start = text.rfind("\n", 0, match.start()) + 1
        before = text.rfind("\n", 0, max(0, start - 1)) + 1
        end = text.find("\n", match.start())
        if KEEP in text[before : len(text) if end < 0 else end]:
            return match.group(0)
        return replacement(match)

    return pattern.sub(replace, text)


def as_string(match: re.Match) -> str:
    """The operand a level suffix was appended to, as the string the suffix made of it."""
    operand = match.group(1)
    return operand if operand.endswith("toString()") else operand + ".toString()"


def migrate(text: str, methods: dict[tuple[str, int], set[int]]) -> str:
    """The file's text without the level shape. Lists are edited last first, so an edit moves no list still to visit."""
    names = set(PARAMETER_NAMES.findall(text)) | set(re.findall(LEVEL_TYPE + r"\s+(\w+)\s*=", text))
    own = level_methods({Path(): text})
    text = IMPORT.sub("", text)
    mask = code_mask(text)
    for open_at in [i for i, c in enumerate(text) if c == "(" and mask[i]][::-1]:
        edited = edit_at(text, mask, open_at, methods, own, names)
        if edited is not None:
            text = edited
            mask = code_mask(text)
    text = without_twins(DECLARATION.sub("", text))
    if CLI.search(text):
        text = kept(CLI_SUFFIX_BEFORE_ID, lambda match: '"=', text)
        for pattern in (CLI_SUFFIX, CLI_LEVEL_OF):
            text = kept(pattern, as_string, text)
    return text


def unconfigured(text: str) -> str:
    """A fixture's expectation without a level: its configured level, and the level of its load or of its pack."""
    document = json.loads(text)
    document.pop("configuredLevel", None)
    for member in ("load", "pack"):
        if isinstance(document.get(member), dict):
            document[member].pop("level", None)
    return json.dumps(document, indent=2, ensure_ascii=False) + "\n"


def run(top: Path, check: bool) -> int:
    files = {path: path.read_text(encoding="utf-8") for path in tracked(top, SCOPES)}
    methods = level_methods(files)
    plants = {path: path.read_text(encoding="utf-8") for path in tracked(top, (PLANT_EXPECTATION,))}
    changed = []
    for path, text in sorted(files.items()) + sorted(plants.items()):
        result = migrate(text, methods) if path.suffix == ".java" else unconfigured(text)
        if result != text:
            changed.append(path.relative_to(top))
            if not check:
                path.write_text(result, encoding="utf-8")
    for path in changed:
        print(path)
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
