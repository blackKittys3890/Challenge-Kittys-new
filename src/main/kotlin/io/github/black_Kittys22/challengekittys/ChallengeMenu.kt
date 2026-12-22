package io.github.black_Kittys22.challengekittys

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryHolder
import org.bukkit.inventory.ItemStack

class ChallengeMenu(private val plugin: Main) : Listener {

    /** Merkt sich, welche Ansicht offen ist (null = Hauptmenü). */
    private class MenuHolder(val category: ChallengeCategory?) : InventoryHolder {
        lateinit var inv: Inventory
        override fun getInventory(): Inventory = inv
    }

    private val categorySlots = mapOf(
        ChallengeCategory.CHUNK to 11,
        ChallengeCategory.RANDOMIZER to 13,
        ChallengeCategory.BATTLE to 15
    )
    private val challengeSlots = 10..16
    private val backSlot = 18

    fun open(player: Player) = openMain(player)

    private fun openMain(player: Player) {
        val holder = MenuHolder(null)
        val inv = Bukkit.createInventory(holder, 27, Component.text("Challenges", NamedTextColor.DARK_GRAY))
        holder.inv = inv
        fill(inv)
        categorySlots.forEach { (category, slot) ->
            inv.setItem(slot, categoryItem(category))
        }
        player.openInventory(inv)
    }

    private fun openCategory(player: Player, category: ChallengeCategory) {
        val holder = MenuHolder(category)
        val inv = Bukkit.createInventory(
            holder, 27,
            Component.text("Challenges: ${category.displayName}", NamedTextColor.DARK_GRAY)
        )
        holder.inv = inv
        fill(inv)

        plugin.challengeManager.byCategory(category).take(challengeSlots.count()).forEachIndexed { i, challenge ->
            inv.setItem(challengeSlots.first + i, challengeItem(challenge))
        }
        inv.setItem(backSlot, backItem())
        player.openInventory(inv)
    }

    private fun fill(inv: Inventory) {
        val filler = ItemStack(Material.BLACK_STAINED_GLASS_PANE)
        filler.editMeta { it.displayName(Component.text(" ")) }
        for (i in 0 until inv.size) inv.setItem(i, filler)
    }

    private fun categoryItem(category: ChallengeCategory): ItemStack {
        val all = plugin.challengeManager.byCategory(category)
        val active = all.count { it.isActive }
        val item = ItemStack(category.icon)
        item.editMeta { meta ->
            meta.displayName(
                Component.text("✦ ${category.displayName}", NamedTextColor.GOLD, TextDecoration.BOLD)
                    .decoration(TextDecoration.ITALIC, false)
            )
            meta.lore(listOf(
                Component.text("$active von ${all.size} aktiv", NamedTextColor.GRAY)
                    .decoration(TextDecoration.ITALIC, false),
                Component.empty(),
                Component.text("Klicken zum Öffnen", NamedTextColor.YELLOW)
                    .decoration(TextDecoration.ITALIC, false)
            ))
        }
        return item
    }

    private fun challengeItem(challenge: Challenge): ItemStack {
        val item = ItemStack(challenge.icon)
        item.editMeta { meta ->
            meta.displayName(
                Component.text(challenge.name, NamedTextColor.WHITE, TextDecoration.BOLD)
                    .decoration(TextDecoration.ITALIC, false)
            )
            meta.lore(listOf(
                Component.text(challenge.description, NamedTextColor.GRAY)
                    .decoration(TextDecoration.ITALIC, false),
                Component.empty(),
                if (challenge.isActive)
                    Component.text("» AKTIV «", NamedTextColor.GREEN, TextDecoration.BOLD)
                        .decoration(TextDecoration.ITALIC, false)
                else
                    Component.text("INAKTIV", NamedTextColor.RED)
                        .decoration(TextDecoration.ITALIC, false),
                Component.text("Klicken zum Umschalten", NamedTextColor.YELLOW)
                    .decoration(TextDecoration.ITALIC, false)
            ))
            meta.setEnchantmentGlintOverride(challenge.isActive)
        }
        return item
    }

    private fun backItem(): ItemStack {
        val item = ItemStack(Material.ARROW)
        item.editMeta { meta ->
            meta.displayName(
                Component.text("« Zurück", NamedTextColor.RED, TextDecoration.BOLD)
                    .decoration(TextDecoration.ITALIC, false)
            )
        }
        return item
    }

    @EventHandler
    fun onClick(e: InventoryClickEvent) {
        val holder = e.view.topInventory.holder as? MenuHolder ?: return
        e.isCancelled = true

        if (e.clickedInventory != e.view.topInventory) return
        val player = e.whoClicked as? Player ?: return
        if (!player.hasPermission("challenge.use")) return

        val slot = e.rawSlot

        // Hauptmenü: Klick auf Kategorie
        if (holder.category == null) {
            val category = categorySlots.entries.firstOrNull { it.value == slot }?.key ?: return
            openCategory(player, category)
            return
        }

        // Kategorie-Ansicht
        if (slot == backSlot) {
            openMain(player)
            return
        }

        val challenges = plugin.challengeManager.byCategory(holder.category)
        if (slot !in challengeSlots) return
        val challenge = challenges.getOrNull(slot - challengeSlots.first) ?: return

        val nowActive = plugin.challengeManager.toggle(challenge.id) ?: return
        val text = if (nowActive) "aktiviert" else "deaktiviert"
        player.sendMessage(Component.text("${challenge.name} wurde $text.", NamedTextColor.GRAY))

        openCategory(player, holder.category)
    }
}