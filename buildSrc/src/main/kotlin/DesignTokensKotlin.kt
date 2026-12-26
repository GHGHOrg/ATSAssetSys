import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

// 44a step 4 (spec K9, design/decisions.md D-22; 44a decision 6): the theme is built from the token files. This task reads
// design/tokens/*.tokens.json (W3C design tokens, DTCG 2025.10) and writes DesignTokens.kt into the build folder before the
// app compiles; the theme (ui/theme/) uses it, so a token change reaches the app with no Kotlin edit. ThemeTokensTest
// compares the generated values with the files.
abstract class DesignTokensKotlin : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val tokens: DirectoryProperty

    @get:OutputDirectory
    abstract val output: DirectoryProperty

    @TaskAction
    fun write() {
        val light = TokenFile.read(tokens.file("color.light.tokens.json").get().asFile)
        val dark = TokenFile.read(tokens.file("color.dark.tokens.json").get().asFile)
        val base = TokenFile.read(tokens.file("base.tokens.json").get().asFile)
        val dir = output.get().asFile.resolve("app/ghghorg/atsassets/ui/theme")
        dir.deleteRecursively()
        dir.mkdirs()
        dir.resolve("DesignTokens.kt").writeText(TokenFile.kotlin(light, dark, base))
    }
}
