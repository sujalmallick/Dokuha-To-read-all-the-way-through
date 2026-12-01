package core.platform

/**
 * Reports whether the device currently has an unmetered Wi-Fi connection.
 */
fun interface NetworkConnectivityProvider {
    fun isUnmeteredWifi(): Boolean
}
