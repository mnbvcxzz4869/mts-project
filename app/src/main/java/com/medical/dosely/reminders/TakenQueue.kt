package com.medical.dosely.reminders

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.medical.dosely.data.remote.SupabaseClientProvider
import com.medical.dosely.data.remote.SupabaseRepositoryProvider
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.CancellationException
import java.time.Instant

object TakenQueue {
    private fun prefs(context: Context) =
        context.getSharedPreferences("taken_queue", Context.MODE_PRIVATE)

    fun add(context: Context, id: String) {
        prefs(context).edit().putLong(id, System.currentTimeMillis()).apply()
        upload(context)
    }

    fun all(context: Context): Map<String, Long> =
        prefs(context).all.mapValues { it.value as Long }

    fun remove(context: Context, id: String) {
        prefs(context).edit().remove(id).apply()
    }

    fun upload(context: Context) {
        if (all(context).isEmpty()) return
        val request = OneTimeWorkRequestBuilder<TakenUploadWorker>()
            .setConstraints(
                Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork("upload_taken", ExistingWorkPolicy.REPLACE, request)
    }
}

class TakenUploadWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = try {
        val supabase = SupabaseClientProvider.client
        supabase.auth.awaitInitialization()
        val token = supabase.auth.currentAccessTokenOrNull() ?: error("Not signed in")
        val repository = SupabaseRepositoryProvider.homeRepository

        TakenQueue.all(applicationContext).forEach { (id, at) ->
            repository.markTaken(listOf(id), Instant.ofEpochMilli(at))
            TakenQueue.remove(applicationContext, id)
        }
        Result.success()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e("Reminders", "Upload failed, will retry", e)
        Result.retry()
    }
}