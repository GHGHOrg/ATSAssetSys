// 53 step 3 (CR15): code the build runs, never in the app: the design token generator (TokenFile.kt). Its tests:
// .\gradlew.bat :buildSrc:test
plugins {
    `kotlin-dsl`
}

dependencies {
    implementation(localGroovy())
    testImplementation(libs.junit)
}
