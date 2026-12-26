import groovy.json.JsonSlurper
import java.io.File

// 53 step 3 (CR15; its decision 2): moved here from app/build.gradle.kts, so its rules have unit tests (TokenFileTest).
object TokenFile {
    class Token(
        val type: String?,
        val value: Any?,
    )

    fun read(file: File): Map<String, Token> {
        val into = linkedMapOf<String, Token>()
        collect(JsonSlurper().parse(file) as Map<*, *>, "", null, into)
        return into
    }

    // The design system's tiers since its v1.6.0: a role points to a slot (color.palette.*), a slot to a hue (color.hue.*),
    // a pack's own under its name (finance.color.hue.*). Only roles are for apps (AC-84).
    private val HUE_OR_SLOT = Regex("(^|\\.)color\\.(hue|palette)\\.")

    // The longest chain at v1.8.0 is 3 steps; more than this is a loop.
    private const val MOST_STEPS = 10

    /**
     * One theme's colors ("light" or "dark") as ATS takes them (spec C30): the core's, its slots replaced by the finance
     * pack's palette, and the pack's own under its name. Without a pack folder the core alone, until 53 step 5.
     */
    fun readTheme(
        tokens: File,
        theme: String,
    ): Map<String, Token> {
        val core = read(File(tokens, "color.$theme.tokens.json"))
        if (!hasPack(tokens)) return core
        val palette = read(packFile(tokens, "palette.tokens.json"))
        for (slot in palette.keys) {
            check(slot in core && HUE_OR_SLOT.containsMatchIn(slot)) {
                "design/tokens/finance/palette.tokens.json names $slot, which is no slot of the core"
            }
        }
        return core + palette + read(packFile(tokens, "color.$theme.tokens.json"))
    }

    /** The sizes and type, the core's and the finance pack's own. */
    fun readBase(tokens: File): Map<String, Token> {
        val core = read(File(tokens, "base.tokens.json"))
        return if (hasPack(tokens)) core + read(packFile(tokens, "base.tokens.json")) else core
    }

    private fun hasPack(tokens: File) = File(tokens, "finance").isDirectory

    private fun packFile(
        tokens: File,
        name: String,
    ): File {
        val file = File(tokens, "finance/$name")
        check(file.isFile) { "design/tokens/finance/$name is missing: ATS reads the design system through its finance pack (spec C30)" }
        return file
    }

    /** The color roles, each token's name to its name in the theme: color.on-band is onBand, finance.color.gain financeGain. */
    fun colorRoles(all: Map<String, Token>): Map<String, String> {
        val roles = all.filter { (name, token) -> token.type == "color" && !HUE_OR_SLOT.containsMatchIn(name) }.keys
        return roles.associateWith { camel(it.removePrefix("color.").replace(".color.", "-")) }
    }

    /** The color [name] holds in the end, as "#RRGGBB". */
    fun hex(
        all: Map<String, Token>,
        name: String,
    ): String = (resolve(all, name).value as Map<*, *>)["hex"] as String

    private fun collect(
        group: Map<*, *>,
        prefix: String,
        inherited: String?,
        into: MutableMap<String, Token>,
    ) {
        val type = group["\$type"] as String? ?: inherited
        for ((key, child) in group) {
            key as String
            if (key.startsWith("$") || child !is Map<*, *>) continue
            val name = if (prefix.isEmpty()) key else "$prefix.$key"
            val isToken = child.containsKey("\$value")
            if (isToken) {
                into[name] = Token(child["\$type"] as String? ?: type, child["\$value"])
            } else {
                collect(child, name, type, into)
            }
        }
    }

    private fun resolve(
        all: Map<String, Token>,
        name: String,
    ): Token {
        val path = mutableListOf(name)
        var token = all.getValue(name)
        while (true) {
            val target = (token.value as? String)?.takeIf { it.startsWith("{") }?.trim('{', '}') ?: return token
            token = checkNotNull(all[target]) { "Design token ${path.last()} refers to $target, which no token file holds" }
            path += target
            check(path.size <= MOST_STEPS && path.indexOf(target) == path.lastIndex) {
                "Design token $name: its references do not end: ${path.joinToString()}"
            }
        }
    }

    private fun camel(name: String): String {
        val parts = name.split('-')
        return parts.first() + parts.drop(1).joinToString("") { part -> part.replaceFirstChar { it.uppercase() } }
    }

    private fun argb(color: Map<*, *>): String {
        val hex = (color["hex"] as String).removePrefix("#").uppercase()
        val alpha = Math.round(((color["alpha"] as Number?)?.toDouble() ?: 1.0) * 255).toInt()
        return "0x" + "%02X".format(alpha) + hex
    }

