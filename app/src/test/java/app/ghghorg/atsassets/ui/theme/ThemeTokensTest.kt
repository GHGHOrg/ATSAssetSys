package app.ghghorg.atsassets.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.roundToInt

// 44a step 4 (CR7; spec K9 and AC-61 (e); 44a decision 6): the theme is built from design/tokens/. The Kotlin the build
// generates from the token files holds every color and type role as the files say, and the color scheme the theme
// gives Material is made of those colors, never the wallpaper's (spec 6, Theme: dynamic color off).
// 53 step 5 (CR15; spec C30, AC-84): the files are read through the finance pack (PinnedTokens); no hue or slot is generated.
class ThemeTokensTest {
    // The ARGB of a color token, references followed, alpha included.
    private fun argb(
        all: Map<String, PinnedTokens.Token>,
        name: String,
    ): Long = ((PinnedTokens.alpha(all, name) * 255).roundToInt().toLong() shl 24) or PinnedTokens.hex(all, name).removePrefix("#").toLong(16)

    @Test
    fun theGeneratedColors_areTheTokenFiles_inBothThemes() {
        for ((theme, generated) in listOf("light" to TokenColors.lightArgb, "dark" to TokenColors.darkArgb)) {
            val all = PinnedTokens.theme(theme)
            val roles = all.filter { (name, token) -> token.type == "color" && !PinnedTokens.isHueOrSlot(name) }.keys
            assertEquals(theme, roles.associate { PinnedTokens.themeName(it) to argb(all, it) }, generated)
        }
    }

    @Test
    fun theGeneratedTypeRoles_areTheTokenFiles() {
        val all = PinnedTokens.base()
        val roles = all.keys.filter { it.startsWith("type.") }.map { it.split('.')[1] }.toSet()
        assertEquals(roles.map { PinnedTokens.themeName(it) }.toSet(), TokenBase.types.keys)
        for (role in roles) {
            val type = TokenBase.types.getValue(PinnedTokens.themeName(role))
            var family = all.getValue("type.$role.family").value.jsonPrimitive.content
            if (family.startsWith("{")) family = all.getValue(family.trim('{', '}')).value.jsonPrimitive.content
            assertEquals("$role family", family, type.family)
            assertEquals("$role size", all.getValue("type.$role.size").value.jsonObject.getValue("value").jsonPrimitive.int, type.size)
            assertEquals("$role line height", all.getValue("type.$role.line-height").value.jsonObject.getValue("value").jsonPrimitive.int, type.lineHeight)
            assertEquals("$role weight", all.getValue("type.$role.weight").value.jsonPrimitive.int, type.weight)
        }
    }

    @Test
    fun theGeneratedSizes_areTheTokenFiles() {
        val all = PinnedTokens.base()
        val sizes =
            all.filter { (name, token) -> !name.startsWith("type.") && (token.type == "dimension" || token.type == "number") }
                .map { (name, _) ->
                    val value = PinnedTokens.resolve(all, name).value
                    PinnedTokens.themeName(name) to (if (value is JsonObject) value.getValue("value") else value).jsonPrimitive.double.toFloat()
                }.toMap()
        assertEquals(sizes, TokenBase.sizes)
    }

    // Spec 6, Theme: the app's own colors only; the scheme Material draws with comes from the tokens.
    @Test
    fun theColorScheme_isMadeOfTheTokens_inBothThemes() {
        for ((palette, argb) in listOf(TokenColors.light to TokenColors.lightArgb, TokenColors.dark to TokenColors.darkArgb)) {
            val scheme = atsColorScheme(palette, dark = palette === TokenColors.dark)
            fun color(name: String) = Color(argb.getValue(name)).toArgb()
            assertEquals(color("page"), scheme.background.toArgb())
            assertEquals(color("text"), scheme.onBackground.toArgb())
            assertEquals(color("page"), scheme.surface.toArgb())
            assertEquals(color("text"), scheme.onSurface.toArgb())
            assertEquals(color("card"), scheme.surfaceVariant.toArgb())
            assertEquals(color("textSecondary"), scheme.onSurfaceVariant.toArgb())
            assertEquals(color("gold"), scheme.primary.toArgb())
            assertEquals(color("onGold"), scheme.onPrimary.toArgb())
            assertEquals(color("buttonText"), scheme.secondary.toArgb())
            assertEquals(color("fieldLine"), scheme.outline.toArgb())
            assertEquals(color("divider"), scheme.outlineVariant.toArgb())
            assertEquals(color("error"), scheme.error.toArgb())
        }
    }
}
