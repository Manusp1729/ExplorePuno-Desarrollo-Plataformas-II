package pe.edu.unap.explorepuno.core.network

import kotlinx.coroutines.flow.Flow

interface NetworkMonitor {
    val isOnline: Flow<Boolean>
}

class OfflineException : IllegalStateException("No network connection")
