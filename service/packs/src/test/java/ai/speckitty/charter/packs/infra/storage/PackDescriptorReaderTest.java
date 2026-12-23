package ai.speckitty.charter.packs.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.kernel.domain.PackDependency;
import ai.speckitty.charter.kernel.domain.PackDescriptor;
import ai.speckitty.charter.kernel.domain.PackOverride;
import ai.speckitty.charter.kernel.validation.Reason;
import ai.speckitty.charter.packs.domain.PackContents.FileRead;
import ai.speckitty.charter.packs.domain.PackContents.SchemaViolation;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/** The reader reports {@code pack.yaml} as facts; the texts below are the ones {@link Wording} writes from them. */
class PackDescriptorReaderTest {

    private static final String VALID =
            "schema_version: \"2.0\"\npack_id: 01ARWG13C00000000000001ABC\npack_version: 1.0.0\nname: qa\n";

    /** {@link #VALID} without its version line: the shape before 2.0, kept only to be refused. */
    private static final String UNVERSIONED = VALID.substring(VALID.indexOf('\n') + 1);

    private static final String BASE = "01M4P01D5TWB5FKZGNNQG3943R";
    private static final String OTHER = "01M4P01D5TWB5FKZGNNQG3943S";

    private static PackDescriptor read(String text) {
        FileRead<PackDescriptor> read = PackDescriptorReader.read(text);
        assertThat(read).isInstanceOf(FileRead.Read.class);
        assertThat(read.file()).isEqualTo("pack.yaml");
        return ((FileRead.Read<PackDescriptor>) read).value();
    }

    private static FileRead.Unreadable<PackDescriptor> unreadable(String text) {
        FileRead<PackDescriptor> read = PackDescriptorReader.read(text);
        assertThat(read).isInstanceOf(FileRead.Unreadable.class);
        assertThat(read.file()).isEqualTo("pack.yaml");
        return (FileRead.Unreadable<PackDescriptor>) read;
    }

    private static List<String> details(String text) {
        return Wording.unreadable("qa", unreadable(text)).stream()
                .map(Reason::detail)
                .toList();
    }

    // ---- a descriptor that conforms ---------------------------------------------------------------

    /** DC-3, DC-20: pack_level is a free display label, read as written whatever it says. */
    @ParameterizedTest
    @ValueSource(strings = {"built-in", "org", "project", "galactic", "Team Alpha (EMEA)", "a"})
    void aLabelIsReportedAsWritten(String label) {
        assertThat(read(VALID + "pack_level: '" + label + "'\n").label()).contains(label);
    }

    @Test
    void aLabelOfSixtyFourCharactersIsAccepted() {
        String longest = "x".repeat(64);

        assertThat(read(VALID + "pack_level: " + longest + "\n").label()).contains(longest);
    }

    @Test
    void anAbsentLabelIsReportedAsEmptyNotDefaulted() {
        assertThat(read(VALID).label()).isEqualTo(Optional.empty());
    }

    /** DC-3: the label is one line of 1 to 64 characters, not blank; anything else is a schema violation at the key. */
    @ParameterizedTest
    @ValueSource(strings = {"''", "\"two\\nlines\"", "\"org\\r\"", "[org]", "'   '", "\"\\t\""})
    void aMalformedLabelMakesTheDescriptorUnreadable(String value) {
        assertThat(unreadable(VALID + "pack_level: " + value + "\n").violations())
                .isNotEmpty()
                .allSatisfy(v -> assertThat(v.pointer()).containsExactly("pack_level"));
    }

    @Test
    void aLabelOverSixtyFourCharactersMakesTheDescriptorUnreadable() {
        assertThat(unreadable(VALID + "pack_level: " + "x".repeat(65) + "\n").violations())
                .singleElement()
                .satisfies(v -> {
                    assertThat(v.keyword()).isEqualTo("maxLength");
                    assertThat(v.pointer()).containsExactly("pack_level");
                });
    }

    /** The label passes the write unchanged, and an absent label stays absent: nothing is invented on write. */
    @ParameterizedTest
    @ValueSource(strings = {"", "pack_level: Team Alpha (EMEA)\n", "pack_level: built-in\n"})
    void theLabelRoundTripsThroughTheDescriptorWriteAsWritten(String label) {
        YamlSerializationStrategy strategy = new YamlSerializationStrategy();
        PackDescriptor authored = read(VALID + label);

        String written = strategy.writeDescriptor(PackDescriptorDso.of(authored));

        assertThat(read(written)).isEqualTo(authored);
        assertThat(read(written).label()).isEqualTo(authored.label());
        if (label.isEmpty()) {
            assertThat(written).doesNotContain("pack_level");
        }
    }

