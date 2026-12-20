package com.mustafakocer.movieappfeaturebasedclean.feature.library.data.repository

import com.mustafakocer.core_network.error.ErrorMapper
import com.mustafakocer.movieappfeaturebasedclean.feature.home.data.local.HomeFeedCache
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.api.BackendApi
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.local.dao.LibraryDao
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException

@Singleton
class AccountRepository @Inject constructor(
    private val api: BackendApi,
    private val session: BackendSession,
    private val dao: LibraryDao,
    private val homeFeedCache: HomeFeedCache,
) {
    /**
     * Deletes the account and everything the server stores about the user, then the copies on the
     * device. Nothing on the device is touched if the server could not be reached. Throws
     * [com.mustafakocer.core_domain.exception.AppException] on failure.
     */
    suspend fun deleteAccount() {
        try {
            session.call { api.deleteAccount(it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw ErrorMapper.mapThrowableToAppException(e)
        }
        session.signOut()
        dao.replaceAll(emptyList())
        homeFeedCache.clear()
    }
}
