package core.platform

actual object DebugCrashStore {
    actual fun getLastCrash(): String? = null
    actual fun clearLastCrash() = Unit
}
