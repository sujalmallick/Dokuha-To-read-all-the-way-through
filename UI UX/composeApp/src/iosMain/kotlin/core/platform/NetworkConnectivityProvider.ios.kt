package core.platform

import platform.Network.nw_interface_type_wifi
import platform.Network.nw_path_get_status
import platform.Network.nw_path_is_expensive
import platform.Network.nw_path_monitor_create
import platform.Network.nw_path_monitor_set_queue
import platform.Network.nw_path_monitor_set_update_handler
import platform.Network.nw_path_monitor_start
import platform.Network.nw_path_status_satisfied
import platform.Network.nw_path_uses_interface_type
import platform.darwin.DISPATCH_QUEUE_PRIORITY_BACKGROUND
import platform.darwin.dispatch_get_global_queue
import kotlin.concurrent.Volatile

class IosNetworkConnectivityProvider : NetworkConnectivityProvider {
    @Volatile
    private var hasInitialPath: Boolean = false

    @Volatile
    private var lastIsWifi: Boolean = false

    @Suppress("UnusedPrivateProperty") // Keep strong reference so nw_path_monitor callbacks stay active.
    private val monitor = nw_path_monitor_create().also { m ->
        nw_path_monitor_set_update_handler(m) { path ->
            if (path != null) {
                val satisfied = nw_path_get_status(path) == nw_path_status_satisfied
                val isWifi = nw_path_uses_interface_type(path, nw_interface_type_wifi)
                val isExpensive = nw_path_is_expensive(path)
                lastIsWifi = satisfied && isWifi && !isExpensive
                hasInitialPath = true
            }
        }
        nw_path_monitor_set_queue(m, dispatch_get_global_queue(DISPATCH_QUEUE_PRIORITY_BACKGROUND.toLong(), 0u))
        nw_path_monitor_start(m)
    }

    // Avoid falsely blocking downloads with "Waiting for Wi-Fi" before the first path callback arrives.
    override fun isUnmeteredWifi(): Boolean = if (!hasInitialPath) true else lastIsWifi
}
