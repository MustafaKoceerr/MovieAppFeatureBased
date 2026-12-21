package com.mustafakocer.movieappfeaturebasedclean.feature.library.data.repository

import com.mustafakocer.core_network.error.ErrorMapper
import com.mustafakocer.movieappfeaturebasedclean.feature.home.data.local.HomeFeedCache
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.api.BackendApi
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.local.dao.LibraryDao
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.GoogleSignInDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.Account
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow

@Singleton
class AccountRepository @Inject constructor(
    private val api: BackendApi,
    private val session: BackendSession,
    private val dao: LibraryDao,
    private val homeFeedCache: HomeFeedCache,
    private val libraryRepository: LibraryRepository,
) {
    /** The Google account the user is signed in with, or null while the account is anonymous. */
    val account: Flow<Account?> = session.account

    /**
     * Links the account on this device to the Google account [idToken] belongs to. If that Google
     * account was used on another device, the server merges the two libraries, so the library is
     * loaded again. Throws [com.mustafakocer.core_domain.exception.AppException] on failure.
     */
    suspend fun signInWithGoogle(idToken: String) {
        val answer = mappingErrors { session.call { api.linkGoogle(it, GoogleSignInDto(idToken)) } }
        session.signedIn(answer.token, Account(email = answer.user?.email, name = answer.user?.name))
        homeFeedCache.clear()
        // The sign-in itself worked; a failed reload is repaired the next time My List opens.
        runCatching { libraryRepository.refresh() }.onFailure { if (it is CancellationException) throw it }
    }

    /**
     * Forgets the account on this device. What is stored on the server stays there for the next
     * sign-in; the next call the app makes starts a new anonymous account.
     */
    suspend fun signOut() {
        session.signOut()
        dao.replaceAll(emptyList())
        homeFeedCache.clear()
    }

    /**
     * Deletes the account and everything the server stores about the user, then the copies on the
     * device. Nothing on the device is touched if the server could not be reached. Throws
     * [com.mustafakocer.core_domain.exception.AppException] on failure.
     */
    suspend fun deleteAccount() {
        mappingErrors { session.call { api.deleteAccount(it) } }
        signOut()
    }

    private suspend fun <T> mappingErrors(block: suspend () -> T): T = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        throw ErrorMapper.mapThrowableToAppException(e)
    }
}
