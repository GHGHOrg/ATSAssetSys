package app.ghghorg.atsassets.ui.theme

import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

// 44a step 3 (CR7; spec 6, Visual design; K9; design/decisions.md D-04, D-20, D-21): the design token files in
// design/tokens/ are W3C design tokens (DTCG 2025.10), and the values spec 6 names are the ones in the files.
// 47 step 6 (CR9; spec C30; 47 decision 5): the design system's own checks (light and dark hold the same tokens, every
// color's hex matches its components, every reference resolves, the card shadow has two layers) moved to its own
// repository (scripts/token-check.mjs), which runs them on every pull request and tag; design-pin.sh refresh runs them
// again before a version is pinned here. This test keeps what only ATS can check: spec 6's values.
// 53 step 5 (CR15; spec C30, AC-84): the files are read through the finance pack (PinnedTokens).
class TokenFilesTest {
    private val light by lazy { PinnedTokens.theme("light") }
    private val dark by lazy { PinnedTokens.theme("dark") }
    private val base by lazy { PinnedTokens.base() }

    private fun hex(
        tokens: Map<String, PinnedTokens.Token>,
        name: String,
    ): String {
        assertEquals("$name is a color", "color", PinnedTokens.resolve(tokens, name).type)
        return PinnedTokens.hex(tokens, name)
    }

    private fun px(name: String): Int {
        val token = PinnedTokens.resolve(base, name)
        assertEquals("$name is a dimension", "dimension", token.type)
        val value = token.value.jsonObject
        assertEquals("$name is in px", "px", value.getValue("unit").jsonPrimitive.content)
        return value.getValue("value").jsonPrimitive.int
    }

    // Spec 6, Visual design (1), Number format and color, and the icon colors of (4) (design/decisions.md D-46).
    @Test
    fun theColorsSpec6Names_areTheOnesInTheFiles() {
        val expected =
            listOf(
                Triple("color.page", "#EBF0F8", "#0A1A36"),
                Triple("color.card", "#DFE7F6", "#0E2B47"),
                Triple("color.band", "#0A1A36", "#0A1A36"),
                Triple("color.on-band", "#FFFFFF", "#E6ECF5"),
                Triple("color.summary", "#153D5A", "#1C4F6C"),
                Triple("color.text", "#0A1A36", "#E6ECF5"),
                Triple("color.text-secondary", "#295C85", "#B0C4E8"),
                Triple("color.gold", "#C9A227", "#E0BC4A"),
                Triple("color.gain", "#1B6B1F", "#7FD47A"),
                Triple("color.loss", "#B3261E", "#FFB4AB"),
                Triple("color.gain-on-summary", "#8FE08A", "#8FE08A"),
                Triple("color.loss-on-summary", "#FFC2BB", "#FFC2BB"),
                Triple("color.error", "#7F5714", "#B7A182"),
                Triple("color.status-info", "#5185C7", "#73B1FF"),
                Triple("color.status-warning", "#A5721B", "#BA7F14"),
                Triple("color.status-success", "#8B45FA", "#6E7CFD"),
                Triple("finance.color.gain", "#1B6B1F", "#7FD47A"),
                Triple("finance.color.loss", "#B3261E", "#FFB4AB"),
                Triple("finance.color.gain-on-summary", "#8FE08A", "#8FE08A"),
                Triple("finance.color.loss-on-summary", "#FFC2BB", "#FFC2BB"),
                Triple("color.icon-action", "#0E2B47", "#E0BC4A"),
                Triple("color.icon-chevron", "#295C85", "#B0C4E8"),
                Triple("color.icon-band", "#FFFFFF", "#E6ECF5"),
            )
        for ((name, inLight, inDark) in expected) {
            assertEquals("$name in light", inLight, hex(light, name))
            assertEquals("$name in dark", inDark, hex(dark, name))
        }
        assertEquals("The dark bar has no pill", 0.0, PinnedTokens.alpha(dark, "color.bar-pill"), 0.0)
    }

