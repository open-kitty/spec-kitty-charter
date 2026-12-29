### Breaking

- **An activation names the adopted artifacts that hold for all its work** (issue #783, ADR-0098, proposed). A generated
  client must regenerate. An activation without the member keeps its stored form, revision and answers.
  - `ActivationConfig` gains the optional `projectWide` (new schema `ProjectWideArtifacts`): ids of the kinds `directive`,
    `tactic`, `styleguide`, `paradigm` and `procedure`. It lists and does not adopt. Each named artifact in force is a root
    of the project-wide part of `getEffectiveActionContext` and `getEffectiveConsultationContext`, whatever its authored
    scope. Absent, `[]` and an empty object give one document.
  - `createActivation` and `replaceActivation` refuse an entry they add that would not be in force: `422
    activation_invalid`, violation `not_in_force`. An entry already stored is not judged again.
  - `SkippedReport` gains the optional `projectWideNotInForce`: the entries whose artifact left force after they were
    stored, an artifact another one now overrides included; the overriding one does not take over the entry. Such an entry
    has no effect and stays in the document. An entry the closure no longer holds is in
    `staleIds`, and the next write drops it and names it in `ActivationChange.dropped`.
  - A select, unselect, deactivate, re-activate or preset keeps the member.
  - A service without this change answers `500` to every read of an activation whose stored document has the member, and to
    the removal of any pack. Remove the member before going back; ADR-0098 gives the recovery.
  - `activation-project-wide.feature` pins them.
