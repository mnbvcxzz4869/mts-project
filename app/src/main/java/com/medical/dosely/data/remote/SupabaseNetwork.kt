package com.medical.dosely.data.remote

import com.medical.dosely.BuildConfig
import com.medical.dosely.data.repository.HomeRepository
import com.squareup.moshi.Moshi
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

fun provideSupabaseApi(
    supabaseUrl: String,
    anonKey: String,
    accessToken: () -> String?
): SupabaseApi {
    val client = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val token = accessToken() ?: anonKey
            val request = chain.request()
                .newBuilder()
                .header("apikey", anonKey)
                .header("Authorization", "Bearer $token")
                .build()
            chain.proceed(request)
        }
        .build()

    return Retrofit.Builder()
        .baseUrl("$supabaseUrl/rest/v1/")
        .client(client)
        .addConverterFactory(MoshiConverterFactory.create(Moshi.Builder().build()))
        .build()
        .create(SupabaseApi::class.java)
}

object SupabaseRepositoryProvider {
    private val _dataVersion = MutableStateFlow(0)
    val dataVersion: StateFlow<Int> = _dataVersion.asStateFlow()

    @Volatile
    private var cachedUserId: String? = null
    @Volatile
    private var cachedProfileId: String? = null

    fun notifyDataChanged() {
        _dataVersion.value += 1
    }

    fun clearSessionCache() {
        cachedUserId = null
        cachedProfileId = null
    }

    suspend fun getOrFetchProfileId(userId: String): String? {
        if (cachedUserId == userId && cachedProfileId != null) {
            return cachedProfileId
        }
        val fetched = homeRepository.getProfileIdForUser(userId)
        if (fetched != null) {
            cachedUserId = userId
            cachedProfileId = fetched
        }
        return fetched
    }

    val api: SupabaseApi by lazy {
        provideSupabaseApi(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            anonKey = BuildConfig.SUPABASE_KEY,
            accessToken = { SupabaseClientProvider.client.auth.currentAccessTokenOrNull() }
        )
    }

    val homeRepository: HomeRepository by lazy {
        HomeRepository(api)
    }
}
