package core.storage

import core.download.AndroidDownloadStorage
import core.download.DownloadStorage
import core.extensions.js.HeadlessCloudflareSolver
import core.extensions.js.HeadlessSolver
import core.platform.AndroidNetworkConnectivityProvider
import core.platform.NetworkConnectivityProvider
import data.db.DatabaseDriverFactory
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformStorageModule: Module = module {
    single { DatabaseDriverFactory(androidContext()) }
    single<KeyValueStorage> { AndroidKeyValueStorage(androidContext()) }
    single<SecureStorage> { AndroidSecureStorage(androidContext()) }
    single<DownloadStorage> { AndroidDownloadStorage(androidContext(), settingsRepository = getOrNull()) }
    single { StorageProvider(androidContext()) }
    single<NetworkConnectivityProvider> { AndroidNetworkConnectivityProvider(androidContext()) }
    single<HeadlessSolver> { HeadlessCloudflareSolver(androidContext()) }
}
