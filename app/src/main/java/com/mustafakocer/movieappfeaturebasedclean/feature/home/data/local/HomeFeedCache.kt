package com.mustafakocer.movieappfeaturebasedclean.feature.home.data.local

import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.HomeDto
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/** Keeps the last Discover feed per key, so the screen has something to show offline. */
class HomeFeedCache(
    private val directory: File,
    private val json: Json,
) {
    suspend fun read(key: String): HomeDto? = withContext(Dispatchers.IO) {
        runCatching { json.decodeFromString<HomeDto>(File(directory, "$key.json").readText()) }.getOrNull()
    }

    suspend fun write(key: String, feed: HomeDto) {
        withContext(Dispatchers.IO) {
            runCatching {
                directory.mkdirs()
                File(directory, "$key.json").writeText(json.encodeToString(feed))
            }
        }
    }

    suspend fun clear() {
        withContext(Dispatchers.IO) { directory.deleteRecursively() }
    }
}
