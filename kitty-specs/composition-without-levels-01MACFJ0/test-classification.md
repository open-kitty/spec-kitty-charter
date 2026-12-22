# WP08 test classification: the level retired from the tests and the assurance machinery

Every test, fixture and assurance file the pack level's removal touched (WP07, ADR-0095, design §14.7), classified by
the guarantee it protects, as the Operator's guidance of 22 December asks:

- **RETIRED**: it enforced level semantics and protected nothing else; the reason says why the guarantee no longer
  applies.
- **ADAPTED**: an obsolete shape only (a constructor, a record component, a fixture, a name); the same guarantee is kept
  in the new shape.
- **PRESERVED**: a surviving guarantee whose behavioural evidence is kept or rewritten as a behavioural test.
- **REGRESSION FIXED**: a failure that exposed a defect of WP01 to WP07's main code; the main code is fixed, the test is
  unchanged.

One row per class, or per method where a class splits. Paths are below `service/` unless they start otherwise.

## The mechanical part (ADAPTED, by the committed script)

`scripts/migrate/s2_retire_pack_level.py` (re-run: `python3 -I scripts/migrate/s2_retire_pack_level.py --check`, then
`./gradlew spotlessApply`) changed 193 Java test sources and 104 `expected.json` files of the planted packs and load
fixtures, with no change of meaning: the `PackLevel` import, level-typed declarations and parameters, the level argument
of `ConfiguredPack`, `PackLocation` and `PackRoot`, the components WP07 removed from five records, the overloads that
only supplied a level, a label made from a level, pack-doctor's `:<level>` suffix, and the fixtures' `configuredLevel`
and `level` members. It never touches a level inside a collection factory, `tuple(...)` or an assertion: those failed to
compile and are judged below.

Audit of the script's one blind spot, a level dropped by arity from a constructor inside an assertion: three tests
asserted a configured level that way (`DomainRepositoryServiceTest.theCatalogListsEachConfiguredPackAtItsConfiguredLevel`,
`CharterWiringTest.eachPackOfThePackDomainIsALocationAtItsDeclaredLevel`,
`ConfigRootWiringTest.thePacksOfTheTestRootAreServedAtTheirDeclaredLevels`). Each is listed below with the listing
guarantee it keeps, and renamed.

## Counts

| Class of action | Rows |
|---|---|
| REGRESSION FIXED | 3 |
| PRESERVED | 10 |
| RETIRED | 29 |
| ADAPTED | 65 |

A row may name several methods; the retired methods are each named.

## The rows

