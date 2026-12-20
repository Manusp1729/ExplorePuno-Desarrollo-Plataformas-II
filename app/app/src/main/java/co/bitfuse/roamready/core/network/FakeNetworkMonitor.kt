package co.bitfuse.roamready.core.network

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FakeNetworkMonitor @Inject constructor() : NetworkMonitor {
    private val onlineState = MutableStateFlow(true)

    override val isOnline = onlineState.asStateFlow()

    fun setOnline(isOnline: Boolean) {
        onlineState.value = isOnline
    }
}
