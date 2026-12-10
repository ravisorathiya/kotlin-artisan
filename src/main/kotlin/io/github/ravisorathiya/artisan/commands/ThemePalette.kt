package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.core.CliError
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/*
 * make:app's colour step: one primary colour in, the theme module's whole palette out (app_colors.xml). The brand
 * (primary, accent and what sits on them) is ONE value for light and dark: the app looks like itself in both. Only the
 * containers, surfaces and text change per mode (the reference app's zinc). Every screen reads them through ?attr/app*.
 */

/** A make:app colour choice: [primary] is the brand colour (both modes), [accent] a second colour for highlights. */
internal data class ThemeSeed(val name: String, val primary: Int, val accent: Int)

/**
 * The 12 presets make:app offers, Red first (the reference app's own). Vibrant, and still readable on both
 * backgrounds (#FAFAFA and #09090B), since the same primary serves light and dark; each with an accent that suits it.
 */
internal val THEME_PRESETS = listOf(
    ThemeSeed("Red", 0xD32F2F, 0xFFC94D),
    ThemeSeed("Pink", 0xE91E63, 0xFFC94D),
    ThemeSeed("Purple", 0xAB47BC, 0xFFD54F),
    ThemeSeed("Indigo", 0x5C6BC0, 0xFFCA28),
    ThemeSeed("Blue", 0x1E88E5, 0xFFB300),
    ThemeSeed("Sky", 0x0288D1, 0xFFD54F),
    ThemeSeed("Teal", 0x00897B, 0xFF8A65),
    ThemeSeed("Green", 0x43A047, 0xFFD54F),
    ThemeSeed("Lime", 0x689F38, 0x7E57C2),
    ThemeSeed("Amber", 0xF57C00, 0x26A69A),
    ThemeSeed("Orange", 0xF4511E, 0xFFD54F),
    ThemeSeed("Brown", 0x8D6E63, 0xFFB74D),
)

/** The accent a custom colour gets (the reference app's amber). */
private const val DEFAULT_ACCENT = 0xFFC94D

/** `#RRGGBB` or `RRGGBB` (any case) as a colour; null when it isn't one. */
internal fun parseHexColor(text: String): Int? {
    val hex = text.trim().removePrefix("#")
    if (!Regex("[0-9a-fA-F]{6}").matches(hex)) return null
    return hex.toInt(16)
}

/**
 * The seed for [choice]: a preset's name (any case) or a hex colour (`#RRGGBB`). A custom colour keeps the default
 * accent. Throws [CliError] when it's neither.
 */
internal fun themeSeed(choice: String): ThemeSeed {
    THEME_PRESETS.firstOrNull { it.name.equals(choice.trim(), ignoreCase = true) }?.let { return it }
    val rgb = parseHexColor(choice)
        ?: throw CliError("\"$choice\" is not a colour: use one of ${THEME_PRESETS.joinToString(", ") { it.name }} or #RRGGBB.")
    return ThemeSeed("Custom", rgb, DEFAULT_ACCENT)
}

/** `#RRGGBB` of [rgb], upper case. */
internal fun hexOf(rgb: Int): String = "#%06X".format(rgb and 0xFFFFFF)

/** The brand roles, name to `#AARRGGBB`: primary / accent and their on-colours (both modes), the containers per mode. */
internal fun brandColors(seed: ThemeSeed): LinkedHashMap<String, String> {
    // the reference app's red, exactly as it ships
    if (seed.primary == 0xD32F2F && seed.accent == 0xFFC94D) return linkedMapOf(
        "primary" to "#FFD32F2F", "on_primary" to "#FFFFFFFF", "accent" to "#FFFFC94D", "on_accent" to "#FF402D00",
        "light_primary_container" to "#FFFFDAD5", "light_on_primary_container" to "#FF410002",
        "dark_primary_container" to "#FF93000A", "dark_on_primary_container" to "#FFFFDAD6",
    )
    val (h, s, _) = hsl(seed.primary)
    val (ah, asat, _) = hsl(seed.accent)
    fun tone(l: Double, sat: Double = s) = argb(rgbOf(h, sat, l))
    return linkedMapOf(
        "primary" to argb(seed.primary),
        "on_primary" to argb(onColor(seed.primary)),
        "accent" to argb(seed.accent),
        "on_accent" to argb(rgbOf(ah, asat, 0.13)),
        "light_primary_container" to tone(0.90, min(s, 0.85)),
        "light_on_primary_container" to tone(0.12),
        "dark_primary_container" to tone(0.30),
        "dark_on_primary_container" to tone(0.90, min(s, 0.85)),
    )
}

