package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.core.Ctx
import io.github.ravisorathiya.artisan.core.Registry
import io.github.ravisorathiya.artisan.core.Row
import io.github.ravisorathiya.artisan.core.Tone
import io.github.ravisorathiya.artisan.core.Ui
import io.github.ravisorathiya.artisan.project.Project
import java.io.File

/*
 * make:network: :core:foundation:network, data from an API for every module (Retrofit + OkHttp + Gson + coroutines,
 * safeCall -> ApiResult, its R8 rules). make:app and make:ads write it too (More Apps fetches through it).
 */

internal fun registerNetwork() {
    Registry.add(
        "make:network", "make:network",
        "A :core:foundation:network module: one OkHttp client, Retrofit per base URL, safeCall { } -> ApiResult (retries, no internet, no crash), its R8 rules; wired into every Android module",
    ) { makeNetwork(it) }
}

/** True when [p] has the network module. */
internal fun hasNetwork(p: Project): Boolean = ModuleKind.NETWORK.existsIn(p)

private fun makeNetwork(ctx: Ctx) {
    val p = ctx.project
    if (ModuleKind.NETWORK.pathIn(p) != null) {
        Ui.say("${ModuleKind.NETWORK.defaultPath} is already here: bringing its code up to this artisan.", Tone.DIM)
        val r = refreshCoreCode(p, ModuleKind.NETWORK)
        Ui.table("make:network: update", listOf("File", "What"), r.map { (f, what) -> Row(listOf(f, what)) }, empty = "Nothing to update")
        refreshNetworkSkill(p)
        return
    }
    val common = ensureCommonModule(p)
    val p2 = Project.find(p.root) ?: p
    Ui.say("Fetching the latest versions (Retrofit, OkHttp, coroutines)...", Tone.DIM)
    val plan = planAnalyticsModule(p2, ModuleKind.NETWORK.defaultPath, kind = ModuleKind.NETWORK)
    applyAnalyticsModule(p2, plan)
    refreshNetworkSkill(p2)
    Ui.table(
        "make:network: ${plan.module}", listOf("File", "What"),
        common.map { Row(listOf(it, "created (isOnline)"), colors = listOf(null, Tone.OK)) } +
            plan.created.keys.map { Row(listOf(it, "created"), colors = listOf(null, Tone.OK)) } +
            plan.changed.keys.map { Row(listOf(it, "changed"), colors = listOf(null, Tone.WARN)) },
    )
    if (plan.wired.isNotEmpty()) Ui.say("  implementation(project(\"${plan.module}\")) added to ${plan.wired.joinToString(", ")}", Tone.OK)
    plan.notes.forEach { Ui.say("  $it", Tone.WARN) }
    Ui.say("Code in ${plan.pkg}: Network.api<MyApi>(baseUrl), safeCall { } -> ApiResult. How: ${plan.module.trimStart(':').replace(':', '/')}/README.md", Tone.OK)
    Ui.say("Still to do (once): Network.init(this) in Application.onCreate (make:ads' Ads.init does it already). Sync Gradle.", Tone.WARN)
    suggestPrompt("\"load ... from our API at https://...\"")
}

/** The workspace's network skill, added or updated. */
private fun refreshNetworkSkill(p: Project) {
    p.notes?.dir?.takeIf { File(it, "skill").isDirectory }?.let { ws ->
        val r = refreshAiTemplates(ws, listOf("skill/network.md", "skill/README.md"))
        (r.added + r.updated).forEach { Ui.say("  ${p.rel(it)}: ${if (it in r.added) "added" else "updated"} (the network skill for agents)", Tone.DIM) }
    }
}

internal const val OKHTTP = "com.squareup.okhttp3:okhttp"
private const val OKHTTP_ANDROID = "com.squareup.okhttp3:okhttp-android"

/** The app's compileSdk (a plain number in its build file), else make:app's. */
internal fun appCompileSdk(p: Project): Int = p.appModule?.buildFile?.readText()?.let { t ->
    Regex("""\bcompileSdk(?:Version)?\s*=?\s*(\d+)""").find(t)?.groupValues?.get(1)?.toIntOrNull()
} ?: APP_COMPILE_SDK

/**
 * The newest of [versions] (at most [top]) whose AAR needs no newer compileSdk than [sdk]: [minCompileSdk] reads
 * it (null = unknown, taken as fitting). Null when none of the newest few fits.
 */
internal fun newestFitting(versions: List<String>, top: String, sdk: Int, minCompileSdk: (String) -> Int?): String? =
    versions.filter { compareVersions(it, top) <= 0 }.sortedWith { a, b -> compareVersions(b, a) }.take(8)
        .firstOrNull { (minCompileSdk(it) ?: 0) <= sdk }

/** minCompileSdk in the AAR metadata of [lib] at [version] (Maven Central), or null when it can't be read. */
internal fun aarMinCompileSdk(lib: String, version: String): Int? = runCatching {
    val (group, name) = lib.split(':')
    val url = "https://repo1.maven.org/maven2/${group.replace('.', '/')}/$name/$version/$name-$version.aar"
    val c = (java.net.URI(url).toURL().openConnection() as java.net.HttpURLConnection).apply {
        connectTimeout = 5000; readTimeout = 10000; setRequestProperty("User-Agent", "kotlin-artisan")
    }
    java.util.zip.ZipInputStream(c.inputStream).use { zip ->
        generateSequence { zip.nextEntry }.firstOrNull { it.name.endsWith("aar-metadata.properties") } ?: return@use null
        Regex("""minCompileSdk=(\d+)""").find(zip.readBytes().decodeToString())?.groupValues?.get(1)?.toInt()
    }
}.getOrNull()

/**
 * The OkHttp version to add: the newest stable that builds against the app's compileSdk (OkHttp 5.5 needs 37). [latest]
 * null (offline, tests) = the fallback.
 */
internal fun okhttpVersion(p: Project, latest: String?): String {
    val fallback = CORE_FALLBACKS.getValue(OKHTTP)
    latest ?: return fallback
    val versions = fetchBody(mavenMetadata(OKHTTP_ANDROID))?.let { stableVersions(it) } ?: return fallback
    return newestFitting(versions, latest, appCompileSdk(p)) { aarMinCompileSdk(OKHTTP_ANDROID, it) } ?: fallback
}
