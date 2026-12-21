package pe.edu.unap.explorepuno.di

import pe.edu.unap.explorepuno.core.session.EncryptedSessionStorage
import pe.edu.unap.explorepuno.core.session.KeystoreTokenCipher
import pe.edu.unap.explorepuno.core.session.SessionStorage
import pe.edu.unap.explorepuno.core.session.TokenCipher
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class SessionModule {
    @Binds
    @Singleton
    abstract fun bindTokenCipher(implementation: KeystoreTokenCipher): TokenCipher

    @Binds
    @Singleton
    abstract fun bindSessionStorage(implementation: EncryptedSessionStorage): SessionStorage
}