| File | Method or class | Action | Reason |
|---|---|---|---|
| deployable/HexagonalArchitectureTest | SLICE_RINGS, PORTS_LIVE_IN_DOMAIN | REGRESSION FIXED | WP07's ClosureImpactCheck.PreSchemaTwo implemented PackDescriptorRepository in the application layer; the overlay is now laid by the persistence edge (StagedPackViews.Session.overlaid, infra.storage.OverlaidPacks). The tests are unchanged. |
| packs/PackGraphWalkBoundaryTest | noApplicationClassWalksThePackGraph | REGRESSION FIXED | WP07's ClosureImpactCheck.PreSchemaTwo read descriptor edges in the application layer (ADR-0082); the filtering moved to PackGraph.withoutEdgesInto. The test is unchanged. |
| packs/application/ClosureImpactCheckTest | theDescriptorsAreAskedForOncePerViewHoweverManyClosuresHoldThePack | REGRESSION FIXED | WP07's pre-2.0 probe read every descriptor once more per view (254 asks > 204); the view now reuses the probe's reads. The test is unchanged. |
| fixtures: planted/control-no-generated-by-and-no-pack-level | plant | PRESERVED (restated) | Kept, against T031's list: it also proves C8 (no generated_by is accepted), and with pack_level optional it is the plant of "no label is clean" and the evidence of Core's PACK_LEVEL_MISSING advisory (DIV-024; core_verdicts.py now names it). Its expectation loses the pack_level_missing finding and load diagnostic. |
| pack-doctor/parity/PlantedParityTest | theReportsCodesAreTheRegistrations | PRESERVED | Parity of pack-doctor with the registration is kept and strengthened: the placement codes, the one set the comparison used to set aside, are retired, so every code is compared and none excluded. |
| pack-validation/PackCheckTest | placementIsAppendedToTheReadoutsFindingsAndTheWholeIsInPrecedenceOrder -> theReadoutsFindingsAreAnsweredInPrecedenceOrderAndNothingIsAdded | PRESERVED | The precedence order of validate mode's findings is kept; it now also shows a pack with no fragment gains no finding (org_fragment_missing is gone). |
| pack-validation/set/PackSetCheckTest | twoOrgPacksHoldingOnePresetConflict -> twoUnrelatedPacksHoldingOnePresetConflict | PRESERVED | Conflict settlement: two packs neither building on the other, holding one preset id, are refused pack_sibling_conflict; only the level wording goes. |
| packs/application/ClosureViewHeldWinnersTest | theAssetWinnersAreTheProjectCopyOverTheBuiltInOneInIdOrderAndNoOtherKind -> theAssetWinnersAreTheDependentsCopyOverTheOneItBuildsOnInIdOrderAndNoOtherKind | PRESERVED | The dependency winner (proj builds on core, its copy wins) and the id order are kept; the level leaves the described winner (Winner has no level). |
| packs/application/OfferingReadServiceTest | theOrderIsByConfiguredIdInCodePointOrderWhateverTheLevel -> ...WhateverTheLabel | PRESERVED | The order by configured id is kept; tier-like labels are now authored on the descriptors and answered as written, so the test shows they order nothing. |
| packs/domain/rules/PackCompositionTest | theTwoPromptSlotNotEmptyCodes -> aSlotThatHoldsTextIsAViolation | PRESERVED | The content ruleset's violation for a slot with text is kept, now for a read and a refused descriptor alike; the warning arm went with the version gate (WP07). |
| packs/domain/rules/PromptSlotRulesTest | aSlotWithTextFollowsTheVersionGate -> aSlotWithTextIsAViolationWhateverTheDescriptor | PRESERVED | The violation for a slot with text is kept and now asserted for a read and a refused descriptor alike; the warning half goes with the version gate (WP07). |
| packs/infra/storage/DomainRepositoryServiceTest | aDescriptorMutationWrittenThroughThePortIsVisibleOnReload | PRESERVED | The descriptor write-and-reload guarantee is kept; it now writes a free-text label ("Team handbook") and reads it back as authored (DC-3), not a level. |
| packs/infra/storage/PromptSlotSurfacesTest | aSlotWithTextFollowsTheVersionGate -> aSlotWithTextIsBlocking | PRESERVED | The blocking fault for text in a slot is kept; the warning arm went with the version gate. |
| activations/domain/EffectivePromptTest | theDiagnosticCodeIsTheContractToken | RETIRED | EffectivePrompt.Diagnostic is gone with the prompt_slot_not_empty read diagnostic (WP07): a 2.0 pack holding slot text is refused, so the read never meets one. |
| activations/infra/packs/ClosureViewSessionArtifactTest | aDiagnosticThePromptQueryNeverListsIsAFault | RETIRED | The prompt query lists no diagnostic at all now, so there is no unexpected one to refuse. |
| deployable/HexagonalArchitectureTest | onlyThePlacementCodesNameTheMissingDiagnostic, onlyThePlacementCodesNameTheMismatchRefusal, onlyTheLevelRulesNameThePackLevelFindings, theMissingDiagnosticRuleFailsOnAClassOutsideThePlacementCodes, theMismatchRefusalRuleFailsOnAClassOutsideThePlacementCodes, thePackLevelFindingRuleFailsOnAClassOutsideTheLevelRules | RETIRED | The three rules fixed where PACK_LEVEL_MISSING, PACK_LEVEL_MISMATCH and the placement findings may be named; the constants and their owners are deleted (WP07), and javac now refuses any name of them (design §14.7). |
| deployable/ReservedRefusalCodesTest | theOffWireRefusalsStayOffTheWire, theOffWireRuleBitesOnAClassThatReachesAnOffWireClass, theOffWireClassTheRulesNameExists (and the OFF_WIRE allowance) | RETIRED | The only off-wire class, PlacementCodes, built pack_level_mismatch; both are gone (WP07), so no class may name an unraised code but the enum and the handler's mappings: the rule is now stricter, with no exception. |
| deployable/packlevelfixture -> packrulefixture | BuildsFindingDirectly, BuildsTwinDirectly, BuildsMissingDiagnostic, RefusesWithMismatch | RETIRED | The known-bad controls of the three retired rules. |
| fixtures: load-fixtures/descriptor-pack-level-null, descriptor-unknown-level, scenario-level-mismatch | fixtures | RETIRED | A free label has no null, unknown or mismatch case (design §14.7). |
| fixtures: load-fixtures/level-mismatch-before-missing-fragment, scenario-descriptor-without-level | fixtures | RETIRED | Same class as the three above (a mismatch, a missing-level diagnostic), not named in the design list. |
| fixtures: planted/control-no-pack-level-on-a-bare-path | plant | RETIRED | "No level on a bare path" has no meaning when no path carries a configured level; a pack with no pack_level is covered by the kept control-no-generated-by-and-no-pack-level. Its core-verdicts.json record goes with it. |
| fixtures: planted/org-fragment-missing | plant | RETIRED | org_fragment_missing is gone: there is no org pack to require a fragment of. Its core-verdicts.json record goes with the directory (core said ok; the service now agrees, so DIV-022 has nothing left to record: WP06). |
| pack-doctor/ArgumentsTest | everyLevelTokenIsALevel, theLevelIsTheTextAfterTheLastColonSoAPathWithAColonParses, aWholePathDirectoryTakesALevelOfItsOwn, aLevelThenAnId, aDirectoryWhoseNameHoldsAnEqualsSignTakesALevel, anUnknownLevel, aMissingPackDirectoryWithALevelIsNamedAsGiven, aLevelOnAFileIsNamedAsGiven, anIdBeforeTheLevelIsNoPackId, aValueWhoseIdReadingIsItselfAmbiguousIsAUsageFault, anAmbiguousIdReadingWithALevelKeepsTheLevelInItsSpelling, anEmptyDirectoryBeforeTheLevelIsRefused, anEmptyDirectoryBeforeALevelAndAnIdIsRefused, anIdReadingThatIsItselfAmbiguousIsThatFault, aWholeReadingThatIsAmbiguousIsThatFault | RETIRED | Each parsed or refused the :<level> suffix of --pack, or an ambiguity it created; pack-doctor --pack takes <dir>[=<id>] (WP07), so the suffix and its faults are gone. The replacement guarantee is pinned by aSuffixAfterAColonIsPartOfThePathNotALevel. |
| pack-doctor/ProblemsTest | theSetChecksLevelFindingJoinsThePacksProblem | RETIRED | The set check's own reasons (its pack_level_missing) are gone with PackResult.setCheck (WP07); the pack's other problems are asserted by the remaining tests. |
| pack-validation/PackCheckTest | theLevelRulesRunBeforeTheOrgFragmentsWithinThePlacementGroup | RETIRED | The order of two retired placement rules inside a retired group. |
| pack-validation/PackCheckTest | aBarePathIsJudgedWithoutAConfiguredLevel | RETIRED | Every path is "bare" now: there is no configured level to judge with; the test above shows validate adds nothing to the readout. |
| pack-validation/PackCheckTest | thePlacementCompositionIsTheLevelRulesThenTheOrgFragments | RETIRED | PackCheck.placement() is deleted with the placement rules (WP07). |
| pack-validation/placement/LevelRulesTest | whole class (5 methods: configured-level warning, no declared level, mismatch, no-finding cases, placement needs a level) | RETIRED | It tested LevelRules, deleted in WP07: a free label can be neither missing nor mismatched (DC-20), so the rules protect nothing. |
| pack-validation/placement/OrgFragmentRulesTest | whole class (3 methods) | RETIRED | org_fragment_missing required a fragment of an org-level pack; with no level there is no org pack (design §14.3), and OrgFragmentRules is deleted. |
| pack-validation/placement/PlacementCodesCoverageTest | whole class (3 methods) | RETIRED | The coverage table of PlacementCodes; the codes and their package are deleted (WP07). PackCodesCoverageTest keeps every remaining code covered. |
| pack-validation/placement/PlacementCodesTest | whole class (2 methods) | RETIRED | The tokens and severities of the deleted placement codes. |
| pack-validation/placement/Placements | fixture | RETIRED | The placement fixtures of the retired rules. |
| pack-validation/set/PackSetCheckTest | anUnconfiguredLevelIsTheDeclaredOne | RETIRED | The set no longer places a pack at a level; PackResult has no level. CLOSURE over built-in and org-base stays covered by theExamplePacksAreValid. |
| pack-validation/set/PackSetCheckTest | theConfiguredLevelWins | RETIRED | There is no configured level to win. |
| pack-validation/set/PackSetCheckTest | anUnreadablePackKeepsItsDeclaredLevel | RETIRED | PackResult carries no level, read or not. |
| packs/application/EffectivePromptQueryTest | aSlotHoldingLegacyTextIsListedWithItsFragmentsAndADiagnostic | RETIRED | A slot holding legacy text was a pre-2.0 shape; under 2.0 such a pack is refused prompt_slot_not_empty (PromptSlotSurfacesTest), and the read's diagnostic is gone (WP07). |
| packs/application/PackRegistrationServiceTest | aReplaceMustKeepTheStoredPacksLevel -> aReplaceMayChangeTheLabel | RETIRED | S1 DC4's level clause of the identity check is retired (design §14.3); the identity guarantee stays in aReplaceMustKeepTheStoredPacksPackId, and the rewritten test shows a relabelled replace is accepted and stored as authored. |
| packs/domain/PackCodesTest | theSlotThatHoldsTextIsOneTokenAtTwoSeverities | RETIRED | PROMPT_SLOT_NOT_EMPTY_WARNING is gone (WP07): one token, one severity, nothing left to pin. |
| packs/domain/PackCodesTest | noTableBuildsAPlacementToken | RETIRED | It kept the placement tokens in PlacementCodes; the tokens, the class and Diagnostic.Code.PACK_LEVEL_MISSING are gone (WP07). |
| packs/domain/rules/PrecedenceTest | aShardsFindingComesBeforeThePackWideOne | RETIRED | It pinned the placement codes' first group after the graph documents; the group is gone with the codes, and pack.yaml first is covered by anUnreadablePackYamlComesBeforeEverything and the test above. |
| packs/domain/rules/PromptSlotRulesTest | onlyVersionTwoZeroIsVersioned | RETIRED | PromptSlotRules.versioned and the warning are gone: every readable descriptor is 2.0, so the gate has one side (WP07, ADR-0095). |
| packs/infra/storage/PromptSlotSurfacesTest | onlyVersionTwoZeroIsVersioned | RETIRED | PromptSlotRules.versioned is gone: every readable descriptor is 2.0 (WP07). |
| (name-only) | PackLevelSchemasTest -> PackWideSchemasTest; RetiredFilesTest, DomainRoundTripTest, PackRegistrationServiceTest, PackUninstallServiceTest method names; Pack.java Javadoc | ADAPTED | "Pack-level" meant pack-wide files or a pack_level label, not the enum; renamed so that PackLevel is named nowhere in the Java sources (the WP's DoD grep). Pack.java is main code, a Javadoc word only. |
| (wording, 12 tests in packs, activations, deployable) | EdgeIndexTest x2, ClosureQueriesTest, ClosureViewGovernanceTest, ClosureViewMergedTest helper, ClosureImpactCheckTest, GovernanceWalkTest Javadoc, ActivationImpactAffectedTest, ClosureViewSessionArtifactTest, CharterWiringTest, ConfigRootWiringTest, EffectiveReadServiceArtifactTest | ADAPTED | Names and messages that still said "level" for a dependency, a replacement or a configured location are restated; each test already asserted the dependency or listing guarantee (WP02 to WP07), and the assertions are unchanged. |
| activations/domain/EffectivePromptTest | theAnswerForAStepWithNoPromptHasNoTextNoPackAndNoSlot | ADAPTED | No diagnostics component to assert empty. |
| activations/infra/api/ActivationControllerTest | thePromptAnswersItsBodyWithItsTagAndTheFingerprintItVerified | ADAPTED | The prompt body has no diagnostics member (WP07 contract change); it now asserts the member is absent, beside the unchanged body, tag and fingerprint assertions. |
| activations/infra/api/ActivationJsonTest | anEffectivePromptWithoutAPromptPackWritesNoMemberForItAndOneWithAPackWritesIt | ADAPTED | The generated EffectiveStepPrompt lost its diagnostics argument. |
| activations/infra/api/EffectiveReadMapperTest | thePromptIsMappedWithItsSlotsInOrderItsDiagnosticsAndItsThreeLinks -> thePromptIsMappedWithItsSlotsInOrderAndItsThreeLinks; aStepWithNoPrompt... | ADAPTED | EffectiveStepPrompt has no diagnostics member (WP07 contract change); slots, fragments and links asserted as before. |
| activations/infra/packs/ClosureViewSessionArtifactTest | theEffectivePromptIsMappedAsTextWithItsPacksSlotsFragmentsAndDiagnostic -> ...SlotsAndFragments | ADAPTED | The diagnostic leaves the mapped prompt; text, pack, slots and fragments are mapped as before. |
| activations/infra/packs/PacksAvailabilityTest | (OfferingEntry fixture) | ADAPTED | OfferingEntry carries no configured level; the label is passed as authored. |
| contracts/charter/scenarios: directives, paradigms, styleguides, toolguides, relationships (.feature) | A duplicate id is a conflict on POST... (4), A relationship from a mission type of the pack is registered | ADAPTED | Not level reds and not WP05's 168: WP07 added the notices member packsAwaitingUpgrade, which the service writes as []; the exact expected bodies gain it. Out of this WP's map (WP05's files), with this reason. |
| deployable/HexagonalArchitectureTest | packCodesHaveOneOwner (PACK_CODE_OWNERS) | ADAPTED | Two owners build pack tokens now, PackCodes and StorageCodes; the one-owner rule and its known-bad control are kept. |
| deployable/ReservedRefusalCodesTest | noMainClassButTheEnumAndTheMappingsNamesAnUnraisedCode, theRuleBitesOnAClassThatNamesAnUnraisedCode, theProbeNamesEveryCode, theContractMarksTheCodesTheWritesAndTheLoadRaiseAsDecided | ADAPTED | The table's agreement with the contract is still guarded; the retired pack_level_mismatch leaves the probe and the comments. |
| deployable/bdd/PackDoctorReportContractTest | (composing and resolver refusals, remediate values) | ADAPTED | The packs of a set are listed with no level; the CLI's first problem is still the registration's refusal (parity kept). |
| deployable/bdd/ScenarioPacks, CharterSteps, AssetPayloadSteps, ProfileSteps | (Cucumber glue) | ADAPTED | A scenario's pack is configured by name in a flat directory (<root>/fixed/<pack>), at no level. The steps keep the {word} of the current feature text, which WP05 rewrites: it configures nothing, and ProfileSteps writes it as the pack_level label. |
| deployable/packlevelfixture -> packrulefixture | package | ADAPTED | Renamed: the remaining controls (token built twice, rule reads a file or stream, storage rule names Spring or another storage class) are not about levels. |
| fixtures: load-fixtures/descriptor-required-keys-before-level -> descriptor-required-key-missing | fixture | ADAPTED | Restated without level: pack.yaml lacks pack_version and is refused pack_unreadable naming it. |
| fixtures: load-fixtures/two-fault-level-mismatch-and-bad-shard -> bad-shard-under-any-label | fixture | ADAPTED | Only the shard fault is left: a built-in label is no fault. |
| fixtures: planted/c9-pack-version-missing-at-the-org-level -> c9-pack-version-missing | plant | ADAPTED | Kept for its pack_version subject, without the level framing (design §14.7); the core-verdicts.json record and core_verdicts.py's register id follow the rename. |
| golden/registration-before-wp12.json | frozen baseline | ADAPTED | A frozen baseline with no generator: the c9 key follows the plant's rename (content unchanged) and the two retired plants' rows leave. No answer is edited. |
| pack-doctor/ArgumentsTest | aSuffixAfterAColonIsPartOfThePathNotALevel | ADAPTED | New, in place of the level-parsing tests: a:org is the path a:org, never a level, so a missing a:org is "not a directory". |
| pack-doctor/ArgumentsTest | aPackValueThatNamesTwoDirectories -> aPackValueWithAColonNamesThatDirectoryEvenBesideItsPrefix | ADAPTED | x:org beside x was ambiguous only through the level suffix; it now names x:org alone. |
| pack-doctor/ArgumentsTest | aRepeatedPackWithAndWithoutALevel -> aRepeatedPackEachUnderItsDirectorysName, aConfigRootGivesItsPacksInNameOrderAtTheirDeclaredLevel -> aConfigRootGivesItsPacksInNameOrder, aValueWhose...AtNoLevel (2), aPathWithAColonAndNoLevelIsThePathWhole -> aPathWithAColonIsThePathWhole, everyArgumentAfterTheTerminatorIsAPack, aPackGivenAnIdIsConfiguredUnderIt..., aDirectoryWhoseNameHoldsAnEqualsSign... (2), twoPacksWithOneRealPath, aMissingDirectoryWithAnId, theSpellingsTheAmbiguityOffersAreUnambiguous | ADAPTED | The configured level and the :<level> suffix leave the values and the assertions; names, ids, locators, order and faults are asserted as before. |
| pack-doctor/ArgumentsTest | remediateWithNoPackIsAUsageFault, remediateFaultsNameRemediateNotThePackOption, theUsageNamesBothCommands, nothingAfterTheEqualsSign, anIdThatIsNoPackId, anEmptyDirectoryBeforeTheIdIsRefused, anEmptyPackValueIsRefused | ADAPTED | The usage and fault texts read <dir>[=<id>]; the :galaxy level fault is gone. |
| pack-doctor/ArgumentsTest | remediateTakesPackDirectoriesAndChecksThemWithTheRoundTrip | ADAPTED | b=org-b instead of b:org=org-b. |
| pack-doctor/ConfigRootTest | theExamplePacksAreOneRootEachInNameOrderWithNoConfiguredLevel -> theExamplePacksAreOneRootEachInNameOrder | ADAPTED | PackRoot has no configured level; name order and locators asserted as before. |
| pack-doctor/MalformedDescriptorTest | (--pack values) | ADAPTED | The level suffix leaves the values (script); the malformed-descriptor problems are asserted as before. |
| pack-doctor/PackDoctorMainTest | aPackWithNoKnownLevelHasNoLevelInTheReportAndFails -> aPackWithNoLabelIsCheckedWholeAndTheReportNamesNoLevel | ADAPTED | A pack with no pack_level used to fail pack_level_missing with CLOSURE skipped; the label is optional now, so the same kind of pack passes PACK and CLOSURE, and the report still carries no level (name and path only). It uses the kept control plant, the bare-path plant being retired. |
| pack-doctor/PackDoctorMainTest | anEmptyDirectoryPartExitsTwoWithNothingOnStandardOutput | ADAPTED | ":org" is a path now, not an empty directory before a level; the =<id> case is kept. |
| pack-doctor/PackDoctorMainTest, jar/PackDoctorJarTest | aPlantedDuplicateArtifactIdIsOneValidationFailedProblem, aPlantedPackFaultExitsOneWithItsCode | ADAPTED | The plant's descriptor-only twin no longer gains org_fragment_missing; the plant's own fault is the one violation, asserted with its pointer and detail as before. |
| pack-doctor/RemediateTest | anOldCopyLeftBehindIsAWarningNamingItAndTheExitStands (and the values helper) | ADAPTED | The --pack values carry no level suffix to strip. |
| pack-validation/PackCheckTest | theVerdictHoldsTheFailingReasonsWarningsIncludedAndNoPassingOne | ADAPTED | The retired slot warning is replaced by a file_not_held warning; warnings and notices are kept, passes dropped, as before. |
| pack-validation/PackCheckTest | aCheckUnderAnIdReadsThePackUnderThatIdWhateverTheDirectoryIsCalled | ADAPTED | validate(id, directory) takes no configured level. |
| pack-validation/PackVerdictsTest | eachPlacementCodeSortsInThePackWideGroup -> theFindingsAreInFileGroupOrderPackYamlTheRootShardsTheFragmentThenEveryOtherFile | ADAPTED | The pack-wide group of the placement codes is retired; the mapper's file-group precedence is asserted over the remaining groups. |
| pack-validation/roundtrip/WholePackDrift | (drift problems) | ADAPTED | The load has no warnings list (WP07 M2); violations, unmodelled files and the round trip's reds are still each a problem. |
| pack-validation/set/PackSetCheckTest | anUnknownLevelSkipsClosure -> aPackWithNoLabelIsJudgedByClosure | ADAPTED | A pack without pack_level used to skip CLOSURE and fail (pack_level_missing); the label is optional now, so the test shows such a pack is judged by CLOSURE and passes. It no longer uses the retired bare-path plant. |
| pack-validation/set/PackSetCheckTest | anUnreadablePackWithNoLevelGetsNoLevelReason -> aPackWithNoDescriptorFails | ADAPTED | The set-check reason list is gone; a pack with no pack.yaml is still unreadable and failing. |
| pack-validation/set/PackSetCheckTest | aPackWhoseDirectoryNameIsNoPackIdIsOneProblemAndSkipsClosure | ADAPTED | The setCheck list is gone; the one pack_id_invalid problem and the CLOSURE skip are asserted as before. |
| pack-validation/set/PackSetCheckTest | anUnreadableGraphSkipsClosure | ADAPTED | The skip's reason no longer names a level ("needs the composition facts of every pack"). |
| pack-validation/set/PackSetCheckTest | aSkippedClosureSkipsReferences | ADAPTED | It skipped CLOSURE through the retired bare-path plant; it now skips it with an unreadable graph, and REFERENCES and RELATIONS are still skipped with the same packs. |
| packs/application/ClosureViewGovernanceTest | theActivationScopedWalkResolvesAParentQualifiedWithAnotherPackAndNamesTheWinnerOfEachEntry, theWinnerReadAnswersTheWinningEntityItsHolderAndForAProfileTheGovernance | ADAPTED | The holder carries no level (DC-23); each entry's and the winner's holding pack is still asserted by id. |
| packs/application/ClosureViewHeldWinnersTest | theWinnerCarriesThePolicyItsClosureDeclares | ADAPTED | The described winner drops the level; the policy is asserted as before. |
| packs/application/ClosureViewTest | (effective prompt of the example packs) | ADAPTED | EffectivePrompt has no diagnostics component (WP07); bytes and slots are still asserted. |
| packs/application/EffectivePromptQueryTest | (4 tests asserting no diagnostic), win() | ADAPTED | EffectivePrompt has no diagnostics component (WP07); the Winner no longer carries a level. |
| packs/application/OfferingReadServiceTest | anEntryCarriesTheConfiguredLevelAndTheDescriptorsNameAndVersion -> anEntryCarriesTheDescriptorsLabelNameAndVersion | ADAPTED | There is no configured level; OfferingPack carries the authored label (DC-23): a free-text label passes through and an unlabelled pack answers none. |
| packs/application/PackRefusalsTest | aPassingVerdictsWarningsAreTheDiagnostics | ADAPTED | The retired slot warning is replaced by a second file_not_held warning, so "in order, by the token they spell" is still shown. |
| packs/domain/PackCodesTest | everyDiagnosticCodeHasAConstant | ADAPTED | No placement token is set aside any more: every diagnostic code but the read's finding must have a table constant (stricter). |
| packs/domain/PackRefusalMappingTest | aPassingVerdictsWarningsAreTheDiagnostics | ADAPTED | As PackRefusalsTest: the order of the diagnostics is shown with two file_not_held warnings. |
| packs/domain/rules/PackCodesCoverageTest | promptPacks (the warning fixture) | ADAPTED | The retired warning's fixture leaves the coverage table; the table still covers every declared code (theEnumerationIsEveryCode). |
| packs/domain/rules/PlantedFixtures | (fixture) | ADAPTED | A plant is read under no configured level; a plant without pack.yaml gets the clean control's descriptor, label "org" as written there. |
| packs/domain/rules/PrecedenceTest | groupsComeInTheOrderPackYamlShardsFragmentPackWideThenOtherFiles -> groupsComeInTheOrderPackYamlShardsFragmentThenOtherFiles | ADAPTED | The comparator has no caller-given first group (the placement codes' slot, WP07); a pack-wide finding now sorts with pack.yaml, and the file-group order is asserted as before. |
| packs/domain/rules/PrecedenceTest | theFirstGroupSortsAfterTheGraphDocumentsAndBeforeEveryOtherFile -> theGroupsArePackYamlTheRootShardsTheFragmentThenEveryOtherFile | ADAPTED | Precedence.group(file) takes no first group; the four groups and the nested-shard case are asserted directly. |
| packs/infra/storage/DomainRepositoryServiceTest | theCatalogListsEachConfiguredPackAtItsConfiguredLevel -> theCatalogListsEachConfiguredPackByItsConfiguredId | ADAPTED | The configured level is gone from ConfiguredPack; the catalog's listing by configured id, in configured order, with or without a readable pack.yaml, is the guarantee kept. |
| packs/infra/storage/ExamplePacksTest | everyPackLoadsWholeWithNoViolation | ADAPTED | The load's warnings list is gone (WP07 M2); no violation and no unmodelled file are still asserted. |
| packs/infra/storage/FileSystemPackInspectorTest | (sort by Precedence) | ADAPTED | Precedence.comparator() takes no first group. |
| packs/infra/storage/FileSystemPackInspectorTest | (the one read's descriptor) | ADAPTED | declaredLevel() is gone; the descriptor's label is asserted as authored ("org"). |
| packs/infra/storage/GlossaryPlantedRefusalsTest | (level helper) | ADAPTED | The configured level of a plant is gone with its expected.json member; the refusals are asserted as before. |
| packs/infra/storage/HeldSetAgreementTest | (Subject) | ADAPTED | The subject carries no level; the census agreement with the golden is asserted as before. |
| packs/infra/storage/MissionTypeCorpusTest | (the built-in prompts' empty slots) | ADAPTED | The load's warnings list is gone; the no-violation assertion stands for "no legacy slot text". |
| packs/infra/storage/PromptSlotSurfacesTest | aMalformedMarkerIsBlockingWhateverTheVersion -> aMalformedMarkerIsBlocking | ADAPTED | The rule takes no version flag (WP07); the malformed marker and its empty twin are asserted as before. |
| packs/infra/storage/PromptSlotSurfacesTest | aFaultNamesItsLine, aFaultIsAFindingAtTheFile, theCodesSpeakTheWireTokens | ADAPTED | The warning's text, severity and diagnostic token leave; line, file, code and severity of both violations are still asserted. |
| packs/infra/storage/PromptSlotSurfacesTest | loadRecordsAMalformedMarkerAsAViolation, loadRecordsATextSlotAsAViolation | ADAPTED | The load has no warnings channel any more (WP07 M2); the violations are asserted as before. |
| packs/infra/storage/StepEnhancementCompositionTest | (enhancer fixture, Javadoc) | ADAPTED | The enhancer's pack.yaml carries no label (it was the level's token); the tests were already dependency-based (WP02) and are unchanged. |
| packs/infra/storage/VocabularyEqualityTest | everyPackWireTokenIsInTheContractsCodeEnums | ADAPTED | The placement codes (pack_level_missing, pack_level_mismatch, org_fragment_missing) left with their package (WP07); the projection's sample asserts a warning (file_not_held) and two violations, and every projected token is still in the contract's enums. |
| packs/infra/storage/rules/StorageRulesetsTest | Order.theVerdictIsInRegistrationOrder | ADAPTED | The retired slot warning leaves the ordered list; the registration order is asserted over the remaining codes. |
| scripts/ci/generated-client/exercise.py | listEffectiveArtifacts, getEffectiveArtifact probes; new getOffering label probe | ADAPTED | The per-artifact reads carry no level (DC-23): the probes check none is decoded, and a new probe reads OfferingPack.level as the built-in pack's label string. |
| web-transport/RefusalHandlerTest | (status and title rows) | ADAPTED | The pack_level_mismatch row leaves the status and title tables with the code. |

## The contract scenarios after WP08

`:deployable` runs 2,823 tests with 170 red, all Cucumber scenarios: WP04's 168 (the same set, none fixed and none
changed), and two more that WP07's retirement of S1 DC4's level clause turned red, both deciding by level and so in the
planned class: `registration/whole-pack-registration.feature`, "An upload that declares org over a pack stored at the
built-in level is refused 422, and nothing is written", and the outline "a change of the level, and of the pack_id"
(Example #1.1). They are WP05's to retire or restate. Five other scenarios were red for WP07's new notices member alone
and are adapted above.

## Not done, with reason

- The Cucumber scenarios (`contracts/charter/scenarios/*.feature`) are WP05's. The step glue binds their current text:
  the `{word}` before `pack` configures nothing, and `ProfileSteps` writes it as the label.
- `docs/conformance/divergences.yaml` and `divergence-register.md` (WP06): DIV-022 (`org_fragment_missing`) has nothing
  left to record, since the service no longer refuses a pack without a fragment and core accepts it too; DIV-024's
  evidence names the retired plant `control-no-pack-level-on-a-bare-path`, and should name
  `control-no-generated-by-and-no-pack-level`, which `core_verdicts.py` now maps to it.
- Of the 63 load fixtures under `service/packs/src/test/resources/load-fixtures/`, only one is read by a test
  (`FileSystemPackSourcesTest`, its `files`); no test reads any `expected.json`. The level-only ones are retired here;
  whether the corpus is kept at all is outside this WP.
- Commit hygiene: the deletion of the five placement test files was staged before commit 2238f4198 (a script commit),
  so that commit carries it; the deletion is judgement, classified above, and no script rule produced it.
