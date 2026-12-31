package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.core.Row
import io.github.ravisorathiya.artisan.core.Tone
import io.github.ravisorathiya.artisan.project.Project
import java.io.File

/*
 * Ad layouts in right-to-left languages. The app's own copies of the ad layouts (make:app) win over the module's and are never
 * replaced, so an app from before this gets the same lines edited in. The NativeAdView stays ltr: Google draws its "i" (AdChoices)
 * at its end, the top right, and that corner is kept free with a physical paddingRight.
 */

private const val HARD_LTR = "android:layoutDirection=\"ltr\""
internal const val ADS_DIRECTION = "android:layoutDirection=\"@integer/ads_direction\""
private const val AD_CHOICES_DP = 20

/** The layouts that follow the language: the natives, their shimmers and the More Apps twins. */
internal val DIRECTED_ADS_LAYOUTS: List<String> = listOf("small", "medium", "big", "full").flatMap { listOf("native_$it", "shimmer_native_$it", "more_apps_$it") } + "more_apps_banner"

private val TAG = Regex("""<[A-Za-z][^>]*>""")
private val WIDTH = Regex("""(\n[ \t]*)(android:layout_width=)""")

private fun directed(tag: String) = WIDTH.replaceFirst(tag, "$1$ADS_DIRECTION$1$2")

