package core.platform

/**
 * Reads and clears the last persisted uncaught crash trace (when supported by the platform).
 */
expect object DebugCrashStore {
    fun getLastCrash(): String?
    fun clearLastCrash()
}
