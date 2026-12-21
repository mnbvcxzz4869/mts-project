package com.medical.dosely.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.medical.dosely.BuildConfig
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class LabelScan(
    val name: String? = null,
    val genericName: String? = null,
    val form: String? = null,
    val strength: String? = null,
    val instructions: String? = null,
    val timesPerDay: Int? = null,
    val quantity: Int? = null,
    val expiry: String? = null
)

@JsonClass(generateAdapter = true)
data class FoodCheck(val known: Boolean, val warnings: List<String>)

object LabelScanner {
    private val foodAdapter = Moshi.Builder().build().adapter(FoodCheck::class.java)
    private val http = OkHttpClient.Builder().readTimeout(60, TimeUnit.SECONDS).build()
    private val adapter = Moshi.Builder().build().adapter(LabelScan::class.java)

    suspend fun scan(context: Context, uri: Uri): LabelScan = withContext(Dispatchers.IO) {
        val text = call(JSONObject().put("image", toBase64Jpeg(context, uri)))
        adapter.fromJson(text) ?: error("Empty result")
    }

    suspend fun checkFood(
        medicine: String,
        allergies: List<String> = emptyList(),
        conditions: List<String> = emptyList()
    ): FoodCheck = withContext(Dispatchers.IO) {
        val payload = JSONObject().put("medicine", medicine)
        if (allergies.isNotEmpty()) payload.put("allergies", JSONArray(allergies))
        if (conditions.isNotEmpty()) payload.put("conditions", JSONArray(conditions))
        foodAdapter.fromJson(call(payload)) ?: error("Empty result")
    }

    private fun call(json: JSONObject): String {
        val token = SupabaseClientProvider.client.auth.currentAccessTokenOrNull()
            ?: error("Not signed in")
        val body = json.toString()
        val request = Request.Builder()
            .url("${BuildConfig.SUPABASE_URL}/functions/v1/scan-label")
            .header("apikey", BuildConfig.SUPABASE_KEY)
            .header("Authorization", "Bearer $token")
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()

        return http.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            check(response.isSuccessful) { "Scan failed (${response.code}): $text" }
            text
        }
    }

    // Shrinks large photos so the upload stays small
    private fun toBase64Jpeg(context: Context, uri: Uri): String {
        fun open() = context.contentResolver.openInputStream(uri) ?: error("Can't open image")
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open().use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 2000) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = open().use { BitmapFactory.decodeStream(it, null, options) }
            ?: error("Can't read image")
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }
}
