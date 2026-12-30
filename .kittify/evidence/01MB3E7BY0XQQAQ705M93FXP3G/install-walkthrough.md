# Walk-through of the run-the-service guide, 2026-12-30

- **Host:** linux-x64, Eclipse Temurin 25.0.5+8.
- **Releases:** Charter service `0.2.0` (the latest release, downloaded), Open Packs `0.7.0` (the latest release).
- **How:** the guide's `bash` blocks, in order, pasted into two interactive terminals in a private tmux server, once
  with `zsh -f -i` and once with `bash --norc -i`, with port 18093 in place of 18080. "Place them instead" was checked
  on its own: its loop unpacked the eight packs. An earlier scripted run of the same day missed two faults that only a
  two-terminal, interactive run shows (a variable lost between terminals, and `#` comments in interactive `zsh`); both
  are fixed.
- **Left out:** the `gh attestation verify` check and the filesystem registration under "Other sources".

## Results

- The jar's checksum and the eight foundation archives' checksums read `OK`.
- The registration index gave eight packs: foundation, writing, testing, refactoring, architecture, analysis-research,
  planning-analysis and general-purpose. All registered with outcome `created`.
- The `minimal` preset put DIRECTIVE_001, 010, 024, 028, 030, `acceptance-test-first` and `software-dev` in force.
- Selecting `implementer-ivan` made it the `primary` candidate.
- `python` registered and read back at version 3.2.1; adding it to the activation answered `200`.
- The example pack `my-project` registered. It was not added to the activation or consulted.
