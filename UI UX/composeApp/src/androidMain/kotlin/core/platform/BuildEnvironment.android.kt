package core.platform

import io.panel.reader.BuildConfig

actual object BuildEnvironment {
    actual val isDebug: Boolean = BuildConfig.DEBUG
}
