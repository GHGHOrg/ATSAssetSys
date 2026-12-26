plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room3)
}

// No price source key is built into the app (30 decision 0): the key is entered in Settings and kept in the encrypted
// database. The build reads no key, so every build, CI's included, is the same app.
android {
    namespace = "app.ghghorg.atsassets"
    compileSdk {
        version =
            release(37) {
                minorApiLevel = 1
            }
    }

    defaultConfig {
        applicationId = "app.ghghorg.atsassets"
        minSdk = 33
        targetSdk = 37
        // 38a decisions 2 and 2d: MAJOR.MINOR.PATCH; the first release (38c) is 0.38.0, the first productive one (40)
        // 1.0.0. versionCode rises with every build that is installed. 2.0.0 (51, CR13): MAJOR, for the milestone (net
        // worth over time) and for the backup format raised to 2, which a 1.x release cannot read (CLAUDE.md section 4).
        // 2.1.0 (52, CR14): MINOR, for a new feature (the holdings sort) and a database schema change the app migrates
        // (17 to 18); the backup format stays 2. 2.2.0 (53, CR15): MINOR, for a change of style only (the status icons'
        // colors and the error bronze).
        versionCode = 62
        versionName = "2.2.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // 36 decision 1: after how many minutes a backup is due; 0 means spec section 9's 7 days (core's BackupReminder).
        // The release build, your daily app, keeps 0 (BackupDueReleaseTest, run in CI; 38a decision 1).
        buildConfigField("long", "BACKUP_DUE_AFTER_MINUTES", "0L")
    }

    buildTypes {
        release {
            // R8 on the libraries only, not the app's own code (open item 3). 38b decision 5a: Kotlin's part classes
            // keep their names (src/main/keepRules/rules.keep), after R8 moved one away from its package-private parent
            // and the release crashed at start (open item 72).
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
        // AC-65 (CR4, 38a): the debug build is the development app, "ATS Dev" (app/src/debug), under its own id next
        // to your app, with test data only. It replaces the check build ("ATS Check", 34 and 36) and keeps its
        // 10 minutes for the backup reminder (BackupDueDebugTest).
        debug {
            applicationIdSuffix = ".debug"
            // 38a decision 2a: the development app shows x.y.z-dev.n, n its versionCode (2.0.0-dev.60).
            versionNameSuffix = "-dev.${defaultConfig.versionCode}"
            buildConfigField("long", "BACKUP_DUE_AFTER_MINUTES", "10L")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        // 36 decision 1: for BACKUP_DUE_AFTER_MINUTES.
        buildConfig = true
    }
    // 41 step 5 (AC-71, plan/release.md section 3): the schemas Room writes are the screen tests' assets, so
    // MigrationFrom14Test builds 1.0.0's database from 14.json.
    sourceSets {
        getByName("androidTest").assets.directories.add("$projectDir/schemas")
    }
}

room3 {
    schemaDirectory("$projectDir/schemas")
}

// 41 decision 1 (CR5, AC-70): the release build's runtime libraries, written for LicenceListTest, which compares their
// groups with About's list (ui/Licences.kt) and exact coordinates with the AC-38 allowlist. Platforms ship no code and
// are left out; the app's own modules are not external libraries.
abstract class RuntimeLibraries : DefaultTask() {
    @get:Input
    abstract val coordinates: SetProperty<String>

    @get:OutputFile
    abstract val output: RegularFileProperty

    @TaskAction
    fun write() {
        output.get().asFile.writeText(coordinates.get().sorted().joinToString("\n", postfix = "\n"))
    }
}

object RuntimeLibraryCoordinates {
    private val PLATFORMS = setOf("platform", "enforced-platform")

    fun of(root: ResolvedComponentResult): Set<String> {
        val seen = mutableSetOf<ComponentIdentifier>()
        val coordinates = sortedSetOf<String>()
        val pending = ArrayDeque(listOf(root))
        while (pending.isNotEmpty()) {
            val component = pending.removeFirst()
            if (!seen.add(component.id)) continue
            val id = component.id
            if (id is ModuleComponentIdentifier && !isPlatform(component)) {
                coordinates.add("${id.group}:${id.module}:${id.version}")
            }
            component.dependencies.filterIsInstance<ResolvedDependencyResult>().forEach { pending.add(it.selected) }
        }
        return coordinates
    }

    private fun isPlatform(component: ResolvedComponentResult): Boolean =
        component.variants.any { variant ->
            val category = variant.attributes.keySet().firstOrNull { it.name == "org.gradle.category" }
            category != null && variant.attributes.getAttribute(category).toString() in PLATFORMS
        }
}

class RuntimeLibrariesArgument(
    @get:Internal val file: Provider<RegularFile>,
) : CommandLineArgumentProvider {
    override fun asArguments(): List<String> = listOf("-Datsassets.runtimeLibraries=${file.get().asFile.absolutePath}")
}

val runtimeLibraries =
    tasks.register<RuntimeLibraries>("runtimeLibraries") {
        coordinates.set(
            configurations.named("releaseRuntimeClasspath").flatMap { classpath ->
                classpath.incoming.resolutionResult.rootComponent
                    .map { root -> RuntimeLibraryCoordinates.of(root) }
            },
        )
        output.set(layout.buildDirectory.file("licences/runtime-libraries.txt"))
    }

// 44a step 3 (CR7, spec K9, AC-61 (e)): the design token files in design/tokens/ are the source of the theme; the unit
// tests read them from there, and a change to them runs the tests again. Since 47 (CR9, spec C30) design/ is the pinned,
// read-only copy of GHGHOrg/corporate-design-system (design/PIN.json); a change starts there.
// 47 step 2 (CR9): the font index in design/fonts/ as well, for FontFilesTest.
class DesignTokensArgument(
    @get:Internal val dir: File,
    @get:Internal val icons: File,
    @get:Internal val fonts: File,
) : CommandLineArgumentProvider {
    override fun asArguments(): List<String> =
        listOf(
            "-Datsassets.tokens=${dir.absolutePath}",
            "-Datsassets.icons=${icons.absolutePath}",
            "-Datsassets.fonts=${fonts.absolutePath}",
        )
}

val designTokens: File = rootProject.file("design/tokens")
val designIcons: File = rootProject.file("design/icons")
val designFonts: File = rootProject.file("design/fonts")

// 44a step 4 (spec K9): the theme is built from the token files by DesignTokensKotlin, in buildSrc/ since 53 step 3 (CR15).
val designTokensKotlin =
    tasks.register<DesignTokensKotlin>("designTokensKotlin") {
        tokens.set(designTokens)
        output.set(layout.buildDirectory.dir("generated/designTokens"))
    }

androidComponents {
    onVariants { variant ->
        variant.sources.kotlin?.addGeneratedSourceDirectory(designTokensKotlin, DesignTokensKotlin::output)
    }
}

tasks.withType<Test>().configureEach {
    val librariesFile = runtimeLibraries.flatMap { it.output }
    inputs.file(librariesFile).withPropertyName("runtimeLibraries").withPathSensitivity(PathSensitivity.NONE)
    jvmArgumentProviders.add(RuntimeLibrariesArgument(librariesFile))
    inputs.files(fileTree(designTokens)).withPropertyName("designTokens").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.files(fileTree(designIcons)).withPropertyName("designIcons").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.files(fileTree(designFonts)).withPropertyName("designFonts").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.files(fileTree("src/main/res/font")).withPropertyName("fontResources").withPathSensitivity(PathSensitivity.RELATIVE)
    jvmArgumentProviders.add(DesignTokensArgument(designTokens, designIcons, designFonts))
}

dependencies {
    implementation(project(":core"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.room3.runtime)
    ksp(libs.androidx.room3.compiler)
    implementation(libs.sqlcipher.android) {
        artifact {
            name = "sqlcipher-android"
            type = "aar"
        }
    }
    implementation(libs.androidx.sqlite)
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(testFixtures(project(":core")))
    // 41 step 5 (your A, 2026-11-24): Room's MigrationTestHelper, a second check of the migration from 14 beside
    // MigrationFrom14Test's file built by hand; screen tests only, not in the app.
    androidTestImplementation(libs.androidx.room3.testing)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
