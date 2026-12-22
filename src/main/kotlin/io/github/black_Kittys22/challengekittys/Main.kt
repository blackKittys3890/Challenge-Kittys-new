package io.github.black_Kittys22.challengekittys

import io.github.black_Kittys22.challengekittys.Timer.Timer
import io.github.black_Kittys22.challengekittys.Timer.TimerCommand
import io.github.black_Kittys22.challengekittys.Timer.TimerListener
import io.github.black_Kittys22.challengekittys.Timer.TimerColorGUI
import io.github.black_Kittys22.challengekittys.challenge.ChallengeCommand
import org.bukkit.event.Listener
import org.bukkit.plugin.java.JavaPlugin

class Main : JavaPlugin(), Listener {

    lateinit var timer: Timer
    var isTimerAutoStartEnabled = true

    val timerColorGUI = TimerColorGUI(this)

    lateinit var structureWhitelist: StructureWhitelist
    lateinit var worldReset: WorldResetManager
    lateinit var challengeManager: ChallengeManager
    lateinit var challengeMenu: ChallengeMenu

    override fun onEnable() {
        saveDefaultConfig()
        server.pluginManager.registerEvents(timerColorGUI, this)
        timer = Timer(this)
        timer.timeSeconds = config.getInt("timer.time", 0)
        isTimerAutoStartEnabled = config.getBoolean("timer.autoStart", true)

        registerCommands()
        registerListeners()
        registerChallenges()

        logger.info("§a[ChallengeSystem] Geladen!")
    }

    override fun onDisable() {
        if (::challengeManager.isInitialized) challengeManager.saveState()
        saveConfig()
    }

    private fun registerCommands() {
        val tCmd = TimerCommand(this)
        getCommand("timer")?.setExecutor(tCmd)
        getCommand("timer")?.tabCompleter = tCmd
    }

    private fun registerListeners() {
        val pm = server.pluginManager
        pm.registerEvents(TimerListener(this), this)
    }

    private fun registerChallenges() {
        structureWhitelist = StructureWhitelist(this)
        worldReset = WorldResetManager(this)

        challengeManager = ChallengeManager(this).apply {
            register(ChunkShiftChallenge())
        }
        challengeManager.loadState()

        challengeMenu = ChallengeMenu(this)
        server.pluginManager.registerEvents(challengeMenu, this)

        val cmd = ChallengeCommand(this)
        getCommand("challenge")?.setExecutor(cmd)
        getCommand("challenge")?.tabCompleter = cmd
    }
}