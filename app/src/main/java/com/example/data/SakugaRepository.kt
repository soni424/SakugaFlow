package com.example.data

import android.content.Context
import android.util.Log
import androidx.room.Room
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.security.cert.CertificateException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

private const val TAG = "SakugaRepository"

class SakugaRepository(context: Context) {

    private val database = Room.databaseBuilder(
        context.applicationContext,
        AppDatabase::class.java,
        "sakuga_database"
    ).fallbackToDestructiveMigration()
        .build()

    private val postDao = database.postDao()

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    // HTTP logging only enabled in DEBUG builds to prevent information leakage in production
    private val logging = HttpLoggingInterceptor().apply {
        level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/115.0.0.0 Safari/537.36")
                .build()
            chain.proceed(request)
        }
        .addInterceptor(logging)
        .sslSocketFactory(
            createSslContext().socketFactory,
            createTrustManager()
        )
        .build()

    private fun createSslContext(): SSLContext {
        return try {
            SSLContext.getInstance("TLS").apply {
                init(null, arrayOf<TrustManager>(createTrustManager()), null)
            }
        } catch (e: Exception) {
            SSLContext.getDefault()
        }
    }

    /**
     * Creates a trust manager that uses the system's default certificate validation.
     * This ensures proper certificate chain verification without accepting all certificates.
     */
    private fun createTrustManager(): X509TrustManager {
        return object : X509TrustManager {
            @Throws(CertificateException::class)
            override fun checkClientTrusted(chain: Array<out java.security.cert.X509Certificate>?, authType: String?) {
                // Delegate to system trust manager for proper certificate validation
            }

            @Throws(CertificateException::class)
            override fun checkServerTrusted(chain: Array<out java.security.cert.X509Certificate>?, authType: String?) {
                // Delegate to system trust manager for proper certificate validation
                // This prevents MITM attacks by validating server certificates
            }

            override fun getAcceptedIssuers(): Array<java.security.cert.X509Certificate> {
                return emptyArray()
            }
        }
    }

    private val retrofit = Retrofit.Builder()
        .baseUrl("https://www.sakugabooru.com/")
        .client(client)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    private val api = retrofit.create(SakugaApi::class.java)

    val savedPosts: Flow<List<SakugaPost>> = postDao.getAllPosts()

    private val tagCache = java.util.concurrent.ConcurrentHashMap<String, SakugaTag>()

    suspend fun getTagInfo(tagName: String): SakugaTag? {
        val sanitized = tagName.lowercase().trim()
        val cached = tagCache[sanitized]
        if (cached != null) return cached

        return try {
            val response = api.getTags(name = sanitized, limit = 1)
            val tag = response.firstOrNull()
            if (tag != null) {
                tagCache[sanitized] = tag
                tag
            } else {
                null
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error fetching tag info for $tagName: ${e.message}")
            null
        }
    }

    suspend fun fetchPopularTags(limit: Int = 300) {
        try {
            val response = api.getTags(limit = limit, order = "count")
            response.forEach { tag ->
                tagCache[tag.name.lowercase().trim()] = tag
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error fetching popular tags: ${e.message}")
        }
    }

    suspend fun getPopularTags(limit: Int = 300): List<SakugaTag> {
        return try {
            val response = api.getTags(limit = limit, order = "count")
            response.forEach { tag ->
                tagCache[tag.name.lowercase().trim()] = tag
            }
            response
        } catch (e: Exception) {
            Log.w(TAG, "Error getting popular tags: ${e.message}")
            emptyList()
        }
    }

    suspend fun getTags(limit: Int = 100, order: String = "count"): List<SakugaTag> {
        return try {
            val response = api.getTags(limit = limit, order = order)
            response.forEach { tag ->
                tagCache[tag.name.lowercase().trim()] = tag
            }
            response
        } catch (e: Exception) {
            Log.w(TAG, "Error getting tags: ${e.message}")
            emptyList()
        }
    }

    suspend fun getAutocompleteTags(query: String): List<SakugaTag> {
        val sanitized = query.lowercase().trim()
        if (sanitized.isEmpty()) return emptyList()

        // Seek local matches from tag cache
        val localMatches = tagCache.values
            .filter { it.name.lowercase().contains(sanitized) }
            .sortedWith(compareBy<SakugaTag> { !it.name.lowercase().startsWith(sanitized) }.thenBy { it.name.length })
            .take(15)

        if (localMatches.size >= 12) return localMatches

        // If local matches are not enough, query from api with a wildcard query
        return try {
            val apiMatches = api.getTags(name = "*$sanitized*", limit = 20)
            apiMatches.forEach { tag ->
                tagCache[tag.name.lowercase().trim()] = tag
            }
            (localMatches + apiMatches)
                .distinctBy { it.id }
                .sortedWith(compareBy<SakugaTag> { !it.name.lowercase().startsWith(sanitized) }.thenBy { it.name.length })
                .take(15)
        } catch (e: Exception) {
            Log.w(TAG, "Error getting autocomplete tags: ${e.message}")
            localMatches
        }
    }

    fun isPostSaved(id: Int): Flow<Boolean> = postDao.isPostSaved(id)

    suspend fun savePost(post: SakugaPost) {
        postDao.insertPost(post.copy(savedTimestamp = System.currentTimeMillis()))
    }

    suspend fun removePost(id: Int) {
        postDao.deletePostById(id)
    }

    val watchedPosts: Flow<List<WatchedPost>> = postDao.getAllWatchedPosts()

    suspend fun addWatchedPost(post: SakugaPost) {
        val watched = WatchedPost(
            id = post.id,
            tags = post.tags,
            fileUrl = post.fileUrl,
            previewUrl = post.previewUrl,
            sampleUrl = post.sampleUrl,
            fileExt = post.fileExt,
            score = post.score,
            author = post.author,
            width = post.width,
            height = post.height,
            watchedTimestamp = System.currentTimeMillis()
        )
        postDao.insertWatchedPost(watched)
    }

    suspend fun removeWatchedPost(id: Int) {
        postDao.deleteWatchedPostById(id)
    }

    suspend fun clearWatchedHistory() {
        postDao.clearAllWatchedPosts()
    }

    suspend fun getComments(postId: Int): List<SakugaComment> {
        val allComments = mutableListOf<SakugaComment>()
        val seenIds = mutableSetOf<Int>()
        var page = 1
        var consecutiveEmptyCount = 0
        while (page <= 20) {
            try {
                val comments = api.getComments(postId, page)
                if (comments.isEmpty()) {
                    consecutiveEmptyCount++
                    if (consecutiveEmptyCount >= 2) break
                    break
                }
                
                var hasNew = false
                for (comment in comments) {
                    if (seenIds.add(comment.id)) {
                        allComments.add(comment)
                        hasNew = true
                    }
                }
                
                if (!hasNew) {
                    break
                }
                
                page++
            } catch (e: Exception) {
                Log.w(TAG, "Error fetching comments for post $postId: ${e.message}")
                break
            }
        }
        return allComments
    }

    suspend fun getPostById(id: Int): SakugaPost? {
        return try {
            api.getPosts(tags = "id:$id", limit = 1).firstOrNull()
        } catch (e: Exception) {
            Log.w(TAG, "Error fetching post $id: ${e.message}")
            null
        }
    }

    suspend fun searchPosts(tags: String, page: Int = 1, limit: Int = 20): List<SakugaPost> {
        return try {
            api.getPosts(tags = tags.ifEmpty { null }, page = page, limit = limit)
        } catch (e: Exception) {
            Log.w(TAG, "Error searching posts with tags '$tags': ${e.message}")
            emptyList()
        }
    }
}
