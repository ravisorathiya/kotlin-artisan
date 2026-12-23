package io.github.ravisorathiya.artisan

import io.github.ravisorathiya.artisan.commands.FeatureFlag
import io.github.ravisorathiya.artisan.commands.addMissingSwitches
import io.github.ravisorathiya.artisan.commands.configSwitches
import io.github.ravisorathiya.artisan.commands.configTemplate
import io.github.ravisorathiya.artisan.commands.templateText
import io.github.ravisorathiya.artisan.commands.featureFlags
import io.github.ravisorathiya.artisan.commands.flagsXml
import io.github.ravisorathiya.artisan.commands.parseFlagsXml
import io.github.ravisorathiya.artisan.commands.releaseIssues
import io.github.ravisorathiya.artisan.commands.remoteConfigJson
import io.github.ravisorathiya.artisan.commands.resolveConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FlagsTest {
    private val features = """
        package com.x.config

        object FeaturesConfig {
            // 🧪 e.g. val NEW_EDITOR by flag(false)
            val NEW_EDITOR by flag(false)
            val SHARE_SHEET by flag(true)
            val PAYWALL_V2 by flag(default = false, key = "paywall_two")
            // val OLD_THING by flag(true)
        }
    """.trimIndent()

    @Test
    fun `features kt flags are read with their keys, comments skipped`() {
        assertEquals(
            listOf(FeatureFlag("NEW_EDITOR", "new_editor", false), FeatureFlag("SHARE_SHEET", "share_sheet", true), FeatureFlag("PAYWALL_V2", "paywall_two", false)),
            featureFlags(features),
        )
        assertEquals(emptyList(), featureFlags(configTemplate("features.kt", "com.x")), "the template has examples only")
    }

    @Test
    fun `config show lists each flag with its key`() {
        val rows = configSwitches(features, resolveConfig(listOf(features)))
        assertEquals(listOf("NEW_EDITOR", "SHARE_SHEET", "PAYWALL_V2"), rows.map { it.name })
        assertEquals(listOf("off", "on", "off"), rows.map { it.value })
        assertEquals("flag, Remote Config key paywall_two", rows[2].note)
    }

    @Test
    fun `the phone file round trips as SharedPreferences writes it`() {
        val xml = flagsXml(mapOf("share_sheet" to false, "new_editor" to true))
        assertTrue("<boolean name=\"new_editor\" value=\"true\" />" in xml && xml.startsWith("<?xml"), xml)
        assertEquals(mapOf("new_editor" to true, "share_sheet" to false), parseFlagsXml(xml))
        assertEquals(emptyMap(), parseFlagsXml(flagsXml(emptyMap())))
    }

    @Test
    fun `remote config json carries the flags as booleans`() {
        val ads = "object AdsConstant {\n    var googleBanner by remote(\"yes\")\n}\n"
        val json = remoteConfigJson(ads, "", emptyMap(), featureFlags(features)).json
        assertTrue("\"googleBanner\"" in json && "\"new_editor\": {\n      \"defaultValue\": { \"value\": \"false\" },\n      \"valueType\": \"BOOLEAN\"" in json, json)
        assertTrue("\"share_sheet\"" in json && "\"paywall_two\"" in json && "OLD_THING" !in json.uppercase(), json)
    }

    @Test
    fun `ads off is flagged before a release, and the templates have the master switch`() {
        assertEquals("release: ads are off (set true)", releaseIssues(mapOf("AdsConfig.ADS_ENABLED" to "false"))["AdsConfig.ADS_ENABLED"])
        assertTrue(releaseIssues(mapOf("AdsConfig.ADS_ENABLED" to "true")).isEmpty())
        assertTrue("const val ADS_ENABLED = true" in configTemplate("ads.kt", "com.x"))
        val ads = templateText("ads/Ads.kt.stub")
        assertTrue("AdsConfig.ADS_ENABLED && try" in ads && "if (!AdsConfig.ADS_ENABLED) return onDone(false)" in ads, "every ad and the consent form follow it")
        val gradle = templateText("analytics/debug_config.gradle.stub")
        assertTrue("AdsConfig.ADS_ENABLED\"] == \"false\"" in gradle && "by\\s+flag\\(" in gradle, "the release guard and the export know both")
        assertTrue("Flags.init(app)" in templateText("analytics/Analytics.kt.stub"))
    }

    @Test
    fun `an older ads kt gets the master switch with what it does`() {
        val tpl = configTemplate("ads.kt", "com.x")
        val old = tpl.replace(Regex("""(?s)    // region 🔌 Master switch.*?// endregion\n\n"""), "").replace("APP_ID_LIVE = \"\"", "APP_ID_LIVE = \"ca-app-pub-1~2\"")
        assertTrue("const val ADS_ENABLED" !in old)
        val up = addMissingSwitches(old, tpl)!!
        assertTrue("    // 🔌 false = no ads anywhere" in up && "    const val ADS_ENABLED = true\n" in up, up)
        assertTrue("APP_ID_LIVE = \"ca-app-pub-1~2\"" in up, "the person's values stay")
        assertTrue(up.indexOf("// 🔌 false") < up.indexOf("const val ADS_ENABLED"))
    }
}
