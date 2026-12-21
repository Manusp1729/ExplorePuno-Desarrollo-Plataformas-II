package pe.edu.unap.explorepuno

import android.app.Application
import pe.edu.unap.explorepuno.core.common.dispatcher.ApplicationScope
import pe.edu.unap.explorepuno.data.sync.DemoDataInitializer
import pe.edu.unap.explorepuno.data.sync.StartupSyncCoordinator
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Application entry point for the RoamReady dependency graph. */
@HiltAndroidApp
class RoamReadyApp : Application() {
    @Inject lateinit var demoDataInitializer: DemoDataInitializer
    @Inject lateinit var startupSyncCoordinator: StartupSyncCoordinator
    @Inject @ApplicationScope lateinit var applicationScope: CoroutineScope

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            demoDataInitializer.seedIfFirstLaunch()
            startupSyncCoordinator.syncIfNeeded()
        }
    }
}
