plugins {
    kotlin("jvm") version "2.4.21"
    kotlin("plugin.serialization") version "2.4.21"
    application
}

group = "io.github.ravisorathiya"
version = "0.30.0"

repositories {
    mavenCentral()
}

dependencies {
    implementation("com.github.ajalt.mordant:mordant:3.0.2")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.11.0")
    testImplementation(kotlin("test"))
}

// Bytecode for Java 17+ (what Android Studio ships), built with whatever JDK runs Gradle.
java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}
kotlin {
    compilerOptions { jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17 }
}

application {
    applicationName = "kotlin-artisan"
    mainClass = "io.github.ravisorathiya.artisan.MainKt"
    // the terminal library loads native code: Java 24 and up warn about it on every command
    applicationDefaultJvmArgs = listOf("--enable-native-access=ALL-UNNAMED")
}

// A second launcher named `artisan`, next to `kotlin-artisan`, in bin/.
val artisanScripts = tasks.register<CreateStartScripts>("artisanStartScripts") {
    applicationName = "artisan"
    mainClass = application.mainClass
    outputDir = layout.buildDirectory.dir("artisan-scripts").get().asFile
    classpath = tasks.startScripts.get().classpath
    defaultJvmOpts = listOf("--enable-native-access=ALL-UNNAMED")
}
distributions.main {
    contents {
        from(artisanScripts) { into("bin") }
        from("LICENSE", "README.md")
        // PowerShell 7 predictor (C#), when built first: dotnet publish predictor -c Release -o predictor/bin/Release/publish
        from("predictor/bin/Release/publish") {
            include("ArtisanPredictor.dll")
            into("predictor")
        }
    }
}

tasks.jar {
    // -PreportedVersion=x.y.z builds a copy that thinks it is x.y.z (used to test self:update locally).
    manifest { attributes("Implementation-Version" to (findProperty("reportedVersion") ?: project.version)) }
}

tasks.test {
    useJUnitPlatform()
    // the docs tests read these: a change there runs the tests again
    inputs.files(fileTree("docs"), fileTree("ai/src/main/java/ai") { include("**/*.md") }, "README.md", "CHANGELOG.md", "CLAUDE.md")
    // each test class works in its own temp folder, so classes run side by side
    maxParallelForks = (Runtime.getRuntime().availableProcessors() / 3).coerceIn(1, 4)
}

// The docs' generated parts and new pages (src/test/.../DocsTables.kt; not shipped).
fun docsTask(name: String, about: String, vararg words: String) = tasks.register<JavaExec>(name) {
    group = "documentation"
    description = about
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass = "io.github.ravisorathiya.artisan.DocsTablesKt"
    workingDir = projectDir
    args(name, *words)
}
docsTask("docs", "Writes the command tables in README.md and docs/ from the Registry.")
docsTask(
    "newPage", "A new docs page: -Ppage=basics/camera -Ptitle=\"Camera\" [-Pkind=module|recipe|concept]",
    findProperty("page")?.toString().orEmpty(), findProperty("title")?.toString().orEmpty(), findProperty("kind")?.toString() ?: "module",
)
