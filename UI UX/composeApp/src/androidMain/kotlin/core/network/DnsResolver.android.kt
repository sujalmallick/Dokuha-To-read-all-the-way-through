package core.network

import java.net.InetAddress

actual fun resolveHostIps(host: String): List<String> {
    return runCatching {
        InetAddress.getAllByName(host).mapNotNull { it.hostAddress }
    }.getOrDefault(emptyList())
}
