package io.github.ravisorathiya.artisan

import io.github.ravisorathiya.artisan.commands.moveInterWaitSwitches
import io.github.ravisorathiya.artisan.commands.remoteConfigJson
import io.github.ravisorathiya.artisan.commands.resolveConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RemoteConfigJsonTest {
    private fun stub(name: String) = assertNotNull(javaClass.getResource("/templates/analytics/$name.stub")).readText().replace("\r\n", "\n")
    private fun config(name: String) = assertNotNull(javaClass.getResource("/templates/config/$name.stub")).readText().replace("\r\n", "\n")

    /** key -> (value, valueType) from the json, in order. */
    private fun params(json: String): List<Triple<String, String, String>> =
        Regex(""""(\w+)": \{\n\s+"defaultValue": \{ "value": "((?:[^"\\]|\\.)*)" \},\n\s+"valueType": "(\w+)"""")
            .findAll(json).map { Triple(it.groupValues[1], it.groupValues[2], it.groupValues[3]) }.toList()

    @Test
    fun `the template AdsConstant exports every key with its test default`() {
        val constant = stub("AdsConstant.kt")
        val out = remoteConfigJson(constant, stub("TestAdIds.kt"), resolveConfig(listOf(config("app.kt"), config("ads.kt"))))
        assertEquals(emptyList(), out.skipped)
        val p = params(out.json).associate { it.first to (it.second to it.third) }
        val declared = Regex("""\bva[rl]\s+(\w+)\s+by\s+remote""").findAll(constant).map { it.groupValues[1] }.toList()
        assertEquals(declared, params(out.json).map { it.first }, "every key, in order")
        assertTrue(p.keys.none { it.startsWith("interWait") }, "the wait loader is a local switch")
        assertEquals("yes" to "STRING", p["showSplashAppOpenAd"])
        assertEquals("3000" to "NUMBER", p["googleInterCountDownTimer"])
        assertEquals("/21775744923/example/app-open" to "STRING", p["splashAppOpenAd"], "NEXT_GEN test id")
        assertEquals("http://68.183.94.44/moreapps/api/" to "STRING", p["moreAppUrl"])
        assertTrue(out.json.startsWith("{\n  \"parameters\": {\n") && out.json.endsWith("  }\n}\n"))
    }

    @Test
    fun `test or live by LIVE_ADS, an empty live id falls back to test`() {
        val constant = """
            object AdsConstant {
                var a by remoteAdUnit(
                    test = TestAdIds.native,
                    live = "ca-app-pub-1/2"
                )   // a comment, (with parens)
                var b by remoteAdUnit(test = TestAdIds.native, live = "")
                var c by remoteString("x, y", legacyKeys = listOf("old"))
                var d by remoteBoolean(true)
                var e by remoteLong(defaultValue = 10_000L, invalidFallback = 5L)
                // var f by remoteString("commented out")
                var g by remote(someCall()) { raw, current -> current }
            }
        """.trimIndent()
        val ids = stub("TestAdIds.kt")
        val test = remoteConfigJson(constant, ids, mapOf("AppConfig.LIVE_ADS" to "false", "AdsConfig.TEST_IDS" to "TestAdIdsEnum.ADMOB"))
        val t = params(test.json).associate { it.first to it.second }
        assertEquals("ca-app-pub-3940256099942544/2247696110", t["a"], "ADMOB test set")
        assertEquals("x, y", t["c"])
        assertEquals("true", t["d"])
        assertEquals("10000", t["e"])
        assertTrue("f" !in t)
        assertEquals(listOf("g"), test.skipped)

        val live = params(remoteConfigJson(constant, ids, mapOf("AppConfig.LIVE_ADS" to "true")).json).associate { it.first to it.second }
        assertEquals("ca-app-pub-1/2", live["a"])
        assertEquals("/21775744923/example/native", live["b"], "no live id: the test one")
    }

    @Test
    fun `the wait loader moves from AdsConstant to AppSwitches with its values`() {
        val switches = """
            object AppSwitches {
                const val ENABLE_LIVE_AD = false
                val TEST_AD_IDS = TestAdIdsEnum.NEXT_GEN
            }
        """.trimIndent() + "\n"
        val constant = """
            object AdsConstant {
                var googleInterCountDownTimer by remoteLong(defaultValue = 3000L, invalidFallback = 10_000L)
                var interWaitLoader by remoteBoolean(true)    // ⏳ on
                var interWaitMillis by remoteLong(
                    defaultValue = 1500L,
                    invalidFallback = 1000L
                )    // ⏳ how long
            }
        """.trimIndent() + "\n"
        val (s, c) = moveInterWaitSwitches(switches, constant)
        assertTrue("const val INTER_WAIT_LOADER = true" in assertNotNull(s), s)
        assertTrue("const val INTER_WAIT_MILLIS = 1500L" in s, s)
        assertTrue(s.indexOf("TEST_AD_IDS") < s.indexOf("INTER_WAIT_LOADER"))
        assertNotNull(c)
        assertTrue("interWait" !in c && "googleInterCountDownTimer" in c && c.trimEnd().endsWith("}"), c)
        assertEquals(null to null, moveInterWaitSwitches(s, c), "a second run changes nothing")
    }
}