    private fun px(value: Any?): Int = if (value is Map<*, *>) (value["value"] as Number).toInt() else (value as Number).toInt()

    // A size or an opacity as a Kotlin Float literal; a checkbox's dense outline is 1.5 and an opacity 0.38.
    private fun decimal(value: Any?): String = ((if (value is Map<*, *>) value["value"] else value) as Number).toDouble().toString() + "f"

    fun kotlin(
        light: Map<String, Token>,
        dark: Map<String, Token>,
        base: Map<String, Token>,
    ): String {
        val roles = colorRoles(light)
        require(colorRoles(dark) == roles) { "light and dark differ (D-04)" }
        val colors = roles.values

        fun argbMap(all: Map<String, Token>) = roles.entries.joinToString(",\n") { (token, role) -> "            \"$role\" to ${argb(resolve(all, token).value as Map<*, *>)}" }

        fun shadow(all: Map<String, Token>) = (all.getValue("shadow.card").value as List<*>).joinToString(", ") { layer ->
            layer as Map<*, *>
            val color = argb(layer["color"] as Map<*, *>)
            val sizes = listOf("offsetX", "offsetY", "blur", "spread").joinToString(", ") { px(layer[it]).toString() }
            "TokenShadowLayer(Color($color), $sizes)"
        }
        val typeRoles =
            base.keys
                .filter { it.startsWith("type.") }
                .map { it.split('.')[1] }
                .distinct()
        val types =
            typeRoles.joinToString(",\n") { role ->
                val family = resolve(base, "type.$role.family").value as String
                val size = px(base.getValue("type.$role.size").value)
                val line = px(base.getValue("type.$role.line-height").value)
                val weight = px(base.getValue("type.$role.weight").value)
                "            \"${camel(role)}\" to TokenType(\"$family\", $size, $line, $weight)"
            }
        val sizeTokens = base.filter { (name, token) -> !name.startsWith("type.") && token.type in setOf("dimension", "number") }
        val sizes =
            sizeTokens.keys.joinToString(",\n") { name ->
                "            \"${camel(name.replace('.', '-'))}\" to ${decimal(resolve(base, name).value)}"
            }
        return buildString {
            appendLine("// Generated from design/tokens/ by app/build.gradle.kts (DesignTokensKotlin; 44a step 4). Do not edit:")
            // 47 step 8: one line, so the generated file keeps its line count (and the debug dex its line numbers).
            appendLine(
                "// change the token files in GHGHOrg/corporate-design-system and raise the pin in design/PIN.json " +
                    "(spec K9, C30; design/decisions.md D-22, D-48); design/ itself is never edited.",
            )
            appendLine("package app.ghghorg.atsassets.ui.theme")
            appendLine()
            appendLine("import androidx.compose.ui.graphics.Color")
            appendLine()
            appendLine("internal data class TokenShadowLayer(")
            appendLine("    val color: Color,")
            listOf("offsetX", "offsetY", "blur", "spread").forEach { appendLine("    val $it: Int,") }
            appendLine(")")
            appendLine()
            appendLine("internal data class TokenType(val family: String, val size: Int, val lineHeight: Int, val weight: Int)")
            appendLine()
            appendLine("internal class TokenPalette(private val argb: Map<String, Long>, val cardShadow: List<TokenShadowLayer>) {")
            colors.forEach { appendLine("    val $it: Color get() = Color(argb.getValue(\"$it\"))") }
            appendLine("}")
            appendLine()
            appendLine("internal object TokenColors {")
            appendLine("    val lightArgb: Map<String, Long> =")
            appendLine("        mapOf(")
            appendLine(argbMap(light) + ",")
            appendLine("        )")
            appendLine("    val darkArgb: Map<String, Long> =")
            appendLine("        mapOf(")
            appendLine(argbMap(dark) + ",")
            appendLine("        )")
            appendLine("    val light = TokenPalette(lightArgb, listOf(${shadow(light)}))")
            appendLine("    val dark = TokenPalette(darkArgb, listOf(${shadow(dark)}))")
            appendLine("}")
            appendLine()
            appendLine("internal object TokenBase {")
            appendLine("    val sizes: Map<String, Float> =")
            appendLine("        mapOf(")
            appendLine("$sizes,")
            appendLine("        )")
            appendLine("    val types: Map<String, TokenType> =")
            appendLine("        mapOf(")
            appendLine("$types,")
            appendLine("        )")
            appendLine("}")
        }
    }
}
