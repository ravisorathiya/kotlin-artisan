package io.github.ravisorathiya.artisan

import io.github.ravisorathiya.artisan.commands.Completion
import io.github.ravisorathiya.artisan.commands.registerAi
import io.github.ravisorathiya.artisan.commands.registerCompletion
import io.github.ravisorathiya.artisan.commands.registerBundle
import io.github.ravisorathiya.artisan.commands.registerEvents
import io.github.ravisorathiya.artisan.commands.registerMake
import io.github.ravisorathiya.artisan.commands.registerAppSetup
import io.github.ravisorathiya.artisan.commands.registerFeatures
import io.github.ravisorathiya.artisan.commands.registerPipes
import io.github.ravisorathiya.artisan.commands.registerRouting
import io.github.ravisorathiya.artisan.commands.registerInspect
import io.github.ravisorathiya.artisan.commands.registerFlags
import io.github.ravisorathiya.artisan.commands.registerDatabase
import io.github.ravisorathiya.artisan.commands.registerApp
import io.github.ravisorathiya.artisan.commands.registerCode
import io.github.ravisorathiya.artisan.commands.registerCustom
import io.github.ravisorathiya.artisan.commands.registerMisc
import io.github.ravisorathiya.artisan.commands.registerBuild
import io.github.ravisorathiya.artisan.commands.registerNetwork
import io.github.ravisorathiya.artisan.commands.registerNotes
import io.github.ravisorathiya.artisan.commands.registerOpen
import io.github.ravisorathiya.artisan.commands.registerPurge
import io.github.ravisorathiya.artisan.commands.registerSetup
import io.github.ravisorathiya.artisan.commands.registerSkills
import io.github.ravisorathiya.artisan.commands.afterGeneratorSkills
import io.github.ravisorathiya.artisan.commands.registerTerminal
import io.github.ravisorathiya.artisan.commands.StatusCache
import io.github.ravisorathiya.artisan.commands.registerUpdate
import io.github.ravisorathiya.artisan.commands.UpdateCheck
import io.github.ravisorathiya.artisan.core.Cancelled
import io.github.ravisorathiya.artisan.core.CliError
import io.github.ravisorathiya.artisan.core.Ctx
import io.github.ravisorathiya.artisan.core.Palette
import io.github.ravisorathiya.artisan.core.Registry
import io.github.ravisorathiya.artisan.core.Tone
import io.github.ravisorathiya.artisan.core.Ui
import kotlin.system.exitProcess

val VERSION: String = Ctx::class.java.`package`?.implementationVersion ?: "dev"

/** Every built-in command, in `list` order. Tests call it too (DocsSyncTest). */
fun registerBuiltIns() {
    registerMisc()
    registerBuild()
    registerNetwork()
    registerNotes()
    registerAi()
    registerCode()
    registerApp()
    registerOpen()
    registerUpdate()
    registerSkills()
    registerSetup()
    registerCompletion()
    registerMake()
    registerAppSetup()
    registerFeatures()
    registerPipes()
    registerRouting()
    registerInspect()
    registerFlags()
    registerDatabase()
    registerEvents()
    registerBundle()
    registerTerminal()
    registerPurge()
}

fun main(argv: Array<String>) {
    val ctx = Ctx(argv.drop(1))
    Ui.assumeYes = ctx.yes
    Ui.plain = ctx.plain ?: (System.getenv("ARTISAN_PLAIN")?.let { it != "0" } ?: !Ui.interactive)
    // No command: the live search for a person at a terminal, the plain list for scripts and agents.
    val command = argv.firstOrNull() ?: if (Palette.available) "find" else "list"
    UpdateCheck.start()
    val code = try {
        registerBuiltIns()
        ctx.projectOrNull?.let { registerCustom(it) }
        val updated = UpdateCheck.gate(command, argv.toList())
        if (updated != null) exitProcess(updated)
        Registry.dispatch(command, ctx)
        runCatching { afterGeneratorSkills(command, ctx.cwd) }
        runCatching { Completion.refresh() }
        UpdateCheck.notifyIfNewer(command)
        0
    } catch (e: Cancelled) {
        Ui.say("Cancelled.", Tone.WARN)
        0
    } catch (e: CliError) {
        Ui.say("error: ${e.message}", Tone.BAD)
        1
    } catch (e: Exception) {
        Ui.say("error: ${e.message ?: e.javaClass.simpleName}", Tone.BAD)
        if (System.getenv("ARTISAN_DEBUG") != null) e.printStackTrace() else Ui.say("Set ARTISAN_DEBUG=1 for the stack trace.", Tone.DIM)
        1
    }
    // what the prompt, hotkeys and shell suggestions read (no Java on their side)
    runCatching { ctx.projectOrNull?.let { StatusCache.write(it) } }
    exitProcess(code)
}
