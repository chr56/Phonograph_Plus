package util.phonograph.utils

class TemplateContext private constructor(private val variables: Map<String, String>) {

    constructor(vararg variables: Pair<String, String>) : this(mapOf(*variables))

    fun with(vararg variables: Pair<String, String>): TemplateContext = TemplateContext(this.variables + variables)

    fun render(template: String): String =
        PLACEHOLDER.replace(template) { match ->
            val key = match.groupValues[1]
            variables[key] ?: error("Unknown variable '$key' in '$template'")
        }

    private companion object {
        val PLACEHOLDER = Regex("""%\{(\w+)}""")
    }
}