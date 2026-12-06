package core.platform

import android.content.Context
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

actual object DebugCrashStore : KoinComponent {
    private val context: Context by inject()

    actual fun getLastCrash(): String? = runCatching {
        context.getSharedPreferences("dokuha_crash", Context.MODE_PRIVATE)
            .getString("last_crash", null)
            ?.takeIf { it.isNotBlank() }
    }.getOrNull()

    actual fun clearLastCrash() {
        runCatching {
            context.getSharedPreferences("dokuha_crash", Context.MODE_PRIVATE)
                .edit()
                .remove("last_crash")
                .apply()
        }
    }
}