    /** ADR-0063 decision 1: the descriptor names its policy file; without the key the pack has none. */
    @Test
    void aNamedMutabilityPolicyIsReportedAsThePathAndAnAbsentOneIsEmpty() {
        assertThat(read(VALID + "mutability_policy: policy.yaml\n").paths().mutabilityPolicy())
                .contains("policy.yaml");
        assertThat(read(VALID).paths().mutabilityPolicy()).isEmpty();
    }

    /** The key survives the write back: a descriptor written and read again still names its policy file. */
    @Test
    void aNamedMutabilityPolicyRoundTripsThroughTheDescriptorWrite() {
        YamlSerializationStrategy strategy = new YamlSerializationStrategy();
        PackDescriptor named = read(VALID + "pack_drg: drg/fragment.yaml\nmutability_policy: policy.yaml\n");

        String written = strategy.writeDescriptor(PackDescriptorDso.of(named));

        assertThat(written).endsWith("pack_drg: drg/fragment.yaml\nmutability_policy: policy.yaml\n");
        assertThat(read(written)).isEqualTo(named);
    }

    /** DC-12: the descriptor's {@code schema_version} is 2.0, read, written back first, and read again unchanged. */
    @Test
    void theSchemaVersionRoundTripsThroughTheDescriptorWrite() {
        YamlSerializationStrategy strategy = new YamlSerializationStrategy();
        PackDescriptor versioned = read(VALID);
        assertThat(versioned.schemaVersion()).isEqualTo("2.0");

        String written = strategy.writeDescriptor(PackDescriptorDso.of(versioned));

        assertThat(written).startsWith("schema_version: '2.0'\n").contains("pack_id: 01ARWG13C00000000000001ABC\n");
        assertThat(read(written)).isEqualTo(versioned);
    }

    /** DC-12: there is no reader of an earlier shape; an unversioned descriptor is refused at the missing key. */
    @Test
    void anUnversionedDescriptorIsUnreadable() {
        assertThat(unreadable(UNVERSIONED).violations()).singleElement().satisfies(v -> {
            assertThat(v.keyword()).isEqualTo("required");
            assertThat(v.property()).contains("schema_version");
        });
        assertThat(details(UNVERSIONED)).containsExactly("pack.yaml of qa has no schema_version");
    }

    /** DC-12: a descriptor that declares another version, 1.0 included, is refused at the key. */
    @ParameterizedTest
    @ValueSource(strings = {"\"1.0\"", "'1.0'", "\"2\"", "\"2.1\""})
    void aDescriptorOfAnotherVersionIsUnreadable(String version) {
        String text = "schema_version: " + version + "\n" + UNVERSIONED;

        assertThat(unreadable(text).violations()).singleElement().satisfies(v -> {
            assertThat(v.keyword()).isEqualTo("const");
            assertThat(v.pointer()).containsExactly("schema_version");
        });
    }

    @Test
    void anAbsentDependsOnIsEmptyNotDefaulted() {
        assertThat(read(VALID).dependencies()).isEmpty();
    }

    @Test
    void declaredDependenciesAreReportedInFileOrder() {
        PackDescriptor descriptor = read(VALID + """
                pack_level: org
                depends_on:
                  - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
                    range: '>=1.0,<2'
                  - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
                    range: ==1.2.3
                """);

        assertThat(descriptor.dependencies())
                .containsExactly(
                        new PackDependency("01M4P01D5TWB5FKZGNNQG3943R", ">=1.0,<2"),
                        new PackDependency("01M4P01D5TWB5FKZGNNQG3943S", "==1.2.3"));
    }

    @Test
    void aDependencyWithoutItsRangeIsUnreadable() {
        assertThat(details(VALID + "depends_on:\n  - pack_id: 01M4P01D5TWB5FKZGNNQG3943R\n"))
                .isNotEmpty();
    }

    @Test
    void anAbsentOverridesIsEmptyNotDefaulted() {
        assertThat(read(VALID).overrides()).isEmpty();
    }

