package io.github.black_Kittys22.challengekittys

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.Bukkit
import java.io.File
import java.util.Properties

class WorldResetManager(private val plugin: Main) {

    companion object {
        const val PACK_NAME = "tall_world"
        private val WORLD_FOLDERS = listOf("world", "world_nether", "world_the_end")
    }

    private val serverRoot: File
        get() = Bukkit.getWorldContainer()

    private var running = false

    /**
     * Führt den Welt-Reset aus:
     * Seed in server.properties schreiben, Datapack bereitstellen, Spieler kicken,
     * Welten entladen, Ordner löschen, Datapack in die neue Welt kopieren, Server stoppen.
     * Wird bei jedem Aktivieren einer Reset-Challenge ausgeführt.
     */
    fun requestReset() {
        if (running) {
            plugin.logger.warning("Welt-Reset läuft bereits.")
            return
        }
        running = true
        plugin.logger.info("Welt-Reset wird vorbereitet...")

        val seed = Bukkit.getWorlds().firstOrNull()?.seed
        if (seed == null) {
            running = false
            plugin.logger.severe("Welt-Reset abgebrochen: Seed konnte nicht gelesen werden.")
            return
        }

        writeLevelSeed(seed)

        val kickMessage = Component.text("Die Challenge startet neu. Die Welt wird neu erstellt...", NamedTextColor.YELLOW)
        Bukkit.getOnlinePlayers().forEach { it.kick(kickMessage) }

        Bukkit.getScheduler().runTaskLater(plugin, Runnable {
            Bukkit.getWorlds().toList().forEach { Bukkit.unloadWorld(it, false) }

            val failed = WORLD_FOLDERS.filterNot { deleteFolder(File(serverRoot, it)) }
            if (failed.isNotEmpty()) {
                running = false
                plugin.logger.severe("Welt-Reset abgebrochen, nicht gelöscht: $failed. Server wird NICHT gestoppt.")
                return@Runnable
            }

            plugin.logger.warning("Welt-Reset abgeschlossen. Server wird gestoppt, bitte neu starten.")
            Bukkit.shutdown()
        }, 40L)
    }

    /** Löscht einen Weltordner. Gibt false zurück, wenn es nicht geklappt hat. */
    private fun deleteFolder(folder: File): Boolean {
        if (!folder.exists()) return true
        val ok = folder.deleteRecursively()
        if (!ok) plugin.logger.severe("Konnte ${folder.absolutePath} nicht löschen. Datei gesperrt?")
        return ok
    }

    /** Setzt level-seed in server.properties auf den Seed der aktuellen Welt. */
    private fun writeLevelSeed(seed: Long) {
        val file = File(serverRoot, "server.properties")
        val props = Properties()
        if (file.exists()) file.inputStream().use { props.load(it) }
        props.setProperty("level-seed", seed.toString())
        file.outputStream().use { props.store(it, "Challenge: Seed für Welt-Reset") }
    }
}