/** The layout [name] with today's lines, [xml] itself when it has them, or null when it's too different to edit safely. */
internal fun followDirection(name: String, xml: String): String? {
    if ("@integer/ads_direction" in xml) return xml
    val nl = if ("\r\n" in xml) "\r\n" else "\n"
    val x = xml.replace("\r\n", "\n")
    // comments keep their place, so the ranges fit x
    val tags = TAG.findAll(Regex("(?s)<!--.*?-->").replace(x) { " ".repeat(it.value.length) }).toList()
    val root = tags.firstOrNull()?.takeIf { HARD_LTR in it.value } ?: return null
    if (name.startsWith("more_apps")) return x.replaceRange(root.range, root.value.replace(HARD_LTR, ADS_DIRECTION)).replace("\n", nl)

    val card = tags.getOrNull(1)?.takeIf { it.value.startsWith("<LinearLayout") && !it.value.endsWith("/>") && WIDTH.containsMatchIn(it.value) && "tools:ignore" !in it.value } ?: return null
    if (!name.endsWith("small")) {
        val head = tags.getOrNull(2)?.takeIf { it.value.startsWith("<LinearLayout") && !it.value.endsWith("/>") && "adding" !in it.value && "tools:ignore" !in it.value } ?: return null
        val indent = Regex("""\n([ \t]*)android:""").find(head.value)?.groupValues?.get(1) ?: return null
        val kept = head.value.dropLast(1) + "\n${indent}android:paddingRight=\"${AD_CHOICES_DP}dp\"\n${indent}tools:ignore=\"RtlHardcoded\">"
        return x.replaceRange(head.range, kept).replaceRange(card.range, directed(card.value)).replace("\n", nl)
    }
    val padding = Regex("""\n([ \t]*)android:padding(Horizontal)?="(\d+)dp"""").findAll(card.value).toList().singleOrNull() ?: return null
    if (Regex("android:padding(Left|Right|Start|End)=").containsMatchIn(card.value)) return null
    val (indent, horizontal, dp) = padding.destructured
    val sides = "\n${indent}android:paddingLeft=\"${dp}dp\"\n${indent}android:paddingRight=\"${dp.toInt() + AD_CHOICES_DP}dp\"" +
        if (horizontal.isEmpty()) "\n${indent}android:paddingVertical=\"${dp}dp\"" else ""
    val edited = directed(card.value.replaceRange(padding.range, sides)).dropLast(1) + "\n${indent}tools:ignore=\"RtlHardcoded\">"
    var rest = x.substring(card.range.last + 1)
    if (name.startsWith("native")) {
        // the space for the "i" was the button's own margin
        val margin = Regex("""\n[ \t]*android:layout_marginEnd="${AD_CHOICES_DP}dp"""").findAll(rest).toList().singleOrNull() ?: return null
        rest = rest.removeRange(margin.range)
    }
    return (x.substring(0, card.range.first) + edited + rest).replace("\n", nl)
}

/**
 * make:app wrote its More Apps cards with a FrameLayout root until 0.30.0, but the ads module's binding casts the root to a LinearLayout:
 * a crash when a card takes a native's place. [xml] with the right root, or itself. (The banner always had the right one.)
 */
private fun fixMoreAppsRoot(name: String, xml: String): String {
    if (!name.startsWith("more_apps_") || name == "more_apps_banner") return xml
    val root = TAG.find(Regex("(?s)<!--.*?-->").replace(xml) { " ".repeat(it.value.length) })?.takeIf { it.value.startsWith("<FrameLayout") } ?: return xml
    val end = xml.lastIndexOf("</FrameLayout>")
    if (end < 0 || xml.substring(end + "</FrameLayout>".length).isNotBlank()) return xml
    val nl = if ("\r\n" in xml) "\r\n" else "\n"
    val vertical = root.value.replaceFirst("<FrameLayout", "<LinearLayout").let { t ->
        if ("android:orientation" in t) t else if ("tools:viewBindingIgnore" in t) t.replace("tools:viewBindingIgnore", "android:orientation=\"vertical\"$nl    tools:viewBindingIgnore")
        else t.dropLast(1) + "$nl    android:orientation=\"vertical\">"
    }
    return (xml.substring(0, end) + "</LinearLayout>" + xml.substring(end + "</FrameLayout>".length)).replaceRange(root.range, vertical)
}

/** What the ads module's binding needs from an app's More Apps card: its root, and in MEDIUM the image the design leaves out. */
internal fun fixMoreApps(name: String, xml: String): String {
    val x = fixMoreAppsRoot(name, xml)
    if (name != "more_apps_medium" || "@+id/ads_more_image" in x) return x
    val button = Regex("""(?m)^([ \t]*)<\w[\w.]*\s+android:id="@\+id/ads_more_install"""").find(x) ?: return x
    val nl = if ("\r\n" in x) "\r\n" else "\n"
    val i = button.groupValues[1]
    val image = listOf(
        "$i<!-- the module's MoreAppsMediumBinding requires ads_more_image; the 130dp design shows no image -->", "$i<ImageView",
        "$i    android:id=\"@+id/ads_more_image\"", "$i    android:layout_width=\"match_parent\"", "$i    android:layout_height=\"0dp\"",
        "$i    android:contentDescription=\"@null\"", "$i    android:visibility=\"gone\" />", "", "",
    )
    return x.replaceRange(button.range.first, button.range.first, image.joinToString(nl))
}

/** Edits the app's copies of the ad layouts. The module in [moduleRes] has the direction already. Returns the rows and the notes. */
internal fun directAppAdLayouts(p: Project, moduleRes: File): Pair<List<Row>, List<String>> {
    val rows = mutableListOf<Row>()
    val left = mutableListOf<String>()
    val app = p.appModule?.let { File(it.dir, "src/main/res") }
    for (name in DIRECTED_ADS_LAYOUTS) {
        app?.let { File(it, "layout/$name.xml") }?.takeIf { it.isFile }?.let { f ->
            val before = f.readText()
            val fixed = fixMoreApps(name, before)
            val after = followDirection(name, fixed)
            if (after == null && HARD_LTR in before) left += p.rel(f)
            val done = listOfNotNull("fixed: it crashed when a More Apps card showed".takeIf { fixed != before }, "follows right-to-left languages now".takeIf { after != null && after != fixed })
            if (done.isNotEmpty()) { f.writeText(after ?: fixed); rows += Row(listOf(p.rel(f), done.joinToString("; ")), colors = listOf(null, Tone.WARN)) }
        }
        // a layout restyled in the module itself is kept too
        File(moduleRes, "layout/$name.xml").takeIf { it.isFile && HARD_LTR in it.readText() && "@integer/ads_direction" !in it.readText() }?.let { left += p.rel(it) }
    }
    val notes = if (left.isEmpty()) emptyList() else listOf(
        "Still left-to-right in Arabic and Urdu, because you restyled them: ${left.joinToString(", ")}. In a native or shimmer layout put $ADS_DIRECTION on the first view inside the root (the root stays ltr) " +
            "and keep ${AD_CHOICES_DP}dp free at the right with paddingRight, for Google's \"i\". In a more_apps layout put it on the root.",
    )
    val manifest = p.appModule?.let { File(it.dir, "src/main/AndroidManifest.xml") }?.takeIf { it.isFile }?.readText()
    val off = manifest != null && applicationAttr(manifest, "android:supportsRtl") != "true"
    return rows to notes + listOfNotNull("The app manifest has no android:supportsRtl=\"true\" on <application>, so nothing mirrors in Arabic and Urdu, ads or screens. Add it.".takeIf { off })
}
