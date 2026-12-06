package com.kasiel.messenger.core.data.sync

import com.kasiel.messenger.core.data.auth.AuthRepository
import com.kasiel.messenger.core.data.auth.SessionState
import com.kasiel.messenger.core.data.messages.MessageRepository
import com.kasiel.messenger.core.database.KasielDatabase
import com.kasiel.messenger.core.network.RealtimeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Liga o tempo real e a sincronização ao estado de sessão.
 * Ao sair, derruba o socket e limpa o banco local para não vazar mensagens entre contas.
 */
@Singleton
class SessionSync @Inject constructor(
    private val authRepository: AuthRepository,
    private val messageRepository: MessageRepository,
    private val realtime: RealtimeSource,
    private val database: KasielDatabase,
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val started = AtomicBoolean(false)

    fun start() {
        if (!started.compareAndSet(false, true)) return
        scope.launch {
            authRepository.session.collect { session ->
                when (session) {
                    is SessionState.SignedIn -> {
                        realtime.connect()
                        messageRepository.startRealtime()
                    }

                    SessionState.SignedOut -> {
                        realtime.disconnect()
                        messageRepository.stopRealtime()
                        withContext(Dispatchers.IO) { database.clearAllTables() }
                    }

                    SessionState.Loading -> Unit
                }
            }
        }
    }
}
