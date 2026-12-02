package app.ghghorg.atsassets.ui.theme

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest

// 47 step 2 (CR9; spec C30; 47 decision 3; design/decisions.md D-11, D-12): the Asap files the app ships in res/font/ are
// the ones design/fonts/fonts.json records, byte for byte: each file's git blob is the index's `gitBlob`, so a font that
// changes in the design system (a raised pin) or in res/font/ alone turns this test red until both agree.
class FontFilesTest {
    private fun dir(): File {
        val path = System.getProperty("atsassets.fonts")
        assertNotNull("The build passes the design font folder (app/build.gradle.kts)", path)
        return File(path!!)
    }

    private val index by lazy {
        val file = File(dir(), "fonts.json")
        assertTrue("design/fonts/fonts.json exists", file.isFile)
        Json.parseToJsonElement(file.readText()).jsonObject
    }

    private val fonts by lazy { index.getValue("fonts").jsonArray.map { it.jsonObject } }

    // Unit tests run in the app module's folder.
    private val resources = File("src/main/res/font")

    private fun JsonObject.text(key: String) = getValue(key).jsonPrimitive.content

    @Test
    fun theIndex_listsTheEightFiles_ofD12() {
        assertEquals(8, fonts.size)
        assertEquals(setOf("Asap", "Asap Condensed"), fonts.map { it.text("family") }.toSet())
    }

    @Test
    fun everyIndexedFont_isInResFont_withTheIndexsGitBlob() {
        for (font in fonts) {
            val file = File(resources, font.text("resource") + ".ttf")
            assertTrue("${file.name} in res/font/", file.isFile)
            assertEquals(font.text("file"), font.text("gitBlob"), gitBlob(file.readBytes()))
        }
    }

    // 47 step 6 (spec C30): the pinned design system holds the font files themselves, under their original names; the
    // app's copies in res/font/ are the same bytes, so a raised pin that changes a font turns this red until res/font/
    // is copied again.
    @Test
    fun everyIndexedFont_isInThePinnedCopy_andEqualsResFont() {
        for (font in fonts) {
            val pinned = File(dir(), font.text("file"))
            assertTrue("${pinned.name} in design/fonts/", pinned.isFile)
            val shipped = File(resources, font.text("resource") + ".ttf")
            assertEquals(font.text("file"), font.text("gitBlob"), gitBlob(pinned.readBytes()))
            assertTrue("${shipped.name} equals ${pinned.name}", shipped.readBytes().contentEquals(pinned.readBytes()))
        }
    }

    @Test
    fun resFont_holdsOnlyTheIndexedFonts() {
        val shipped = resources.listFiles().orEmpty().map { it.name }.toSet()
        assertEquals(fonts.map { it.text("resource") + ".ttf" }.toSet(), shipped)
    }

    @Test
    fun asapsLicence_isKeptWithTheIndex() {
        val licence = File(dir(), "OFL-asap.txt")
        assertTrue("design/fonts/OFL-asap.txt exists", licence.isFile)
        val text = licence.readText()
        assertTrue("The Asap Project Authors", text.startsWith("Copyright 2018 The Asap Project Authors"))
        assertTrue("SIL OFL 1.1", "SIL OPEN FONT LICENSE Version 1.1" in text)
    }

    // The checks' own helper: a known blob, the empty file's, as git prints it (`git hash-object` of an empty file).
    @Test
    fun gitBlob_ofAnEmptyFile_isGits() {
        assertEquals("e69de29bb2d1d6434b8b29ae775ad8c2e48c5391", gitBlob(ByteArray(0)))
    }

    // git's blob id: SHA-1 of "blob <size>\0" followed by the bytes; a .ttf has no line-ending rule, so this is
    // what GitHub lists for the file (fonts.json, "copied").
    private fun gitBlob(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-1")
        digest.update("blob ${bytes.size}\u0000".toByteArray(Charsets.US_ASCII))
        digest.update(bytes)
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
