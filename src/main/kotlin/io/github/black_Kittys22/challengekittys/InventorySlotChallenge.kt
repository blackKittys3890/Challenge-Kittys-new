// Version 1.5
package io.github.black_Kittys22.challengekittys

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.Bukkit
import org.bukkit.GameMode
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.entity.PlayerDeathEvent
import org.bukkit.event.inventory.InventoryAction
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.player.PlayerDropItemEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.event.player.PlayerItemHeldEvent
import org.bukkit.event.player.PlayerSwapHandItemsEvent
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType
import org.bukkit.scheduler.BukkitTask

/**
 * "Level = Inventarslot": Das Spieler-Level schaltet Inventarslots frei.
 * - Hauptinventar (Slots 0 bis 35): Slot 0 ab Level 1, Slot 35 ab Level 36.
 * - Rüstung und Offhand: Level je nach config.yml unter "inventory-slots.unlock-levels".
 * Gesperrte Slots zeigen einen grauen Platzhalter mit dem Level, ab dem sie frei werden.
 * Gesperrte Slots werden bei Klicks blockiert und fallen, falls doch etwas hineinkommt,
 * per Prüfung wieder auf den Boden.
 */
class InventorySlotChallenge : Challenge(
    id = "inventory_slots",
    name = "Level = Inventarslot",
    description = "Dein Level schaltet Inventarslots frei, inklusive Rüstung und Offhand.",
    category = ChallengeCategory.RANDOMIZER,
    icon = Material.CHEST
) {

    companion object {
        /** Hauptinventar des Spielers: Slots 0 bis 35 (Hotbar zuerst). */
        const val MAIN_INVENTORY_SIZE = 36
        const val HOTBAR_SIZE = 9

        /** Rüstung: 36 Stiefel, 37 Hose, 38 Brustplatte, 39 Helm. Offhand: 40. */
        const val OFFHAND_SLOT = 40
        const val LOCKABLE_SLOTS = 41

        /** Standard-Level für Rüstung und Offhand, falls nichts in der config.yml steht. */
        private val DEFAULT_UNLOCK_LEVELS = mapOf(
            36 to 10, // Stiefel
            37 to 15, // Hose
            38 to 20, // Brustplatte
            39 to 25, // Helm
            40 to 30  // Offhand
        )
    }

    private var task: BukkitTask? = null
    private lateinit var lockKey: NamespacedKey
    private val unlockLevels = HashMap<Int, Int>()

    override fun onActivate() {
        lockKey = NamespacedKey(plugin, "locked_slot")
        loadUnlockLevels()
        // Prüft alle 10 Ticks (0,5 s): gesperrte Slots und Platzhalter.
        task = Bukkit.getScheduler().runTaskTimer(plugin, Runnable { tick() }, 10L, 10L)
    }

    override fun onDeactivate() {
        task?.cancel()
        task = null
        // Platzhalter wieder entfernen, damit nach der Challenge keine Glasscheiben übrig bleiben.
        Bukkit.getOnlinePlayers().forEach { player ->
            val inv = player.inventory
            for (slot in 0 until LOCKABLE_SLOTS) {
                if (isPlaceholder(inv.getItem(slot))) inv.setItem(slot, null)
            }
        }
    }

    private fun loadUnlockLevels() {
        unlockLevels.clear()
        for ((slot, default) in DEFAULT_UNLOCK_LEVELS) {
            val key = when (slot) {
                36 -> "boots"
                37 -> "leggings"
                38 -> "chestplate"
                39 -> "helmet"
                else -> "offhand"
            }
            unlockLevels[slot] = plugin.config.getInt("inventory-slots.unlock-levels.$key", default)
        }
    }

    /** Level, ab dem ein Slot frei wird. */
    private fun requiredLevel(slot: Int): Int =
        if (slot < MAIN_INVENTORY_SIZE) slot + 1 else unlockLevels[slot] ?: 0

    private fun isUnlocked(player: Player, slot: Int): Boolean = player.level >= requiredLevel(slot)

    @EventHandler
    fun onClick(event: InventoryClickEvent) {
        val player = event.whoClicked as? Player ?: return

        // Doppelklick sammelt gleiche Items, auch Platzhalter aus gesperrten Slots
        if (event.action == InventoryAction.COLLECT_TO_CURSOR && player.inventory.contents.any { isPlaceholder(it) }) {
            event.isCancelled = true
            return
        }

        // Klick in einen gesperrten Slot des Spielerinventars (inkl. Rüstung und Offhand)
        if (event.clickedInventory == player.inventory && event.slot in 0 until LOCKABLE_SLOTS &&
            !isUnlocked(player, event.slot)
        ) {
            event.isCancelled = true
            return
        }

        // Zahlentaste (Hotbar-Tausch) auf einen gesperrten Hotbar-Slot
        if (event.hotbarButton in 0 until HOTBAR_SIZE && !isUnlocked(player, event.hotbarButton)) {
            event.isCancelled = true
        }
    }

    /** Verhindert, dass ein gesperrter Hotbar-Slot ausgewählt wird (Mausrad oder Tasten 1 bis 9). */
    @EventHandler
    fun onHeld(event: PlayerItemHeldEvent) {
        if (!isUnlocked(event.player, event.newSlot)) event.isCancelled = true
    }

    /** Offhand-Tausch (F-Taste) ist nur erlaubt, wenn die Offhand frei ist. */
    @EventHandler
    fun onSwapHands(event: PlayerSwapHandItemsEvent) {
        if (!isUnlocked(event.player, OFFHAND_SLOT)) event.isCancelled = true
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
            val inv = player.inventory

            for (slot in 0 until LOCKABLE_SLOTS) {
                val item = inv.getItem(slot)
                if (isUnlocked(player, slot)) {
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
                        Component.text("Ein Item ist aus einem gesperrten Slot gefallen (Level ${player.level}).", NamedTextColor.RED)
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
            meta.displayName(Component.text("Gesperrt, ab Level ${requiredLevel(slot)}", NamedTextColor.DARK_GRAY))
            meta.persistentDataContainer.set(lockKey, PersistentDataType.BYTE, 1)
        }
        return item
    }

    private fun isPlaceholder(item: ItemStack?): Boolean {
        if (item == null || item.type.isAir) return false
        return item.itemMeta?.persistentDataContainer?.has(lockKey, PersistentDataType.BYTE) == true
    }
}