/** The theme module's app_colors.xml for [seed]: the brand (both modes), then each mode's containers and neutrals. */
internal fun appColorsXml(seed: ThemeSeed): String {
    val brand = brandColors(seed)
    fun line(name: String, value: String) = "    <color name=\"$name\">$value</color>\n"
    return buildString {
        append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<resources>\n")
        append("    <!-- The palette behind the ?attr/app* scheme. Use these only in themes.xml, never in layouts.\n")
        append("         Brand colours (primary, accent) are the same vibrant values in light and dark; only surfaces,\n")
        append("         text and containers change per mode (artisan make:app, ${seed.name} ${hexOf(seed.primary)}). -->\n\n")
        append("    <!-- brand: both modes -->\n")
        listOf("primary", "on_primary", "accent", "on_accent").forEach { append(line(it, brand.getValue(it))) }
        append("\n    <!-- light -->\n")
        append(line("light_primary_container", brand.getValue("light_primary_container")))
        append(line("light_on_primary_container", brand.getValue("light_on_primary_container")))
        NEUTRALS_LIGHT.forEach { (n, v) -> append(line("light_$n", v)) }
        append("\n    <!-- dark -->\n")
        append(line("dark_primary_container", brand.getValue("dark_primary_container")))
        append(line("dark_on_primary_container", brand.getValue("dark_on_primary_container")))
        NEUTRALS_DARK.forEach { (n, v) -> append(line("dark_$n", v)) }
        append("\n    <!-- over pictures: both modes -->\n")
        append(line("on_image", "#FFFFFFFF"))
        append(line("scrim", "#99000000"))
        append("</resources>\n")
    }
}

private val NEUTRALS_LIGHT = listOf(
    "background" to "#FFFAFAFA", "card" to "#FFF4F4F5", "ad_card" to "#FFE9E9EC", "card_high" to "#FFE4E4E7",
    "card_highest" to "#FFD4D4D8", "text_primary" to "#FF18181B", "text_secondary" to "#FF52525B",
    "icon_tint" to "#FF18181B", "outline" to "#FFA1A1AA", "divider" to "#FFE4E4E7",
)
private val NEUTRALS_DARK = listOf(
    "background" to "#FF09090B", "card" to "#FF18181B", "ad_card" to "#FF18181B", "card_high" to "#FF27272A",
    "card_highest" to "#FF3F3F46", "text_primary" to "#FFFAFAFA", "text_secondary" to "#FFA1A1AA",
    "icon_tint" to "#FFFAFAFA", "outline" to "#FF71717A", "divider" to "#FF3F3F46",
)

/** WCAG contrast ratio of two colours (1..21). */
internal fun contrast(a: Int, b: Int): Double {
    val (hi, lo) = luminance(a).let { la -> luminance(b).let { lb -> maxOf(la, lb) to minOf(la, lb) } }
    return (hi + 0.05) / (lo + 0.05)
}

// ---------- colour maths (sRGB, HSL, WCAG contrast) ----------

private fun argb(rgb: Int) = "#FF%06X".format(rgb and 0xFFFFFF)

/** White or black, whichever reads better on [rgb] (WCAG contrast). */
internal fun onColor(rgb: Int): Int {
    val l = luminance(rgb)
    val onWhite = 1.05 / (l + 0.05)
    val onBlack = (l + 0.05) / 0.05
    // white whenever it's readable on buttons (3:1, WCAG for large text and controls), as Material's teal / orange do
    return if (onWhite >= 3.0 || onWhite >= onBlack) 0xFFFFFF else 0x000000
}

/** WCAG relative luminance of [rgb]. */
internal fun luminance(rgb: Int): Double {
    fun ch(v: Int): Double { val c = v / 255.0; return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4) }
    return 0.2126 * ch(rgb shr 16 and 0xFF) + 0.7152 * ch(rgb shr 8 and 0xFF) + 0.0722 * ch(rgb and 0xFF)
}

/** Hue (0..360), saturation and lightness (0..1) of [rgb]. */
internal fun hsl(rgb: Int): Triple<Double, Double, Double> {
    val r = (rgb shr 16 and 0xFF) / 255.0
    val g = (rgb shr 8 and 0xFF) / 255.0
    val b = (rgb and 0xFF) / 255.0
    val mx = max(r, max(g, b))
    val mn = min(r, min(g, b))
    val l = (mx + mn) / 2
    val d = mx - mn
    if (d == 0.0) return Triple(0.0, 0.0, l)
    val s = d / (1 - abs(2 * l - 1))
    val h = when (mx) {
        r -> 60 * (((g - b) / d).mod(6.0))
        g -> 60 * ((b - r) / d + 2)
        else -> 60 * ((r - g) / d + 4)
    }
    return Triple(h, s.coerceIn(0.0, 1.0), l)
}

/** The colour of hue [h], saturation [s] and lightness [l]. */
internal fun rgbOf(h: Double, s: Double, l: Double): Int {
    val c = (1 - abs(2 * l - 1)) * s
    val x = c * (1 - abs((h / 60).mod(2.0) - 1))
    val m = l - c / 2
    val (r, g, b) = when {
        h < 60 -> Triple(c, x, 0.0)
        h < 120 -> Triple(x, c, 0.0)
        h < 180 -> Triple(0.0, c, x)
        h < 240 -> Triple(0.0, x, c)
        h < 300 -> Triple(x, 0.0, c)
        else -> Triple(c, 0.0, x)
    }
    fun to(v: Double) = ((v + m) * 255).roundToInt().coerceIn(0, 255)
    return (to(r) shl 16) or (to(g) shl 8) or to(b)
}
