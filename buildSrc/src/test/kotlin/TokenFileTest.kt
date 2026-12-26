import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

// 53 (CR15; spec C30, K9, AC-84): the design token generator's rules, on small made-up token files. ThemeTokensTest checks
// its result on the pinned files.
class TokenFileTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun tokens(json: String): Map<String, TokenFile.Token> = TokenFile.read(folder.newFile().apply { writeText(json) })

    private fun color(hex: String) = """{ "${'$'}value": { "colorSpace": "srgb", "components": [0, 0, 0], "hex": "$hex" } }"""

    private fun ref(name: String) = """{ "${'$'}value": "{$name}" }"""

    // A color file: [colors] as the body of its color group, and the card shadow every color file has.
    private fun colors(colors: String) = tokens(
        """
            { "color": { "${'$'}type": "color", $colors },
              "shadow": { "card": { "${'$'}type": "shadow", "${'$'}value": [ {
                "color": { "colorSpace": "srgb", "components": [0, 0, 0], "alpha": 0.5, "hex": "#000000" },
                "offsetX": { "value": 0, "unit": "px" }, "offsetY": { "value": 1, "unit": "px" },
                "blur": { "value": 3, "unit": "px" }, "spread": { "value": 0, "unit": "px" } } ] } } }
            """,
    )

    private val base by lazy {
        tokens(
            """
            { "space": { "${'$'}type": "dimension", "touch": { "${'$'}value": { "value": 48, "unit": "px" } } },
              "font": { "${'$'}type": "fontFamily", "asap": { "${'$'}value": "Asap" } },
              "type": { "body": {
                "family": { "${'$'}type": "fontFamily", "${'$'}value": "{font.asap}" },
                "size": { "${'$'}type": "dimension", "${'$'}value": { "value": 16, "unit": "px" } },
                "line-height": { "${'$'}type": "dimension", "${'$'}value": { "value": 24, "unit": "px" } },
                "weight": { "${'$'}type": "fontWeight", "${'$'}value": 400 } } } }
            """,
        )
    }

    @Test
    fun aRole_aReference_aSizeAndAType_areWritten() {
        val light = colors(""""page": ${color("#EBF0F8")}, "icon-action": ${ref("color.page")}""")
        val dark = colors(""""page": ${color("#0A1A36")}, "icon-action": ${ref("color.page")}""")
        val kotlin = TokenFile.kotlin(light, dark, base)
        assertTrue(kotlin, "    val iconAction: Color get() = Color(argb.getValue(\"iconAction\"))" in kotlin)
        assertEquals(2, Regex("\"(page|iconAction)\" to 0xFFEBF0F8").findAll(kotlin).count())
        assertEquals(2, Regex("\"(page|iconAction)\" to 0xFF0A1A36").findAll(kotlin).count())
        assertTrue(kotlin, "\"spaceTouch\" to 48.0f" in kotlin)
        assertTrue(kotlin, "\"body\" to TokenType(\"Asap\", 16, 24, 400)" in kotlin)
        assertTrue(kotlin, "TokenShadowLayer(Color(0x80000000), 0, 1, 3, 0)" in kotlin)
    }

    @Test
    fun lightAndDark_withDifferentColors_areRefused() {
        val light = colors(""""page": ${color("#EBF0F8")}""")
        val dark = colors(""""card": ${color("#0E2B47")}""")
        val refused = assertThrows(IllegalArgumentException::class.java) { TokenFile.kotlin(light, dark, base) }
        assertEquals("light and dark differ (D-04)", refused.message)
    }
}
