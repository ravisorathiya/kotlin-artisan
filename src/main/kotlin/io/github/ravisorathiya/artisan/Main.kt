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
import io.github.ravisorathiya.artisan.commands.registerBlocks
import io.github.ravisorathiya.artisan.commands.registerScreens
import io.github.ravisorathiya.artisan.commands.registerHealth
import io.github.ravisorathiya.artisan.commands.registerDashboard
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
import io.github.ravisorathiya.artisan.commands.registerPrompt
import io.github.ravisorathiya.artisan.commands.registerSkills
import io.github.ravisorathiya.artisan.commands.saySuggestedPrompt
import io.github.ravisorathiya.artisan.commands.afterGeneratorSkills
import io.github.ravisorathiya.artisan.commands.hasArtisanCode
import io.github.ravisorathiya.artisan.commands.projectVersion
import io.github.ravisorathiya.artisan.commands.registerProjectUpdate
import io.github.ravisorathiya.artisan.commands.rememberVersion
import io.github.ravisorathiya.artisan.commands.ProjectVersion
import io.github.ravisorathiya.artisan.commands.sayWhenBehind
import io.github.ravisorathiya.artisan.commands.registerTerminal
import io.github.ravisorathiya.artisan.commands.registerCases
import io.github.ravisorathiya.artisan.commands.registerSkillCheck
import io.github.ravisorathiya.artisan.commands.registerTesting
import io.github.ravisorathiya.artisan.commands.StatusCache
import io.github.ravisorathiya.artisan.commands.registerUpdate
import io.github.ravisorathiya.artisan.commands.UpdateCheck
import io.github.ravisorathiya.artisan.core.Cancelled
import io.github.ravisorathiya.artisan.core.CliError
import io.github.ravisorathiya.artisan.core.Ctx
import io.github.ravisorathiya.artisan.core.JsonOut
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
    registerProjectUpdate()
    registerSkills()
    registerSetup()
    registerCompletion()
    registerMake()
    registerAppSetup()
    registerFeatures()
    registerPipes()
    registerRouting()
    registerInspect()
    registerBlocks()
    registerScreens()
    registerHealth()
    registerPrompt()
    registerTesting()
    registerCases()
    registerSkillCheck()
    registerDashboard()
    registerFlags()
    registerDatabase()
    registerEvents()
    registerBundle()
    registerTerminal()
    registerPurge()
}

fun main(argv: Array<String>) {
    // --json may come first: artisan --json list:screens
    val ctx = Ctx((if (argv.firstOrNull() == "--json") argv.drop(1) + "--json" else argv.toList()).drop(1))
    Ui.assumeYes = ctx.yes
    Ui.plain = ctx.plain ?: (System.getenv("ARTISAN_PLAIN")?.let { it != "0" } ?: !Ui.interactive)
    // No command: the live search for a person at a terminal, the plain list for scripts and agents.
    val command = argv.firstOrNull { it != "--json" } ?: if (Palette.available && !ctx.json) "find" else "list"
    if (ctx.json) Ui.json = JsonOut(command)
    UpdateCheck.start()
    var before: ProjectVersion? = null
    var ran = false
    val code = try {
        registerBuiltIns()
        if (ctx.json && !JsonOut.reads(command)) throw CliError("--json is for the commands that only read: list, list:*, check:*, ${JsonOut.ALSO.joinToString(", ")}.")
        ctx.projectOrNull?.let { registerCustom(it) }
        val updated = UpdateCheck.gate(command, argv.toList())
        if (updated != null) exitProcess(updated)
        if (command.startsWith("make")) before = ctx.projectOrNull?.takeIf { hasArtisanCode(it) }?.let { projectVersion(it) }
        ran = true
        Registry.dispatch(command, ctx)
        rememberVersion(command, ctx.cwd, before)
        runCatching { afterGeneratorSkills(command, ctx.cwd) }
        runCatching { sayWhenBehind(command, ctx.cwd) }
        saySuggestedPrompt()
        runCatching { Completion.refresh() }
        if (!ctx.json) UpdateCheck.notifyIfNewer(command)
        0
    } catch (e: Cancelled) {
        Ui.say("Cancelled.", Tone.WARN)
        0
    } catch (e: CliError) {
        Ui.json?.let { it.error = e.message } ?: Ui.say("error: ${e.message}", Tone.BAD)
        1
    } catch (e: Exception) {
        Ui.json?.let { it.error = e.message ?: e.javaClass.simpleName }
        Ui.say("error: ${e.message ?: e.javaClass.simpleName}", Tone.BAD)
        if (System.getenv("ARTISAN_DEBUG") != null) e.printStackTrace() else Ui.say("Set ARTISAN_DEBUG=1 for the stack trace.", Tone.DIM)
        1
    }
    // also after a failure: the first modules may be written before a build that fails
    if (ran && code != 0) runCatching { rememberVersion(command, ctx.cwd, before) }
    // what the prompt, hotkeys and shell suggestions read (no Java on their side)
    runCatching { ctx.projectOrNull?.let { StatusCache.write(it) } }
    Ui.json?.print()
    exitProcess(code)
}
