package io.github.black_Kittys22.challengekittys.challenge

import io.github.black_Kittys22.challengekittys.ChallengeCategory
import io.github.black_Kittys22.challengekittys.Main
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.Bukkit
import org.bukkit.command.Command
import org.bukkit.command.CommandExecutor
import org.bukkit.command.CommandSender
import org.bukkit.command.TabCompleter
import org.bukkit.entity.Player

class ChallengeCommand(private val plugin: Main) : CommandExecutor, TabCompleter {

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        if (!sender.hasPermission("challenge.use")) return true
        val manager = plugin.challengeManager

        when (args.getOrNull(0)?.lowercase() ?: "list") {
            "list" -> {
                ChallengeCategory.entries.forEach { category ->
                    sender.sendMessage(Component.text("● ${category.displayName}", NamedTextColor.GOLD))
                    manager.byCategory(category).forEach { c ->
                        val state = if (c.isActive)
                            Component.text("[AN]", NamedTextColor.GREEN)
                        else
                            Component.text("[AUS]", NamedTextColor.RED)
                        sender.sendMessage(
                            Component.text("  ${c.id} ", NamedTextColor.GRAY)
                                .append(state)
                                .append(Component.text(" ${c.name}", NamedTextColor.WHITE))
                        )
                    }
                }
            }

            "toggle" -> {
                val id = args.getOrNull(1)
                if (id == null) {
                    sender.sendMessage(Component.text("Nutze: /challenge toggle <id>", NamedTextColor.RED))
                    return true
                }
                val challenge = manager.get(id)
                val nowActive = manager.toggle(id)
                if (challenge == null || nowActive == null) {
                    sender.sendMessage(Component.text("Unbekannte Challenge: $id", NamedTextColor.RED))
                } else {
                    val text = if (nowActive) "aktiviert" else "deaktiviert"
                    val color = if (nowActive) NamedTextColor.GREEN else NamedTextColor.RED
                    sender.sendMessage(Component.text("${challenge.name} wurde $text.", color))
                }
            }

            "gui" -> {
                if (sender !is Player) {
                    sender.sendMessage(Component.text("Dieser Befehl kann nur von Spielern genutzt werden!", NamedTextColor.RED))
                    return true
                }
                plugin.challengeMenu.open(sender)
            }

            "level" -> handleLevel(sender, args)

            else -> return false
        }
        return true
    }

    /** /challenge level <zahl> [spieler]: setzt das Level (= nutzbare Inventarslots). */
    private fun handleLevel(sender: CommandSender, args: Array<out String>) {
        val value = args.getOrNull(1)?.toIntOrNull()
        if (value == null || value < 0) {
            sender.sendMessage(Component.text("Nutze: /challenge level <zahl> [spieler]", NamedTextColor.RED))
            return
        }

        val targets = if (args.size >= 3) {
            listOfNotNull(Bukkit.getPlayerExact(args[2]))
        } else {
            Bukkit.getOnlinePlayers().toList()
        }
        if (targets.isEmpty()) {
            sender.sendMessage(Component.text("Keine passenden Spieler online.", NamedTextColor.RED))
            return
        }

        targets.forEach { it.level = value }
        sender.sendMessage(
            Component.text("Level von ${targets.size} Spieler(n) auf $value gesetzt.", NamedTextColor.GREEN)
        )
    }

    override fun onTabComplete(sender: CommandSender, command: Command, alias: String, args: Array<out String>): List<String> {
        return when (args.size) {
            1 -> listOf("list", "toggle", "gui", "level").filter { it.startsWith(args[0], true) }

            2 -> when (args[0].lowercase()) {
                "toggle" -> plugin.challengeManager.all().map { it.id }.filter { it.startsWith(args[1], true) }
                "level" -> listOf("1", "5", "10", "20", "36").filter { it.startsWith(args[1]) }
                else -> emptyList()
            }

            else -> emptyList()
        }
    }
}