    /** ADR-0095: the three forms of an override, each read as written, in file order. */
    @Test
    void declaredOverridesAreReportedInFileOrderInTheirForms() {
        PackDescriptor descriptor = read(VALID + """
                overrides:
                  - artifact: directive:DIRECTIVE_009
                    replaces: 01M4P01D5TWB5FKZGNNQG3943R
                    version: 1.2.0
                  - preset: starter
                    replaces: 01M4P01D5TWB5FKZGNNQG3943R
                    version: 1.2.0
                  - artifact: tactic:alpha-tactic
                    member: 01M4P01D5TWB5FKZGNNQG3943S
                    version: 2.0.0rc1
                """);

        assertThat(descriptor.overrides())
                .containsExactly(
                        new PackOverride.Replacement("directive:DIRECTIVE_009", BASE, "1.2.0"),
                        new PackOverride.PresetReplacement("starter", BASE, "1.2.0"),
                        new PackOverride.Settlement("tactic:alpha-tactic", OTHER, "2.0.0rc1"));
        assertThat(descriptor.settlements())
                .containsExactly(new PackOverride.Settlement("tactic:alpha-tactic", OTHER, "2.0.0rc1"));
    }

    /** Each form passes the write unchanged, its version kept as written (Q8). */
    @Test
    void theOverridesRoundTripThroughTheDescriptorWrite() {
        YamlSerializationStrategy strategy = new YamlSerializationStrategy();
        PackDescriptor authored = read(VALID + """
                overrides:
                  - {artifact: directive:DIRECTIVE_009, replaces: 01M4P01D5TWB5FKZGNNQG3943R, version: '1.0'}
                  - {preset: starter, replaces: 01M4P01D5TWB5FKZGNNQG3943R, version: 1.2.0}
                  - {artifact: tactic:alpha-tactic, member: 01M4P01D5TWB5FKZGNNQG3943S, version: 2.0.0}
                """);

        String written = strategy.writeDescriptor(PackDescriptorDso.of(authored));

        assertThat(read(written)).isEqualTo(authored);
        assertThat(read(written).overrides().getFirst().version()).isEqualTo("1.0");
    }

    /**
     * Error handling: the shape before 2.0, and each malformed entry, is refused as a schema violation (design
     * section 3, Refusals: a malformed entry).
     */
    @ParameterizedTest
    @ValueSource(
            strings = {
                // the earlier {artifact, member} entry, an error fixture (s2-migration: keep)
                "  - {artifact: 'directive:X', member: " + BASE + "}",
                // a replacement without its version
                "  - {artifact: 'directive:X', replaces: " + BASE + "}",
                // both replaces and member
                "  - {artifact: 'directive:X', replaces: " + BASE + ", member: " + OTHER + ", version: 1.0.0}",
                // a preset with a member: there is no preset settlement (C-007)
                "  - {preset: starter, member: " + BASE + ", version: 1.0.0}",
                // a preset and an artifact in one entry
                "  - {artifact: 'directive:X', preset: starter, replaces: " + BASE + ", version: 1.0.0}",
                // an empty version
                "  - {artifact: 'directive:X', replaces: " + BASE + ", version: ''}",
                // an entry without its artifact
                "  - {replaces: " + BASE + ", version: 1.0.0}",
                // a key no form declares
                "  - {artifact: 'directive:X', member: " + BASE + ", version: 1.0.0, why: x}"
            })
    void aMalformedOverrideMakesTheDescriptorUnreadable(String entry) {
        assertThat(unreadable(VALID + "overrides:\n" + entry + "\n").violations())
                .isNotEmpty()
                .allSatisfy(v -> assertThat(v.pointer()).startsWith("overrides"));
    }

    /** DC-9: the version is checked for its form only, a PEP 440 version, and refused at the entry's version. */
    @ParameterizedTest
    @ValueSource(strings = {"latest", "1.0.0 beta", ">=1.0"})
    void anOverrideVersionThatIsNoPep440VersionMakesTheDescriptorUnreadable(String version) {
        String text = VALID + "overrides:\n  - {artifact: 'directive:X', replaces: " + BASE + ", version: '" + version
                + "'}\n";

        assertThat(unreadable(text).violations()).singleElement().satisfies(v -> {
            assertThat(v.pointer()).containsExactly("overrides", "0", "version");
            assertThat(v.value()).contains(version);
        });
        assertThat(details(text))
                .containsExactly("pack.yaml of qa: overrides/0/version '" + version + "' is no PEP 440 version");
    }

