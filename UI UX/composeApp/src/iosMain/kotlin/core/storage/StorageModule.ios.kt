package core.storage

import core.download.DownloadStorage
import core.download.IosDownloadStorage
import core.extensions.js.HeadlessCloudflareSolver
import core.extensions.js.HeadlessSolver
import core.platform.IosNetworkConnectivityProvider
import core.platform.NetworkConnectivityProvider
import data.db.DatabaseDriverFactory
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformStorageModule: Module = module {
    single { DatabaseDriverFactory() }
    single<KeyValueStorage> { IosKeyValueStorage() }
    single<SecureStorage> { IosSecureStorage() }
    single<DownloadStorage> { IosDownloadStorage(settingsRepository = getOrNull()) }
    single { StorageProvider() }
    single<NetworkConnectivityProvider> { IosNetworkConnectivityProvider() }
    single<HeadlessSolver> { HeadlessCloudflareSolver() }
}
