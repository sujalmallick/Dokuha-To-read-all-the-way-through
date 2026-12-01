package core.logging

import okio.FileSystem
import okio.Path

/**
 * Multiplatform contract for resolving application log directory, filesystem access, and sharing log files.
 */
expect object PlatformLogger {
    val fileSystem: FileSystem
    fun getLogDirectory(): Path
    fun shareLogFile(filePath: Path)
}
