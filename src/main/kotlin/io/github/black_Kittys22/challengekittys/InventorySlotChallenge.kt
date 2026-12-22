// Version 1.4
package io.github.black_Kittys22.challengekittys

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.Bukkit
import org.bukkit.GameMode
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.inventory.InventoryAction
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.entity.PlayerDeathEvent
import org.bukkit.event.player.PlayerDropItemEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.event.player.PlayerItemHeldEvent
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType
import org.bukkit.scheduler.BukkitTask

/**
 * "Level = Inventarslot": Das Spieler-Level bestimmt, wie viele Inventarslots nutzbar sind.
 * Level 1 = nur Slot 0, Level 5 = Slots 0 bis 4, ab Level 36 ist das ganze Hauptinventar frei.
 * Gesperrte Slots zeigen einen grauen Platzhalter mit dem Level, ab dem sie frei werden.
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

        /** Anzahl nutzbarer Slots für einen Spieler: Level 0 = keine, höchstens 36. */
        fun allowedSlots(player: Player): Int = player.level.coerceIn(0, MAIN_INVENTORY_SIZE)
    }

    private var task: BukkitTask? = null
    private lateinit var lockKey: NamespacedKey

    override fun onActivate() {
        lockKey = NamespacedKey(plugin, "locked_slot")
        // Prüft alle 10 Ticks (0,5 s): gesperrte Slots, Platzhalter und Actionbar.
        task = Bukkit.getScheduler().runTaskTimer(plugin, Runnable { tick() }, 10L, 10L)
    }

    override fun onDeactivate() {
        task?.cancel()
        task = null
        // Platzhalter wieder entfernen, damit nach der Challenge keine Glasscheiben übrig bleiben.
        Bukkit.getOnlinePlayers().forEach { player ->
            val inv = player.inventory
            for (slot in 0 until MAIN_INVENTORY_SIZE) {
                if (isPlaceholder(inv.getItem(slot))) inv.setItem(slot, null)
            }
        }
    }

    @EventHandler
    fun onClick(event: InventoryClickEvent) {
        val player = event.whoClicked as? Player ?: return
        val allowed = allowedSlots(player)

        // Doppelklick sammelt gleiche Items, auch Platzhalter aus gesperrten Slots
        if (event.action == InventoryAction.COLLECT_TO_CURSOR && player.inventory.contents.any { isPlaceholder(it) }) {
            event.isCancelled = true
            return
        }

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

    /** Verhindert, dass ein gesperrter Hotbar-Slot ausgewählt wird (Mausrad oder Tasten 1 bis 9). */
    @EventHandler
    fun onHeld(event: PlayerItemHeldEvent) {
        val allowed = allowedSlots(event.player)
        if (event.newSlot in allowed until HOTBAR_SIZE) event.isCancelled = true
    }

    /** Platzhalter kommen beim Tod nicht in die Drops. Sie werden nach dem Respawn neu gesetzt. */
    @EventHandler
    fun onDeath(event: PlayerDeathEvent) {
        event.drops.removeIf { isPlaceholder(it) }
    }

    /** Platzhalter lassen sich nicht wegwerfen. */
    @EventHandler
    fun onDrop(event: PlayerDropItemEvent) {
        if (isPlaceholder(event.itemDrop.itemStack)) event.isCancelled = true
    }

    /** Platzhalter lassen sich nicht platzieren oder benutzen. */
    @EventHandler
    fun onInteract(event: PlayerInteractEvent) {
        if (isPlaceholder(event.item)) event.isCancelled = true
    }

    private fun tick() {
        Bukkit.getOnlinePlayers().forEach { player ->
            if (player.gameMode == GameMode.CREATIVE || player.gameMode == GameMode.SPECTATOR) return@forEach
            val allowed = allowedSlots(player)
            val inv = player.inventory

            for (slot in 0 until MAIN_INVENTORY_SIZE) {
                val item = inv.getItem(slot)
                if (slot < allowed) {
                    // Freier Slot: Platzhalter entfernen
                    if (isPlaceholder(item)) inv.setItem(slot, null)
                    continue
                }

                // Gesperrter Slot
                if (isPlaceholder(item)) continue
                if (item != null && !item.type.isAir) {
                    inv.setItem(slot, null)
                    player.world.dropItemNaturally(player.location, item)
                    player.sendMessage(
                        Component.text("Slot ${slot + 1} ist bei Level ${player.level} gesperrt. Das Item wurde fallen gelassen.", NamedTextColor.RED)
                    )
                }
                inv.setItem(slot, placeholder(slot))
            }
        }
    }

    /** Grauer Platzhalter für einen gesperrten Slot, zeigt das Level, ab dem er frei wird. */
    private fun placeholder(slot: Int): ItemStack {
        val item = ItemStack(Material.BLACK_STAINED_GLASS_PANE)
        item.editMeta { meta ->
            meta.displayName(Component.text("Gesperrt, ab Level ${slot + 1}", NamedTextColor.DARK_GRAY))
            meta.persistentDataContainer.set(lockKey, PersistentDataType.BYTE, 1)
        }
        return item
    }

    private fun isPlaceholder(item: ItemStack?): Boolean {
        if (item == null || item.type.isAir) return false
        return item.itemMeta?.persistentDataContainer?.has(lockKey, PersistentDataType.BYTE) == true
    }
}
