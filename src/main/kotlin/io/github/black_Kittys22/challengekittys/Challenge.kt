package io.github.black_Kittys22.challengekittys

import org.bukkit.Material
import org.bukkit.event.HandlerList
import org.bukkit.event.Listener

enum class ChallengeCategory(val displayName: String, val icon: Material) {
    CHUNK("Chunk", Material.GRASS_BLOCK),
    RANDOMIZER("Randomizer", Material.ENDER_EYE),
    BATTLE("Battle", Material.DIAMOND_SWORD)
}

abstract class Challenge(
    val id: String,
    val name: String,
    val description: String,
    val category: ChallengeCategory,
    val icon: Material = Material.PAPER
) : Listener {

    var isActive = false
        private set

    protected lateinit var plugin: Main

    /** Wenn true, löst das Aktivieren per Befehl einen Welt-Reset mit Serverneustart aus. */
    open val requiresWorldReset: Boolean = false

    internal fun activate(plugin: Main) {
        if (isActive) return
        this.plugin = plugin
        plugin.server.pluginManager.registerEvents(this, plugin)
        isActive = true
        onActivate()
    }

    internal fun deactivate() {
        if (!isActive) return
        HandlerList.unregisterAll(this)
        isActive = false
        onDeactivate()
    }

    /** Optional: Zustand aufbauen. */
    protected open fun onActivate() {}

    /** Optional: Zustand aufräumen. */
    protected open fun onDeactivate() {}
}