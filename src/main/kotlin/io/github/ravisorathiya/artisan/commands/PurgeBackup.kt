package io.github.ravisorathiya.artisan.commands

import io.github.ravisorathiya.artisan.core.CliError
import io.github.ravisorathiya.artisan.core.Ctx
import io.github.ravisorathiya.artisan.core.Row
import io.github.ravisorathiya.artisan.core.Tone
import io.github.ravisorathiya.artisan.core.Ui
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/*
 * purge's undo, without git: before a purge deletes or changes anything, every file and folder it touches is copied
 * to .gradle/artisan-purge/<time>/ (the project's .gradle folder: never committed, never shipped). `artisan purge undo`
 * copies the newest one back. Each backup lists what it holds in files.txt, so undo knows what to put back.
 */

/** Where purge keeps its backups in [root]. */
internal fun purgeBackupDir(root: File) = File(root, ".gradle/artisan-purge")

/** Copies [paths] (files or folders, inside [root]) to a new backup. The backup folder. */
internal fun backupForPurge(root: File, paths: Collection<File>, label: String, now: LocalDateTime = LocalDateTime.now()): File {
    val stamp = now.format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))
    var dir = File(purgeBackupDir(root), stamp)
    var n = 1
    while (dir.exists()) dir = File(purgeBackupDir(root), "$stamp-${n++}")
    val rels = paths.filter { it.exists() }.map { it.absoluteFile.normalize().relativeTo(root.absoluteFile.normalize()).invariantSeparatorsPath }.distinct()
    if (rels.any { it.startsWith("..") }) throw CliError("A path is outside the project: nothing removed.")
    for (rel in rels) File(root, rel).copyRecursively(File(dir, "files/$rel"), overwrite = true)
    File(dir, "files.txt").apply { parentFile.mkdirs(); writeText("# $label\n" + rels.joinToString("\n") + "\n") }
    return dir
}

/** The newest backup in [root], or null. */
internal fun latestPurgeBackup(root: File): File? =
    purgeBackupDir(root).listFiles().orEmpty().filter { File(it, "files.txt").isFile }.maxByOrNull { it.name }

/** Puts every file of [backup] back in [root] (a folder replaces what's there now), then deletes the backup. The paths restored. */
internal fun restorePurgeBackup(root: File, backup: File): List<String> {
    val rels = File(backup, "files.txt").readLines().filter { it.isNotBlank() && !it.startsWith("#") }
    for (rel in rels) {
        val from = File(backup, "files/$rel")
        val to = File(root, rel)
        if (from.isDirectory) to.deleteRecursively()
        from.copyRecursively(to, overwrite = true)
    }
    backup.deleteRecursively()
    return rels
}

/** `purge undo`: restores the newest backup, after showing it. */
internal fun purgeUndo(ctx: Ctx) {
    val root = ctx.project.root
    val backup = latestPurgeBackup(root) ?: throw CliError("No purge to undo here (${purgeBackupDir(root).relativeTo(root).invariantSeparatorsPath}/ is empty).")
    val lines = File(backup, "files.txt").readLines()
    val label = lines.firstOrNull { it.startsWith("#") }?.removePrefix("#")?.trim().orEmpty()
    Ui.table("artisan purge undo: $label (${backup.name})", listOf("File", "Action"), lines.filter { it.isNotBlank() && !it.startsWith("#") }.map { Row(listOf(it, "put back"), colors = listOf(null, Tone.OK)) })
    if (!Ui.confirm("Put these back?")) throw io.github.ravisorathiya.artisan.core.Cancelled
    restorePurgeBackup(root, backup)
    Ui.say("Undone: $label.", Tone.OK)
    Ui.say("  Sync Gradle in Android Studio.", Tone.DIM)
}
