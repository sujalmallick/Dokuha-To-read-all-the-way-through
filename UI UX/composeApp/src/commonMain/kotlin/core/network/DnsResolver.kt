package core.network

/**
 * Resolves [host] to a list of IP address strings for outbound SSRF checks.
 * Returns an empty list if resolution fails or is unavailable.
 */
expect fun resolveHostIps(host: String): List<String>