    /**
     * Design section 3, step 2: within one descriptor, (artifact, replaces), (preset, replaces) and (artifact, member)
     * are each unique, and an artifact never carries both a replacement and a settlement. A qualified and a bare URN are
     * one artifact: the qualifier says where an artifact is read, not which it is.
     */
    static List<String> repeatedEntries() {
        return List.of("""
                  - {artifact: 'directive:D', replaces: 01M4P01D5TWB5FKZGNNQG3943R, version: 1.0.0}
                  - {artifact: 'core::directive:D', replaces: 01M4P01D5TWB5FKZGNNQG3943R, version: 1.1.0}
                """, """
                  - {preset: starter, replaces: 01M4P01D5TWB5FKZGNNQG3943R, version: 1.0.0}
                  - {preset: starter, replaces: 01M4P01D5TWB5FKZGNNQG3943R, version: 1.1.0}
                """, """
                  - {artifact: 'directive:D', member: 01M4P01D5TWB5FKZGNNQG3943R, version: 1.0.0}
                  - {artifact: 'directive:D', member: 01M4P01D5TWB5FKZGNNQG3943R, version: 1.1.0}
                """, """
                  - {artifact: 'directive:D', replaces: 01M4P01D5TWB5FKZGNNQG3943R, version: 1.0.0}
                  - {artifact: 'directive:D', member: 01M4P01D5TWB5FKZGNNQG3943S, version: 1.0.0}
                """, """
                  - {artifact: 'directive:D', member: 01M4P01D5TWB5FKZGNNQG3943S, version: 1.0.0}
                  - {artifact: 'core::directive:D', replaces: 01M4P01D5TWB5FKZGNNQG3943R, version: 1.0.0}
                """);
    }

    @ParameterizedTest
    @MethodSource("repeatedEntries")
    void aRepeatedOverrideIsUnreadableAsTheUniqueItemsKeyword(String entries) {
        String text = VALID + "overrides:\n" + entries;

        assertThat(unreadable(text).violations()).singleElement().satisfies(v -> {
            assertThat(v.keyword()).isEqualTo("uniqueItems");
            assertThat(v.pointer()).containsExactly("overrides");
        });
        assertThat(details(text)).containsExactly("pack.yaml of qa: '/overrides' breaks schema keyword 'uniqueItems'");
    }

    /**
     * One pack may settle both contests of one id (design section 3, step 6), replace an artifact of two packs, and
     * replace a preset and an artifact of one name: none of these repeats an entry.
     */
    @Test
    void distinctEntriesOnOneIdAreRead() {
        PackDescriptor descriptor = read(VALID + """
                overrides:
                  - {artifact: 'directive:D', member: 01M4P01D5TWB5FKZGNNQG3943R, version: 1.0.0}
                  - {artifact: 'directive:D', member: 01M4P01D5TWB5FKZGNNQG3943S, version: 1.0.0}
                  - {artifact: 'tactic:T', replaces: 01M4P01D5TWB5FKZGNNQG3943R, version: 1.0.0}
                  - {artifact: 'tactic:T', replaces: 01M4P01D5TWB5FKZGNNQG3943S, version: 1.0.0}
                  - {preset: 'tactic:T', replaces: 01M4P01D5TWB5FKZGNNQG3943R, version: 1.0.0}
                """);

        assertThat(descriptor.overrides()).hasSize(5);
    }

    @Test
    void everyFieldIsReportedAsWritten() {
        PackDescriptor descriptor = read("""
                schema_version: "2.0"
                pack_id: 01M4P01D5TWB5FKZGNNQG3943R
                pack_version: 1.0.0
                parent_pack: 01M4P01D5TWB5FKZGNNQG3943S
                name: spec-kitty-internal
                pack_level: org
                requires_core: '>=4.0,<5'
                pack_drg: drg/fragment.yaml
                """);

        assertThat(descriptor.packId()).isEqualTo("01M4P01D5TWB5FKZGNNQG3943R");
        assertThat(descriptor.packVersion()).isEqualTo("1.0.0");
        assertThat(descriptor.parentPack()).contains("01M4P01D5TWB5FKZGNNQG3943S");
        assertThat(descriptor.name()).isEqualTo("spec-kitty-internal");
        assertThat(descriptor.label()).contains("org");
        assertThat(descriptor.requiresCore()).contains(">=4.0,<5");
        assertThat(descriptor.paths().packDrg()).contains("drg/fragment.yaml");
    }

