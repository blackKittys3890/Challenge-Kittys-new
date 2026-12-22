// Version 1.0
package io.github.black_Kittys22.challengekittys

import org.bukkit.Bukkit
import org.bukkit.GameMode
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.scheduler.BukkitTask

/**
 * "Level = Inventarslot": Das Spieler-Level bestimmt, wie viele Inventarslots nutzbar sind.
 * Level 1 = nur Slot 0, Level 5 = Slots 0 bis 4, ab Level 36 ist das ganze Hauptinventar frei.
 * Gesperrte Slots werden bei Klicks blockiert und fallen, falls doch etwas hineinkommt,
 * per Prüfung wieder auf den Boden.
 */
class InventorySlotChallenge : Challenge(
    id = "inventory_slots",
    name = "Level = Inventarslot",
    description = "Dein Level bestimmt, wie viele Inventarslots nutzbar sind.",
    category = ChallengeCategory.RANDOMIZER,
    icon = Material.CHEST
) {

    companion object {
        /** Hauptinventar des Spielers: Slots 0 bis 35 (Hotbar zuerst). */
        const val MAIN_INVENTORY_SIZE = 36
        const val HOTBAR_SIZE = 9

        /** Anzahl nutzbarer Slots für einen Spieler, mindestens 1, höchstens 36. */
        fun allowedSlots(player: Player): Int = player.level.coerceIn(1, MAIN_INVENTORY_SIZE)
    }

    private var task: BukkitTask? = null

    override fun onActivate() {
        // Prüft alle 10 Ticks (0,5 s), ob gesperrte Slots belegt sind.
        task = Bukkit.getScheduler().runTaskTimer(plugin, Runnable { enforceAll() }, 10L, 10L)
    }

    override fun onDeactivate() {
        task?.cancel()
        task = null
    }

    @EventHandler
    fun onClick(event: InventoryClickEvent) {
        val player = event.whoClicked as? Player ?: return
        val allowed = allowedSlots(player)

        // Klick in einen gesperrten Slot des Spielerinventars
        if (event.clickedInventory == player.inventory && event.slot in allowed until MAIN_INVENTORY_SIZE) {
            event.isCancelled = true
            return
        }

        // Zahlentaste (Hotbar-Tausch) auf einen gesperrten Hotbar-Slot
        if (event.hotbarButton in allowed until HOTBAR_SIZE) {
            event.isCancelled = true
        }
    }

    private fun enforceAll() {
        Bukkit.getOnlinePlayers().forEach { player ->
            if (player.gameMode == GameMode.CREATIVE || player.gameMode == GameMode.SPECTATOR) return@forEach
            val allowed = allowedSlots(player)
            val inv = player.inventory

            for (slot in allowed until MAIN_INVENTORY_SIZE) {
                val item = inv.getItem(slot) ?: continue
                if (item.type.isAir) continue
                inv.setItem(slot, null)
                player.world.dropItemNaturally(player.location, item)
                player.sendMessage("§cSlot $slot ist bei Level ${player.level} gesperrt. Das Item wurde fallen gelassen.")
            }
        }
    }
}
