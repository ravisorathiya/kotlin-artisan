package io.github.ravisorathiya.artisan.core

import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

/** The computer's clipboard, through the program each system has for it. */
object Clipboard {
    /** True when [text] is on the clipboard now. False: no program for it, or no desktop (a server over ssh). */
    fun copy(text: String): Boolean = programs().any { put(it, text) }

    private fun programs(): List<List<String>> = when {
        Os.isWindows -> listOf(listOf(File(System.getenv("SystemRoot") ?: "C:\\Windows", "System32\\clip.exe").path))
        Os.isMac -> listOf(listOf("pbcopy"))
        else -> listOf(listOf("wl-copy"), listOf("xclip", "-selection", "clipboard"), listOf("xsel", "--clipboard", "--input"))
    }

    private fun put(cmd: List<String>, text: String): Boolean = try {
        val pb = ProcessBuilder(cmd).redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(ProcessBuilder.Redirect.DISCARD)
        // pbcopy reads its input in the locale's encoding, and a hotkey may start artisan without one
        if (Os.isMac) pb.environment()["LC_CTYPE"] = "UTF-8"
        val p = pb.start()
        // clip.exe reads the console's old code page, unless the text is UTF-16
        p.outputStream.use { it.write(text.toByteArray(if (Os.isWindows) Charsets.UTF_16LE else Charsets.UTF_8)) }
        if (p.waitFor(5, TimeUnit.SECONDS)) p.exitValue() == 0 else { p.destroy(); false }
    } catch (e: IOException) {
        false
    }
}