    @Test
    void anAbsentOrNullPackDrgIsEmpty() {
        PackDescriptor absent = read(VALID);
        PackDescriptor nulls = read(VALID + "pack_drg: ~\n");

        assertThat(absent.paths().packDrg()).isEmpty();
        assertThat(nulls.paths().packDrg()).isEmpty();
    }

    @Test
    void aNullParentAndAnAbsentRequiresCoreAreEmpty() {
        PackDescriptor descriptor = read(VALID + "parent_pack: null\nrequires_core: null\n");

        assertThat(descriptor.parentPack()).isEmpty();
        assertThat(descriptor.requiresCore()).isEmpty();
        assertThat(read(VALID).requiresCore()).isEmpty();
    }

    @Test
    void aRequiresCoreThatIsNoSpecifierIsStillJustAFactTheReaderDoesNotJudge() {
        assertThat(read(VALID + "requires_core: banana\n").requiresCore()).contains("banana");
    }

    @ParameterizedTest
    @ValueSource(strings = {"surprise", "accompanies_doctrine_pack", "active_charter"})
    void aKeyTheSchemaDoesNotDeclareMakesTheDescriptorUnreadableNamingTheKey(String key) {
        read(VALID);

        assertThat(unreadable(VALID + key + ": x\n").violations())
                .singleElement()
                .satisfies(v -> {
                    assertThat(v.keyword()).isEqualTo("additionalProperties");
                    assertThat(v.pointer()).isEmpty();
                });
        assertThat(details(VALID + key + ": x\n")).containsExactly("pack.yaml of qa: unknown key '" + key + "'");
    }

    @Test
    void theDeclaredKeysAreTheSchemasNotAListInTheReader() {
        List<String> declared = PackSchemas.bundled().declaredProperties("pack-descriptor");

        assertThat(declared)
                .containsExactly(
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
                        "fallback_profile");
    }

    // ---- a descriptor that is not YAML or breaks its schema ------------------------------------------

    @Test
    void aDescriptorThatIsNotYamlIsAParseFailureAndItsTextHasNoParserLine() {
        FileRead.Unreadable<PackDescriptor> bad = unreadable("pack_id: [\n");

        assertThat(bad.parse()).isNotNull();
        assertThat(bad.violations()).isEmpty();
        assertThat(Wording.unreadable("qa", bad))
                .extracting(Reason::detail)
                .singleElement()
                .asString()
                .startsWith("pack.yaml of qa is not valid YAML: ");
    }

    @Test
    void aDocumentThatIsNotAMappingIsTheKeywordTypeAtTheRoot() {
        FileRead.Unreadable<PackDescriptor> bad = unreadable("- a\n- b\n");

        assertThat(bad.violations()).singleElement().satisfies(v -> {
            assertThat(v.keyword()).isEqualTo("type");
            assertThat(v.pointer()).isEmpty();
        });
        assertThat(details("- a\n- b\n")).containsExactly("pack.yaml of qa is not a mapping");
    }

    @Test
    void aMissingRequiredKeyIsTheKeywordRequiredNamingTheKey() {
        FileRead.Unreadable<PackDescriptor> bad =
                unreadable("schema_version: \"2.0\"\npack_id: 01ARWG13C00000000000001ABC\nname: qa\n");

        assertThat(bad.violations()).singleElement().satisfies(v -> {
            assertThat(v.keyword()).isEqualTo("required");
            assertThat(v.property()).contains("pack_version");
        });
        assertThat(details("schema_version: \"2.0\"\npack_id: 01ARWG13C00000000000001ABC\nname: qa\n"))
                .containsExactly("pack.yaml of qa has no pack_version");
    }

    @Test
    void aNonStringValueIsTheKeywordTypeAtTheKey() {
        FileRead.Unreadable<PackDescriptor> bad =
                unreadable("schema_version: \"2.0\"\npack_id: [a]\npack_version: 1.0.0\nname: qa\n");

        SchemaViolation violation = bad.violations().get(0);
        assertThat(violation.keyword()).isEqualTo("type");
        assertThat(violation.pointer()).containsExactly("pack_id");
        assertThat(details("schema_version: \"2.0\"\npack_id: [a]\npack_version: 1.0.0\nname: qa\n"))
                .containsExactly("pack.yaml of qa: pack_id must be a string");
    }

    @ParameterizedTest
    @ValueSource(strings = {"~", "Null", "NULL"})
    void aPlainNullFormInARequiredStringIsRefusedLikeAnExplicitNull(String form) {
        assertThat(details("schema_version: \"2.0\"\npack_id: 01ARWG13C00000000000001ABC\npack_version: 1.0.0\nname: "
                        + form + "\n"))
                .containsExactly("pack.yaml of qa: name must be a string");
    }

