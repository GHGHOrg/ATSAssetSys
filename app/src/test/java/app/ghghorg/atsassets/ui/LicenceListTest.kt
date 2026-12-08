package app.ghghorg.atsassets.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.io.File

// 41 decision 1 (CR5, AC-70): About's list kept by hand, checked against module libraries from the release runtime
// classpath, which the build's runtimeLibraries task writes (app/build.gradle.kts). Non-module/file dependencies are
// excluded. A Dependabot update that adds a library turns this red.
class LicenceListTest {
    private fun runtimeLibraries(): Set<String> {
        val path = System.getProperty("atsassets.runtimeLibraries")
        assertNotNull("The build passes the runtime libraries' file (runtimeLibraries task)", path)
        return File(path!!).readLines().filter { it.isNotBlank() }.toSet()
    }

    private val listed = Licences.ALL.flatMap { it.groups }

    @Test
    fun everyGroupTheReleaseShips_isListed_andNoOther() {
        val runtime = runtimeLibraries().map { it.substringBefore(':') }.toSet()
        assertEquals("Shipped by the release, missing from About", emptySet<String>(), runtime - listed.toSet())
        assertEquals("Listed in About, not shipped by the release", emptySet<String>(), listed.toSet() - runtime)
    }

    @Test
    fun exactReleaseLibraries_matchTheReviewedAllowlist() {
        val stream = javaClass.getResourceAsStream("/ac38-allowed-release-libraries.txt")
        assertNotNull("The reviewed release library allowlist is present", stream)
        val allowed = stream!!.bufferedReader().use { it.readLines().filter { line -> line.isNotBlank() }.toSet() }
        assertEquals("Review every added, removed or changed release library", allowed, runtimeLibraries())
    }

    @Test
    fun eachGroup_isInOneRowOnly() {
        assertEquals(listed.size, listed.toSet().size)
    }

    @Test
    fun theRows_areInOrderByName_ignoringCase() {
        val names = Licences.ALL.map { it.name }
        assertEquals(names.sortedWith(String.CASE_INSENSITIVE_ORDER), names)
    }
}
