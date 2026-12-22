package io.github.black_Kittys22.challengekittys

class ChallengeManager(private val plugin: Main) {

    private val challenges = linkedMapOf<String, Challenge>()

    fun register(challenge: Challenge) {
        require(!challenges.containsKey(challenge.id)) { "Doppelte Challenge-ID: ${challenge.id}" }
        challenges[challenge.id] = challenge
    }

    fun all(): List<Challenge> = challenges.values.toList()

    fun byCategory(category: ChallengeCategory): List<Challenge> =
        challenges.values.filter { it.category == category }

    fun get(id: String): Challenge? = challenges[id]

    /**
     * Aktiviert oder deaktiviert eine Challenge.
     * Challenges mit requiresWorldReset werden nicht direkt aktiviert, sondern lösen
     * einen Welt-Reset aus. Nach dem Neustart aktiviert loadState() sie ohne Reset.
     */
    fun setActive(id: String, active: Boolean): Boolean {
        val challenge = challenges[id] ?: return false

        if (active && challenge.requiresWorldReset) {
            // Vor dem Reset speichern, damit die Challenge nach dem Neustart aktiv ist
            saveState(extraActive = id)
            plugin.worldReset.requestReset()
            return true
        }

        if (active) challenge.activate(plugin) else challenge.deactivate()
        saveState()
        return true
    }

    /** Gibt den neuen Wunschzustand zurück, null wenn die ID unbekannt ist. */
    fun toggle(id: String): Boolean? {
        val challenge = challenges[id] ?: return null
        val newState = !challenge.isActive
        setActive(id, newState)
        return newState
    }

    /** Aktiviert beim Serverstart alle gespeicherten Challenges, ohne Welt-Reset. */
    fun loadState() {
        plugin.config.getStringList("challenges.active").forEach { id ->
            challenges[id]?.activate(plugin)
        }
    }

    fun saveState(extraActive: String? = null) {
        val ids = challenges.values.filter { it.isActive }.map { it.id }.toMutableSet()
        extraActive?.let { ids.add(it) }
        plugin.config.set("challenges.active", ids.toList())
        plugin.saveConfig()
    }
}