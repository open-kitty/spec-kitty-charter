import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import org.openapitools.codegen.OpenAPINormalizer

/**
 * Writes the Python generator's templates that the build changes.
 *
 * The enum template gets the one change "Generate your own client" (Step 4) makes: a `_missing_` method that maps an enum value the client does not know to `UNKNOWN_DEFAULT_OPEN_API`. Pydantic refuses
 * an unknown value even with `enumUnknownDefaultCase=true`, so without it a value a later 0.x minor adds fails the
 * decode.
 *
 * The three packaging templates require urllib3 2.8.0 or later, where the generator still admits 2.7.0, a version with
 * known advisories (PYSEC-2026-4175, -4176 and -4177). The published wheel takes its requirements from them.
 *
 * The templates come from the openapi-generator on the build's own class path, the version the catalog pins and
 * `gradle/verification-metadata.xml` verifies, so the patch always applies to the generator that runs. A generator bump
 * changes the task's class path, so Gradle writes the template again. A template whose anchor is not there exactly
 * once, or that names the urllib3 floor another number of times, fails the build, as the guide's script does.
 */
@DisableCachingByDefault(because = "It reads a few resources; a cache entry would cost more than the work")
abstract class PythonClientTemplates : DefaultTask() {
    @get:OutputDirectory abstract val templateDir: DirectoryProperty

    @TaskAction
    fun write() {
        write(TEMPLATE, patch(read(TEMPLATE)))
        URLLIB3_FLOORS.forEach { (template, count) -> write(template, raiseUrllib3(read(template), count)) }
    }

    private fun write(template: String, text: String) {
        val target = templateDir.get().file(template.removePrefix("python/")).asFile
        target.parentFile.mkdirs()
        target.writeText(text, Charsets.UTF_8)
    }

    companion object {
        const val TEMPLATE = "python/model_enum.mustache"

        /** The line the method follows; the guide's script anchors on the same line. */
        const val ANCHOR = "        return cls(json.loads(json_str))\n"

        const val MISSING = "\n    @classmethod\n" +
            "    def _missing_(cls, value):\n" +
            "        \"\"\"A value this client does not know, from a later 0.x minor of the contract.\"\"\"\n" +
            "        return cls.UNKNOWN_DEFAULT_OPEN_API\n"

        /** The template with [MISSING] after [ANCHOR]; fails unless the anchor occurs exactly once. */
        fun patch(template: String): String {
            val count = Regex(Regex.escape(ANCHOR)).findAll(template).count()
            if (count != 1) {
                throw GradleException("the Python enum template holds its anchor $count times, not once; check it")
            }
            return template.replace(ANCHOR, ANCHOR + MISSING)
        }

        /** The packaging templates, and how often each names the urllib3 floor. */
        val URLLIB3_FLOORS = mapOf(
            "python/pyproject.mustache" to 2,
            "python/requirements.mustache" to 1,
            "python/setup.mustache" to 1,
        )
        private val URLLIB3_FLOOR = Regex("""(urllib3[^\n]*?>= ?)2\.7\.0""")

        /** The template with urllib3 2.8.0 as the floor; fails unless it names the generator's floor [count] times. */
        fun raiseUrllib3(template: String, count: Int): String {
            val found = URLLIB3_FLOOR.findAll(template).count()
            if (found != count) {
                throw GradleException("a Python packaging template names urllib3 2.7.0 $found times, not $count; check it")
            }
            return template.replace(URLLIB3_FLOOR) { it.groupValues[1] + "2.8.0" }
        }

        /** A template of the openapi-generator on the build's class path. */
        fun read(template: String): String {
            val source = OpenAPINormalizer::class.java.classLoader.getResourceAsStream(template)
                ?: throw GradleException("the openapi-generator on the build's class path has no $template")
            return source.use { it.readBytes().toString(Charsets.UTF_8) }
        }
    }
}
