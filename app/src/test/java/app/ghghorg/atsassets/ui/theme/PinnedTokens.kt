package app.ghghorg.atsassets.ui.theme

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import java.io.File

/**
 * The pinned design token files as ATS takes them (spec C30, CR15; 53 step 5): the core's colors through the finance pack's
 * palette, and the pack's own. Read here on its own, not with the generator's code (buildSrc/), so that TokenFilesTest and
 * ThemeTokensTest check the generator's result against a second reading.
 */
internal object PinnedTokens {
    class Token(
        val type: String?,
        val value: JsonElement,
    )

    /** One theme's colors, "light" or "dark"; in light and dark the palette is the same. */
    fun theme(name: String): Map<String, Token> {
        val core = read("color.$name.tokens.json") + read("finance/palette.tokens.json")
        return core + read("finance/color.$name.tokens.json")
    }

    fun base(): Map<String, Token> = read("base.tokens.json") + read("finance/base.tokens.json")

    /** Whether [name] is a hue or a slot, the design system's inner tiers, which no app uses (AC-84). */
    fun isHueOrSlot(name: String): Boolean = ".hue." in name || ".palette." in name

    /** A token's name in the generated theme: color.on-band is onBand, finance.color.gain is financeGain. */
    fun themeName(token: String): String {
        val words = token.split('.', '-').toMutableList()
        words.remove("color")
        return words.first() + words.drop(1).joinToString("") { word -> word.replaceFirstChar { it.uppercase() } }
    }

    fun resolve(
        tokens: Map<String, Token>,
        name: String,
    ): Token {
        var token = tokens[name]
        assertNotNull("Token $name", token)
        repeat(10) {
            val text = (token!!.value as? JsonPrimitive)?.content
            if (text == null || !text.startsWith("{")) return token!!
            val target = text.removePrefix("{").removeSuffix("}")
            token = tokens[target]
            assertNotNull("$name refers to $target, which exists", token)
        }
        fail("$name: its references do not end")
        return token!!
    }

    fun hex(
        tokens: Map<String, Token>,
        name: String,
    ): String = resolve(tokens, name).value.jsonObject.getValue("hex").jsonPrimitive.content.uppercase()

    fun alpha(
        tokens: Map<String, Token>,
        name: String,
    ): Double = (resolve(tokens, name).value.jsonObject["alpha"] as? JsonPrimitive)?.double ?: 1.0

    private fun read(name: String): Map<String, Token> {
        val path = System.getProperty("atsassets.tokens")
        assertNotNull("The build passes the design token folder (app/build.gradle.kts)", path)
        val file = File(path!!, name)
        assertTrue("$name exists in design/tokens/", file.isFile)
        val tokens = linkedMapOf<String, Token>()
        collect(Json.parseToJsonElement(file.readText()).jsonObject, "", null, tokens)
        return tokens
    }

    // A DTCG token is an object with "$value"; a group passes its "$type" down to the tokens inside it.
    private fun collect(
        group: JsonObject,
        prefix: String,
        inherited: String?,
        into: MutableMap<String, Token>,
    ) {
        val type = (group["\$type"] as? JsonPrimitive)?.content ?: inherited
        for ((key, child) in group) {
            if (key.startsWith("$") || child !is JsonObject) continue
            val name = if (prefix.isEmpty()) key else "$prefix.$key"
            if ("\$value" in child) {
                into[name] = Token((child["\$type"] as? JsonPrimitive)?.content ?: type, child.getValue("\$value"))
            } else {
                collect(child, name, type, into)
            }
        }
    }
}