    // Spec 6, Visual design (2), (3), (4) and (5).
    @Test
    fun theSizesSpec6Names_areTheOnesInTheFiles() {
        assertEquals(8, px("radius.default"))
        assertEquals(4, px("radius.checkbox"))
        assertEquals(12, px("space.margin"))
        assertEquals(8, px("space.gap"))
        assertEquals(10, px("space.inset"))
        assertEquals(48, px("space.touch"))
        assertEquals(24, px("icon.size"))
        assertEquals(2, PinnedTokens.resolve(base, "icon.stroke").value.jsonPrimitive.int)
        assertEquals(72, px("bar.height"))
        assertEquals(84, px("bar.pill-min-width"))
        val sizes =
            mapOf(
                "type.screen-title" to 22,
                "type.big-figure" to 32,
                "type.big-figure-fallback" to 28,
                "type.body" to 16,
                "type.small" to 14,
                "type.button" to 14,
                "type.one-day" to 12,
            )
        for ((role, size) in sizes) assertEquals(role, size, px("$role.size"))
        assertEquals("Asap", PinnedTokens.resolve(base, "type.body.family").value.jsonPrimitive.content)
        assertEquals("Asap Condensed", PinnedTokens.resolve(base, "type.one-day.family").value.jsonPrimitive.content)
        assertEquals(400, PinnedTokens.resolve(base, "type.body.weight").value.jsonPrimitive.int)
        assertEquals(500, PinnedTokens.resolve(base, "type.screen-title.weight").value.jsonPrimitive.int)
    }

    // AC-84: what the app takes from the pack since 53 equals the core's old names, so the look does not change.
    @Test
    fun thePacksOwnValues_equalTheCoresOldNames() {
        val colors = listOf("gain", "loss", "gain-on-summary", "loss-on-summary").associateBy { it } + ("cash" to "slice-cash")
        for ((pack, core) in colors) {
            for (theme in listOf(light, dark)) assertEquals(pack, hex(theme, "color.$core"), hex(theme, "finance.color.$pack"))
        }
        for (size in listOf("donut.size", "donut.ring", "donut.swatch", "field.ratio-width")) {
            assertEquals(size, px(size), px("finance.$size"))
        }
        assertEquals(2, PinnedTokens.resolve(base, "finance.donut.gap-degrees").value.jsonPrimitive.int)
    }

    // AC-84 and spec 6, Accessibility (4): 3 to 1 for the status icons and 4.5 to 1 for the error text, on the page, a card
    // and a layer, in both themes.
    @Test
    fun theStatusColors_meetTheContrastRules() {
        val limits = mapOf("status-info" to 3.0, "status-warning" to 3.0, "status-success" to 3.0, "error" to 4.5)
        for ((theme, tokens) in listOf("light" to light, "dark" to dark)) {
            for ((color, limit) in limits) {
                for (ground in listOf("page", "card", "float")) {
                    val ratio = contrast(hex(tokens, "color.$color"), hex(tokens, "color.$ground"))
                    assertTrue("$color on $ground in $theme: $ratio", ratio >= limit)
                }
            }
        }
    }

    // WCAG's contrast ratio of two "#RRGGBB" colors.
    private fun contrast(
        one: String,
        other: String,
    ): Double {
        val (dark, light) = listOf(luminance(one), luminance(other)).sorted()
        return (light + 0.05) / (dark + 0.05)
    }

    private fun luminance(hex: String): Double {
        val parts = hex.removePrefix("#").chunked(2).map { it.toInt(16) / 255.0 }
        val linear = parts.map { if (it <= 0.04045) it / 12.92 else ((it + 0.055) / 1.055).pow(2.4) }
        return linear[0] * 0.2126 + linear[1] * 0.7152 + linear[2] * 0.0722
    }

    // The checks' own helper, on WCAG's two ends: black on white is 21 to 1, a color on itself 1 to 1.
    @Test
    fun contrast_ofBlackOnWhite_is21() {
        assertEquals(21.0, contrast("#000000", "#FFFFFF"), 0.001)
        assertEquals(1.0, contrast("#7F5714", "#7F5714"), 0.001)
    }
}
