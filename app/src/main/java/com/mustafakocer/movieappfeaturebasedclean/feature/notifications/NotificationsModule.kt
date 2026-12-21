package com.mustafakocer.movieappfeaturebasedclean.feature.notifications

import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.repository.LibraryRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class NotificationsModule {

    @Binds
    abstract fun bindScheduler(scheduler: WorkManagerUpcomingScheduler): UpcomingScheduler

    @Binds
    abstract fun bindPoster(poster: AndroidUpcomingNotificationPoster): UpcomingNotificationPoster

    companion object {
        @Provides
        fun provideUpcomingSource(libraryRepository: LibraryRepository): UpcomingSource =
            UpcomingSource { libraryRepository.getUpcoming() }
    }
}
