import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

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

    // AC-84: hues and slots (the design system's tiers since its v1.6.0) are not in the theme; a role reads through them.
    @Test
    fun huesAndSlots_areLeftOut_andRolesReadThroughThem() {
        val layered =
            colors(
                """"hue": { "navy-1": ${color("#EBF0F8")} }, "palette": { "neutral-1": ${ref("color.hue.navy-1")} },
                   "page": ${ref("color.palette.neutral-1")}""",
            )
        val kotlin = TokenFile.kotlin(layered, layered, base)
        assertEquals(listOf("page"), Regex("val (\\w+): Color get\\(\\)").findAll(kotlin).map { it.groupValues[1] }.toList())
        assertEquals(2, Regex("\"page\" to 0xFFEBF0F8").findAll(kotlin).count())
    }

    @Test(timeout = 10_000)
    fun referencesInALoop_stopWithAMessage() {
        val loop = colors(""""page": ${ref("color.card")}, "card": ${ref("color.page")}""")
        val refused = assertThrows(IllegalStateException::class.java) { TokenFile.kotlin(loop, loop, base) }
        assertEquals("Design token color.page: its references do not end: color.page, color.card, color.page", refused.message)
    }

    @Test
    fun aReferenceToNoToken_stopsWithAMessage() {
        val broken = colors(""""page": ${ref("color.palette.neutral-1")}""")
        val refused = assertThrows(IllegalStateException::class.java) { TokenFile.kotlin(broken, broken, base) }
        assertEquals("Design token color.page refers to color.palette.neutral-1, which no token file holds", refused.message)
    }

    // A design/tokens/ folder: the core's grey page and red error in slots, and the finance pack when [pack].
    private fun tokenFolder(pack: Boolean): File {
        val dir = folder.newFolder()
        val core =
            """{ "color": { "${'$'}type": "color", "hue": { "grey": ${color("#F1F3F5")}, "navy": ${color("#EBF0F8")} },
                 "palette": { "neutral-1": ${ref("color.hue.grey")} }, "page": ${ref("color.palette.neutral-1")} } }"""
        val own =
            """{ "finance": { "color": { "${'$'}type": "color", "hue": { "green": ${color("#1B6B1F")} },
                 "palette": { "gain-1": ${ref("finance.color.hue.green")} }, "gain": ${ref("finance.color.palette.gain-1")},
                 "paper": ${ref("color.page")} } } }"""
        for (theme in listOf("light", "dark")) File(dir, "color.$theme.tokens.json").writeText(core)
        File(dir, "base.tokens.json").writeText("""{ "space": { "touch": $SIZE_48 } }""")
        if (!pack) return dir
        val finance = File(dir, "finance").apply { mkdir() }
        for (theme in listOf("light", "dark")) File(finance, "color.$theme.tokens.json").writeText(own)
        File(finance, "base.tokens.json").writeText("""{ "finance": { "donut": { "size": $SIZE_48 } } }""")
        File(finance, "palette.tokens.json")
            .writeText("""{ "color": { "palette": { "${'$'}type": "color", "neutral-1": ${ref("color.hue.navy")} } } }""")
        return dir
    }

    // Spec C30: the core's colors are read through the pack's palette, and the pack's own colors come under its name.
    @Test
    fun withThePack_rolesTakeItsPalette_andItsOwnColorsAndSizesAreRead() {
        val dir = tokenFolder(pack = true)
        val light = TokenFile.readTheme(dir, "light")
        assertEquals("#EBF0F8", TokenFile.hex(light, "color.page"))
        assertEquals("#1B6B1F", TokenFile.hex(light, "finance.color.gain"))
        assertEquals("A pack's role on a core role follows the palette too", "#EBF0F8", TokenFile.hex(light, "finance.color.paper"))
        assertEquals(listOf("page", "financeGain", "financePaper"), TokenFile.colorRoles(light).values.toList())
        assertTrue("finance.donut.size" in TokenFile.readBase(dir))
    }

    @Test
    fun aMissingPackFile_stopsWithAMessage() {
        for (name in listOf("palette.tokens.json", "color.dark.tokens.json", "base.tokens.json")) {
            val dir = tokenFolder(pack = true)
            assertTrue(File(dir, "finance/$name").delete())
            val refused =
                assertThrows(IllegalStateException::class.java) {
                    TokenFile.readTheme(dir, "dark")
                    TokenFile.readBase(dir)
                }
            assertEquals("design/tokens/finance/$name is missing: ATS reads the design system through its finance pack (spec C30)", refused.message)
        }
    }

    @Test
    fun aPaletteForASlotTheCoreLacks_isRefused() {
        val dir = tokenFolder(pack = true)
        File(dir, "finance/palette.tokens.json").writeText("""{ "color": { "palette": { "neutral-9": ${ref("color.hue.navy")} } } }""")
        val refused = assertThrows(IllegalStateException::class.java) { TokenFile.readTheme(dir, "light") }
        assertEquals("design/tokens/finance/palette.tokens.json names color.palette.neutral-9, which is no slot of the core", refused.message)
    }

    // Since the pin was raised (53 step 5): the core alone is never read, not even when the whole pack is missing.
    @Test
    fun withoutAPack_theBuildStops() {
        val dir = tokenFolder(pack = false)
        val refused = assertThrows(IllegalStateException::class.java) { TokenFile.readTheme(dir, "light") }
        assertTrue(refused.message, refused.message!!.startsWith("design/tokens/finance/palette.tokens.json is missing"))
        assertThrows(IllegalStateException::class.java) { TokenFile.readBase(dir) }
    }

    private companion object {
        const val SIZE_48 = "{ \"\$type\": \"dimension\", \"\$value\": { \"value\": 48, \"unit\": \"px\" } }"
    }
}