    @Test
    void theRequiredKeysAreReportedBeforeTheLabelAndTheRequiresCore() {
        assertThat(details("name: qa\npack_level: ''\nrequires_core: [x]\n"))
                .containsExactly(
                        "pack.yaml of qa has no schema_version",
                        "pack.yaml of qa has no pack_id",
                        "pack.yaml of qa has no pack_version",
                        "pack.yaml of qa: pack_level must not be empty",
                        "pack.yaml of qa: requires_core must be a string");
    }

    @ParameterizedTest
    @ValueSource(strings = {"extra: .nan\n", "extra: {a: .inf}\n", "extra: [null, .nan]\n", "extra: [-.inf, 1e400]\n"})
    void anUndeclaredKeyIsRefusedWhateverItsValue(String extra) {
        assertThat(details(VALID + extra)).containsExactly("pack.yaml of qa: unknown key 'extra'");
    }

    @Test
    void aNonFiniteNumberWhereAStringIsDeclaredIsStillRefused() {
        assertThat(unreadable(VALID.replace("pack_version: 1.0.0", "pack_version: .nan"))
                        .violations())
                .singleElement()
                .satisfies(v -> {
                    assertThat(v.pointer()).containsExactly("pack_version");
                    assertThat(v.keyword()).isEqualTo("type");
                    assertThat(v.value()).contains("NaN");
                });
    }

    @Test
    void aNonFiniteNumberWhereAStringIsDeclaredHasTheTextOfAnyOtherNumber() {
        for (String number : List.of("1.5", ".nan", ".inf", "-.inf", "1e400")) {
            assertThat(Wording.unreadable(
                            "qa", unreadable(VALID.replace("pack_version: 1.0.0", "pack_version: " + number))))
                    .extracting(Reason::detail)
                    .as(number)
                    .containsExactly("pack.yaml of qa: pack_version must be a string");
        }
    }

    /** Each identity field that follows a grammar, with one value that breaks it (FR-003, C-003). */
    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "pack_id: 01ABC|pack_id",
                "pack_id: 01arwg13c00000000000001abc|pack_id",
                "pack_id: 01ARWG13C0000000000000OLIU|pack_id",
                "parent_pack: 01ABC|parent_pack",
                "name: beta pack|name",
                "name: Beta|name",
                "name: _beta|name",
                "name: qa::x|name"
            })
    void anIdentityThatBreaksItsGrammarMakesThePackUnreadable(String line, String field) {
        String key = line.substring(0, line.indexOf(':') + 1);
        String text = VALID.lines().filter(kept -> !kept.startsWith(key)).collect(Collectors.joining("\n", "", "\n"))
                + line + "\n";

        assertThat(unreadable(text).violations())
                .anySatisfy(violation -> assertThat(violation.pointer()).startsWith(field));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "depends_on:\n  - {pack_id: 01ABC, range: '>=1'}\n",
                "overrides:\n  - {artifact: 'directive:X', member: 01ABC, version: 1.0.0}\n",
                "overrides:\n  - {artifact: 'directive:X', replaces: 01ABC, version: 1.0.0}\n",
                "overrides:\n  - {preset: starter, replaces: 01ABC, version: 1.0.0}\n"
            })
    void aNestedPackIdThatIsNoUlidMakesThePackUnreadable(String declaration) {
        assertThat(unreadable(VALID + declaration).violations()).isNotEmpty();
    }

    @Test
    void anEmptyPackVersionIsRefusedWithItsOwnDetail() {
        assertThat(details(
                        "schema_version: \"2.0\"\npack_id: 01ARWG13C00000000000001ABC\npack_version: ''\nname: qa\n"))
                .containsExactly("pack.yaml of qa: pack_version must not be empty");
    }

    /** DC-3: the label decides nothing, so a descriptor that depends on a pack needs none. */
    @Test
    void aDescriptorThatDependsOnAPackNeedsNoLabel() {
        String edge = "depends_on:\n  - {pack_id: 01M4P01D5TWB5FKZGNNQG3943R, range: '>=1'}\n";

        assertThat(read(VALID + edge).dependencies()).hasSize(1);
        assertThat(read(VALID + edge).label()).isEmpty();
        assertThat(read(VALID + "depends_on: []\n").dependencies()).isEmpty();
    }
}
