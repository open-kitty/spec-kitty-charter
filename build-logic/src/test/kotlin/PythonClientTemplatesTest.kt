import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.gradle.api.GradleException
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class PythonClientTemplatesTest {

    /** The early signal, in build-logic, that a generator bump changed the anchor line the guide's script patches. */
    @Test
    fun thePinnedGeneratorsTemplateTakesTheMethodOnce() {
        val template = PythonClientTemplates.read(PythonClientTemplates.TEMPLATE)
        assertThat(PythonClientTemplates.patch(template)).contains(PythonClientTemplates.ANCHOR + PythonClientTemplates.MISSING)
    }

    @ParameterizedTest
    @ValueSource(ints = [0, 2])
    fun aTemplateWhoseAnchorIsNotThereExactlyOnceFails(occurrences: Int) {
        val template = "class X:\n    pass\n" + PythonClientTemplates.ANCHOR.repeat(occurrences)
        assertThatThrownBy { PythonClientTemplates.patch(template) }
            .isInstanceOf(GradleException::class.java)
            .hasMessageContaining("$occurrences times")
    }

    @Test
    fun thePinnedGeneratorsPackagingTemplatesGetTheUrllib3FloorEverywhere() {
        PythonClientTemplates.URLLIB3_FLOORS.forEach { (template, count) ->
            val raised = PythonClientTemplates.raiseUrllib3(PythonClientTemplates.read(template), count)
            assertThat(raised).doesNotContain("2.7.0")
            assertThat(Regex("urllib3[^\n]*>= ?2\\.8\\.0").findAll(raised).count()).isEqualTo(count)
        }
        assertThatThrownBy { PythonClientTemplates.raiseUrllib3("urllib3 >= 2.9.0", 1) }
            .isInstanceOf(GradleException::class.java)
    }
}
