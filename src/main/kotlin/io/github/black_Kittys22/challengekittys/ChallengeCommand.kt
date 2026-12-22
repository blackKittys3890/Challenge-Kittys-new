package io.github.black_Kittys22.challengekittys.challenge

import io.github.black_Kittys22.challengekittys.ChallengeCategory
import io.github.black_Kittys22.challengekittys.Main
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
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

            "whitelist" -> handleWhitelist(sender, args)

            else -> return false
        }
        return true
    }

    private fun handleWhitelist(sender: CommandSender, args: Array<out String>) {
        val wl = plugin.structureWhitelist

        when (args.getOrNull(1)?.lowercase()) {
            "add" -> {
                val name = args.getOrNull(2)
                if (name == null) {
                    sender.sendMessage(Component.text("Nutze: /challenge whitelist add <name>", NamedTextColor.RED))
                    return
                }
                val added = wl.add(name)
                val text = if (added) "Hinzugefügt: $name" else "$name steht schon auf der Whitelist."
                sender.sendMessage(Component.text(text, if (added) NamedTextColor.GREEN else NamedTextColor.YELLOW))
            }

            "remove" -> {
                val name = args.getOrNull(2)
                if (name == null) {
                    sender.sendMessage(Component.text("Nutze: /challenge whitelist remove <name>", NamedTextColor.RED))
                    return
                }
                val removed = wl.remove(name)
                val text = if (removed) "Entfernt: $name" else "$name ist nicht auf der Whitelist."
                sender.sendMessage(Component.text(text, if (removed) NamedTextColor.GREEN else NamedTextColor.YELLOW))
            }

            "list" -> {
                val list = wl.all()
                if (list.isEmpty()) {
                    sender.sendMessage(Component.text("Die Whitelist ist leer.", NamedTextColor.GRAY))
                } else {
                    sender.sendMessage(Component.text("Whitelist:", NamedTextColor.GOLD))
                    list.forEach { sender.sendMessage(Component.text("  - $it", NamedTextColor.WHITE)) }
                }
            }

            else -> sender.sendMessage(
                Component.text("Nutze: /challenge whitelist <add|remove|list> [name]", NamedTextColor.RED)
            )
        }
    }

    override fun onTabComplete(sender: CommandSender, command: Command, alias: String, args: Array<out String>): List<String> {
        return when (args.size) {
            1 -> listOf("list", "toggle", "gui", "whitelist").filter { it.startsWith(args[0], true) }

            2 -> when (args[0].lowercase()) {
                "toggle" -> plugin.challengeManager.all().map { it.id }.filter { it.startsWith(args[1], true) }
                "whitelist" -> listOf("add", "remove", "list").filter { it.startsWith(args[1], true) }
                else -> emptyList()
            }

            3 -> if (args[0].equals("whitelist", true)) {
                when (args[1].lowercase()) {
                    "add" -> plugin.structureWhitelist.addSuggestions(args[2])
                    "remove" -> plugin.structureWhitelist.all().filter { it.startsWith(args[2], true) }
                    else -> emptyList()
                }
            } else emptyList()

            else -> emptyList()
        }
    }
}