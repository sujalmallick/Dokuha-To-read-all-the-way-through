package core.network

import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.CPointerVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.pointed
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.toKString
import kotlinx.cinterop.value
import platform.darwin.inet_ntop
import platform.posix.AF_INET
import platform.posix.AF_INET6
import platform.posix.AF_UNSPEC
import platform.posix.addrinfo
import platform.posix.freeaddrinfo
import platform.posix.getaddrinfo
import platform.posix.sockaddr_in
import platform.posix.sockaddr_in6

private const val IP_ADDR_BUF_LEN = 64

@OptIn(ExperimentalForeignApi::class)
actual fun resolveHostIps(host: String): List<String> = memScoped {
    val hints = alloc<addrinfo>().apply {
        ai_family = AF_UNSPEC
    }
    val resultPtr = alloc<CPointerVar<addrinfo>>()
    if (getaddrinfo(host, null, hints.ptr, resultPtr.ptr) != 0) {
        return emptyList()
    }
    val results = mutableListOf<String>()
    try {
        var current = resultPtr.value
        val buf = allocArray<ByteVar>(IP_ADDR_BUF_LEN)
        while (current != null) {
            val info = current.pointed
            val addr = info.ai_addr
            if (addr != null) {
                when (info.ai_family) {
                    AF_INET -> {
                        val sin = addr.reinterpret<sockaddr_in>().pointed
                        if (inet_ntop(AF_INET, sin.sin_addr.ptr, buf, IP_ADDR_BUF_LEN.toUInt()) != null) {
                            results.add(buf.toKString())
                        }
                    }
                    AF_INET6 -> {
                        val sin6 = addr.reinterpret<sockaddr_in6>().pointed
                        if (inet_ntop(AF_INET6, sin6.sin6_addr.ptr, buf, IP_ADDR_BUF_LEN.toUInt()) != null) {
                            results.add(buf.toKString())
                        }
                    }
                }
            }
            current = info.ai_next
        }
    } finally {
        freeaddrinfo(resultPtr.value)
    }
    results.distinct()
}
