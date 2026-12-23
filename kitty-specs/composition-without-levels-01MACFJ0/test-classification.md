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

## WP05: the contract scenarios, the example packs and their consumers

WP05 brought `contracts/charter/scenarios/*.feature` and the example packs to the model and ended the transient red.
Every scenario the S2 model turned red (WP04's 168 and WP08's 2) is classified below, beside the scenarios WP05 also
changed although they were not red (an assertion of a retired level order or label, which design section 14.7 names).
The classes are WP08's. Scenarios are named by file and title as they stand after WP05; "was" gives the old title
where it changed. No main code changed in WP05, so no row is REGRESSION FIXED: every red was the S2 model's planned
outcome, and no red exposed a defect of WP01 to WP08.

### Counts

| Class of action | Rows |
|---|---|
| REGRESSION FIXED | 0 |
| PRESERVED | 5 |
| RETIRED | 10 |
| ADAPTED | 30 |

### The rows

| File | Scenario | Action | Reason |
|---|---|---|---|
| composition.feature | was "An org pack depending on a project pack refuses the compose" | RETIRED | pack_level_violation is retired with the level (design section 14.7; ADR-0048 d7's level rule). Section 8's replacement row is stated directly: "A pack labelled org depending on a pack labelled project resolves, for the label orders nothing". |
| composition.feature | was "An org pack naming a project pack as its parent_pack refuses the compose" | RETIRED | The same rule for parent_pack. Replaced by "A pack labelled org naming a pack labelled project as its parent_pack resolves". |
| activation-write-proposed-packs.feature | Example #1.5 "The contract declares pack_level_violation 422 ..." and the pack_level_violation row of #1.1 and #1.2 | RETIRED | The code is gone from the contract (WP07); the outline still pins every remaining code of the create and the replace. |
| errors.feature | "The refusal codes the contract marks raised ..." (the pack_level_violation row, the pack_level_mismatch sentence) | RETIRED (the rows) | Both codes are retired; the scenario still holds the raised table to the contract. |
| registration/whole-pack-registration.feature | outline "a change of the level, and of the pack_id", row #1.1 (same pack_id, level changed) | RETIRED | S1 DC4's level clause of the replace identity check is retired (design section 14.3); the pack_id row is kept as a plain scenario, "A replace may not change the pack_id of the stored pack" (revision identity). |
| registration/whole-pack-registration.feature | was "An upload that declares org over a pack stored at the built-in level is refused 422, and nothing is written" | RETIRED, restated | The guarantee "a replace keeps the level" is retired with the level. Restated as contract evidence of the pass-through: "A replace may change the pack_level label, and the offering answers the label as authored" (unit evidence: PackRegistrationServiceTest.aReplaceMayChangeTheLabel). |
| offering.feature | was "The configured level wins over the level pack.yaml declares" | RETIRED, restated | There is no configured level. Restated as "The pack_level label is answered as authored, free text included" (DC-3, DC-23). |
| prompt-slots.feature | "A slot opened and never closed is refused in an unversioned pack too" | RETIRED | After DC-12 both archives were 2.0 and identical, so it repeated the scenario above it; the unversioned descriptor it named is no longer read. The two archives became one, "slots". |
| composition.feature | was "Two distribution packs settling one artifact refuse the compose" | RETIRED, replaced | TWO_DISTRIBUTIONS is gone: unordered settlers that name the same member agree (DC-6). Replaced by the agreeing scenario (accepted, left's copy in force) and its disagreeing twin (refused, naming the settlers first). |
| composition.feature | was "An org pack and a project pack defining one artifact compose as a layer override" | RETIRED, replaced | The layer override across levels is retired (section 8 rows 3 and 4). Replaced by the refused contest of unrelated holders and its passing twin, where team builds on house and names its copy in a replacement entry. |
| composition.feature | was "An org pack and a project pack holding one preset id compose as a layer override" | ADAPTED | Section 8: unrelated holders of one preset id are refused; the scenario now expects the refusal on the activation that holds both. |
| composition.feature | "Two siblings changing one artifact, unsettled, refuse the compose"; "Two siblings defining one artifact, unsettled, refuse the compose"; "On charter's example packs, the org contest without its distribution pack refuses the compose" | PRESERVED | The refused unordered contest is section 3 step 5's first row; only the detail text changed (no "at org", the remedy names depends_on or a settler). |
| composition.feature | "An overrides edge settling the contest serves the compose"; "On charter's example packs, the project settles the org contest ..." | PRESERVED | The counting settlement; text restated without "distribution pack". |
| composition.feature | was "A member's overrides edge does not settle a contest, and the refusal names the member" | ADAPTED | DC-13: an entry that does not count is ignored, never refused alone; the unsettled refusal names the contestants and says why the entry did not count. |
| composition.feature | was "A contestant's overrides edge does not settle its own contest" | ADAPTED | DC-16 and section 3 step 2: a settlement declared by a holder is refused structurally, naming the declarer first. |
| composition.feature | "Two siblings holding one preset id refuse the compose" | PRESERVED | Section 6's unordered preset holders; the detail text changed. |
| composition.feature | was "A child pack and the parent_pack it extends may hold one preset id" | ADAPTED | DC-7: the child now names the parent's copy in a preset replacement entry; a refused twin without the entry is new. |
| composition.feature | "A bare reference is held by the pack that writes it ..." | ADAPTED | alpha built on beta and redefined SHARE bare; it now names beta's copy in a replacement entry. The reference guarantee is unchanged. |
| layer-merge.feature | was "US3 AS1 - a directive held at built-in and at project level is listed once ..." | ADAPTED | Section 3 step 1: proj depends on core and names core's copy; two new twins state the bare redefinition and the unrelated holders (section 8 rows 2 to 4). |
| layer-merge.feature | "A1 - the requirement of a preset id is the union ..."; "A1 - the union floor holds in the writes ..." | ADAPTED | DC-7: house names core's preset copy; the union floor (DC-2) is the guarantee kept. |
| layer-merge.feature | was "A1 - within one level the child's copy of a preset replaces its parent's, so the parent-only item is not required" | ADAPTED (outcome changed) | DC-2 (b) and section 8's parent_pack row: the relaxation is gone; both copies' must-have items are required. The old outcome is not reproduced. |
| layer-merge.feature | "US6 AS1 ..." (settlement), "US6 AS2 ..." (no settlement) | PRESERVED | The settlement and the unsettled 500; the level assertions are dropped (DC-23). |
| layer-merge.feature, routing-catalogs.feature, activation-deny-satisfied.feature (IC-13), registration/closure-faults.feature (the locked replacement) | the C21 integrity refusals and their open twins | PRESERVED | Authored integrity (C21) is kept; the replacing pack now depends on the holder and names its copy, so the refusal is the integrity one, not a contest. Texts lose "a later level". |
| registration/closure-faults.feature | the three self_override and enhances_cycle scenarios at :286, :332, :531 | ADAPTED | proj names acme's copy of C in a replacement entry; the faults the scenarios are about are unchanged. |
| activation-presets.feature (Background) | 18 scenarios | ADAPTED | main extends shared by parent_pack and now names shared's `team` in a preset replacement entry (DC-7). |
| activation-register.feature | was "A child pack's preset takes the place of its parent's ..." | ADAPTED (outcome changed) | DC-7 entry, and DC-2's union: PARENT_ONLY is now required too, so its deny is 409, and a control without the deny stores. |
| vocabulary.feature, effective-glossary.feature, effective-assets-and-skills.feature, effective-artifact.feature, effective-mission-types.feature (Backgrounds) | 25, 16, 21, 8 and 16 scenarios | ADAPTED | The project pack held the built-in pack's id without depending on it (a layer override); it now depends on core or main and names the copies it replaces. Every guarantee of the reads (whole replacement, provenance, links, ETags, 304s, the 404 order) is asserted as before. The two "of one level" contests are restated as unrelated holders. |
| effective-mission-types.feature | "The winner's requirement kinds are answered whole ..." | ADAPTED | proj's own glossary held main's context id bare; it is now its own context, proj-kinds, so the scenario still shows the winner's kinds whole. |
| step-enhancement-slots.feature | 8 scenarios | ADAPTED | proj depends on base and names base's software-dev; C38 on every surface is unchanged. |
| effective-step-prompt.feature | "SC-001 - on charter's example packs ..."; "Research R10 - a closure whose enhancement in force names a slot ..." | ADAPTED | The fragment line has no level; proj names base's mission type. |
| effective-step-prompt.feature | "SC-001, squad R1 - the fragments of a slot are ordered by the closure order, then enhancement id ..." (was "... by level, then pack name ...") | ADAPTED | DC-11 amends ADR-0066 d5: closure order, then enhancement id. The fixture is rebuilt so that every other key, the labels included, gives another order. |
| effective-step-prompt.feature | "FR-003 - an enhancement held and not in force is absent ..." | ADAPTED | The diagnostics member is gone (WP07); the fragment line has no level. |
| effective-overriders.feature | "A selected T hidden by three overriders in force names them all, by URN" (was "... org before project, by URN within a level"); "A required T the document does not select ..." | ADAPTED | DC-11: satisfiedBy and overriddenBy are listings by URN; the fixture distinguishes URN order from dependency order. |
| effective-graph-and-context.feature | the two US5 AS2 scenarios | ADAPTED | The replacing pack names the copies; a layer override's side names its pack, no level (DC-10 (a)). |
| effective-references.feature, artifact-node.feature, agent-profile-reads.feature, effective-agent-profile.feature, effective-reads.feature (B4) | one scenario each | ADAPTED | The replacing pack depends on the holder and names its copy; the guarantee of each read is unchanged. |
| profile-selection.feature | "A Charter whose closure overrides a profile pinned to a human ..."; "Repeating the pin over an agent override does not loosen it"; "A pin to an agent whose profile a project overrides with a human ..." | ADAPTED | #717 and #713: the overriding pack now depends on the pin's pack (or its dependency) and names the copy it replaces; role_pin_overridden still fires. The scoping control is now a Charter over the pin's pack alone, since the overriding pack builds on it. |
| model-recommendation.feature, effective-routing-catalogs.feature | 6 and 1 scenarios | ADAPTED | The catalog object and the read carry no level (DC-23). |
| offering.feature | "The packs are ordered by configured id in code-point order, whatever their labels" (was "... by configured level, then by pack id ...") | ADAPTED | Design section 14.8: the built-in-first order is retired; the guarantee kept is the deterministic order by configured id, shown with labels that run against it. |
| offering.feature | "A pack whose pack.yaml declares no label is listed with no level" | ADAPTED | DC-23: an unlabelled pack answers no level. |
| registration/registration-state.feature | "Packs placed as files read unrecorded, ... whatever label they declare" | ADAPTED | The listing is by configured id (section 14.8), so acme lists before core. |
| prompt-slots.feature | "Text in a slot is refused, beside the pack whose slot is empty" (was "... under schema_version 1.0 ..."), and the archive names | ADAPTED | Every descriptor is 2.0 (DC-12); the text was wrong about the version. |
| step-enhancements.feature, pack-removal.feature, activation-register.feature (US6 AS2 lock), composition.feature (the example settlement), journey-08 (@WIP), integrity/pin-and-verify.feature and trust/source-trust.feature (headers) | titles and texts that named a level for a dependency or a contest | ADAPTED | Wording only: "of one level", "nearer built-in", "distribution pack" and the requester-tier note restated for the model (design section 14.7's candidate files, confirmed scenario by scenario); the assertions were already dependency-based and are unchanged. |
| every feature file | the step `the <level> pack "x" with the file` | ADAPTED | The word configured nothing (WP08); the step is now `the pack "x" with the file`, and ProfileSteps writes no label. |
| service/packs/.../application/SurfaceSubsetTest | the S8 accounting (theRegistrationChangesOnlyOnTheListedRows, theListedRowsAreTheFortyThree) | ADAPTED | The two new descriptor plants below are S8 rows the frozen baseline predates; they are listed as such, and the 43 rows WP12 lists are still counted exactly. |
| the example packs and their consumers | `built-in` renamed `baseline`, pack_id 01MAFKF3P1FPM2JN46QW7EB9SE; tier labels dropped, org-base keeps the one free-text label | ADAPTED | Carry-forward items 1 and 2: the tests, goldens (surfaces.json, validate.json, re-keyed only), facts/example-packs.json, contract examples that describe the example pack, and exercise.py follow the name and id; no assertion changes meaning. |

### New evidence (T034, T035)

- `composition-entries.feature` (new): the rows of design section 3's refusal table and section 8 that no other file
  states, each beside its passing twin and naming its row: a cycle beside a contest (the cycle alone); a replacement
  entry by a pack that holds no copy, naming a pack not built on, or naming a pack built on that holds no copy
  (DC-16); a chain with DC-8's further entry, and its bare-redefinition twin; ordered settlers (a5); a settlement that
  does not count beside one that does (DC-13); a settlement displacing an extendable copy (DC-5, remedy text) and its
  open twin; both malformed entry shapes; a pre-2.0 stored descriptor, its remedy, and the 2.0 release registered over
  it (section 14.4, DC-24).
- In the files above: the bare redefinition and the unrelated holders beside the replacement (layer-merge.feature,
  composition.feature), agreeing and disagreeing settlers (DC-6), a settlement by a holder (DC-16), the preset rows
  (DC-7: the child with and without its preset replacement entry; unrelated preset holders refused), and section 8's
  "a pack depends on a pack configured farther from built-in: accepted". The 7 same-id preset scenarios of section 8
  are `activation-register.feature` (aaa-child), `activation-presets.feature` (main/shared), `layer-merge.feature`
  (house/core, aaa-child/zzz-parent) and `composition.feature` (left/right refused, parent/child with its entry and its
  refused twin, house/team refused).
- Plants `planted/s2-pre-2-0-descriptor` and `planted/s2-old-settlement-entry`: the two old shapes design section 8
  asks a plant of ("a new planted fixture per old shape"), judged by every surface the corpus feeds (registration, compose read, validate mode,
  pack-doctor; goldens re-recorded with `-Dgolden.update=true`). The eight multi-pack rows of the plant list (WP05's create_intent) (a bare
  redefinition, a replacement naming a pack not built on, a settlement by a holder, an unordered preset pair, a
  settlement displacing an extendable copy, a dependent's preset copy without an entry, disagreeing settlers beside
  agreeing ones, a cycle beside a contest) are not plants: the planted corpus is a corpus of single packs, each judged
  alone, so a plant of a closure would have no consumer without new test machinery. Each is stated instead by a
  contract scenario beside its twin (above), with WP02 to WP04's unit tests beside them.

## WP02 reopened: the aggregate review's two defects (DC-26, DC-27)

The aggregate review of the eight combined lanes found two outcomes the model leaves to no rule: a dependent's copy of
a step without its mission type was dropped with no refusal, and one settler's two settlements of one contest were
decided by file order. Both are now refused `pack_sibling_conflict` in the compose (design section 3, DC-26 and DC-27).

| File | Method or scenario | Action | Reason |
|---|---|---|---|
| packs/application/ActionContextWalkTest | was theWalkStartsAtAHeldStepWhoseWinnerIsAPackThatDoesNotDefineTheMissionType, now theWalkStartsAtTheHeldStepOfTheMissionTypeInForce | PRESERVED (old scenario now refused) | Its old closure (project depends on org and holds `action:M/a` but not `M`) is refused as a bare redefinition of `M` (DC-26), so it can no longer be walked. The rewritten scenario, project holding and replacing `M`, is the refusal's remedy and keeps the walk's guarantee. The refusal is pinned by CompositionWithoutLevelsTest.aDependentsStepWithoutItsMissionTypeIsABareRedefinitionOfTheMissionTypeItBuildsOn. |
| packs/application/GraphProjectionTest | was aStepAnotherLevelOverridesIsANodeAndItsLayerOverrideIsListed, now aStepADependentReplacesWithItsMissionTypeIsANodeAndItsLayerOverrideIsListed | PRESERVED (old scenario now refused) | The same old closure, refused under DC-26; the rewrite is the remedy, and the step's layer override is listed beside the mission type's. |
| packs/application/ClosureViewTest | was aStepEnhancerOfAStepThatAnotherPackOverridesWithoutTheMissionTypeIsStillBoundToIt, now aStepEnhancerOfAStepThatADependentReplacesWithItsMissionTypeIsStillBoundToIt | PRESERVED (old scenario now refused) | The enhancer's binding to `org::action:M/s` is kept; project now holds and replaces `M`, since its step copy alone is refused (DC-26). |
| packs/application/ClosureViewTest | aStepEnhancerOfAnActionDeclaredWithoutItsMissionTypeIsRefusedByTheComposeAsTargetMissing, and the new anActionDeclaredWithoutItsMissionTypeThatAPackBuiltOnHoldsIsRefusedAsABareRedefinitionOfIt | PRESERVED (split) | C37's target-missing refusal is kept where no pack holds `M`; where a pack beta builds on holds `M`, the compose now refuses beta's action first, as a bare redefinition of `M` (DC-26), and the new test pins it. |
| packs/domain/CompositionWithoutLevelsTest | aDependentsStepWithoutItsMissionTypeIsABareRedefinitionOfTheMissionTypeItBuildsOn, aStepHeldBelowAHolderOfItsMissionTypeStaysInForceAndAStepWithNoHeldMissionTypeIsNoRedefinition, aStepHeldByAPackRelatedToNoHolderOfItsMissionTypeIsRefused, oneSettlerWhoseTwoEntriesNameDifferentContestantsDisagreesWithItselfAndIsRefused, aSettlerOfBothContestsOfOneIdNamesEachContestsMemberAndPasses, two order-independence cases | New evidence | Each refusal beside its passing twin: the remedy (hold and replace `M`), the step below a holder of `M` (A7, DIV-243), the step whose mission type no pack holds, the displaced contestant's line, one settlement, a settler above, and one settler of both contests (DC-15). |
| pack-doctor/PackDoctorMainTest | aDependentNamesAStepWithoutItsMissionTypeOnlyAsAReferenceAndTheReplacingTwinIsValid | New evidence | The file surface of DC-26: a pack holds a step only with its mission type, so a dependent's steps graph naming core's step alone holds no copy, and its bare edge from the step is refused pack_reference_unqualified, as registration does; the twin that holds and replaces the mission type is valid. It passes before and after the fix: it shows the file surface never reached the silent drop. |
| composition-entries.feature | "A dependent that names a step without its mission type holds no copy of it, so a bare edge from the step is refused" and its twin "the dependent holds the mission type and replaces it, so its step is in force" | New evidence | The same file surface at registration (422 pack_reference_unqualified) beside the remedy (201, both layer overrides listed). |
| composition.feature | "One settler whose two settlements name different members disagrees with itself ..." | New evidence | DC-27 at registration; its twin is "An overrides edge settling the contest serves the compose". |

## Folded on the pull-request branch (after consolidation)

The review findings below HIGH were folded on `feat/keystone-s2-composition-without-levels`. Two test classes are
renamed for the model they state: `packs/domain/CompositionWithoutLevelsTest` is `CompositionEntriesTest`, and
`packs/application/PresetWithoutLevelsTest` is `PresetCompositionTest`. The records above and the acceptance matrix
name them as they were when the Mission was accepted.

| File | Method or scenario | Action | Reason |
|---|---|---|---|
| packs/domain/CompositionEntriesTest | aPackMayDependOnAnyPackWhateverItsLabel | RETIRED | It argued only against the retired `pack_level_violation`; the facts it composed carry no label. The guarantee that any pack may depend on any pack stands in composition.feature ("A pack labelled org depending on a pack labelled project resolves") and PackDescriptorReaderTest.aDescriptorThatDependsOnAPackNeedsNoLabel. |
| packs/domain/CompositionEntriesTest | twoUnrelatedHoldersOfOneIdContestItAndADependencyWithAReplacementEntryComposes | RETIRED | A transition restatement of two rows the class states beside their twins: unorderedHoldersWithNoCountingSettlement... and aBareRedefinitionIsRefused... (whose explicit twin composes). |
| packs/domain/CompositionEntriesTest | aDependentThatHoldsTheIdOfAPackItBuildsOnWinsWithAReplacementEntry | RETIRED | The same closure as the passing twin of aBareRedefinitionIsRefusedNamingTheRedefiningHolderThenTheReplacedOne. |
| packs/domain/CompositionEntriesTest | aDependentsStepWithoutItsMissionType..., aStepHeldByAPackRelatedToNoHolderOfItsMissionTypeIsRefused, oneSettlerWhoseTwoEntriesNameDifferentContestants..., two order-independence cases | New evidence | One refusal names the step's holder, then each holder of M it directly builds on (design section 3, Steps); the unrelated case's remedy offers settling from a common dependent, with its passing twin; a self-disagreeing settler among several is named as such. |
| packs/application/PresetCompositionTest | theClosureTagIsV2AndDigestsNoPackLevelLabel | ADAPTED | Its first assertion compared a configuration with itself; it now relabels each descriptor's `pack_level` both ways and shows the digest unmoved. |
| packs/application/UpgradeToSchemaTwoTest | anOverridesEntryNamingAnAbsentPreSchemaTwoPackIsExcused, aReferenceQualifiedWithANameAReadablePackHoldsIsJudgedEvenWhenAPreSchemaTwoPackDeclaresItToo | New evidence | Design section 14.4: an entry naming an absent pre-2.0 pack is a fault of that absence alone; a name a readable pack holds is that pack's. |
| composition-entries.feature, composition.feature | the DC-26 file surface and its twin; DC-27's self-disagreeing settler | New evidence (ported) | The scenarios of `1cef8617b`, which no lane carried, ported to this tree. |
