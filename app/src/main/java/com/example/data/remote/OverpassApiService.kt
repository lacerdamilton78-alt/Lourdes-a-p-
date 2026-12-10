package com.example.data.remote

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class OverpassResponse(
  val elements: List<OverpassElement> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class OverpassElement(
  val id: Long = 0L,
  val type: String = "node",
  val lat: Double? = null,
  val lon: Double? = null,
  val tags: Map<String, String>? = null,
)

interface OverpassApiService {
  @FormUrlEncoded
  @POST("api/interpreter")
  suspend fun queryAccessibilityNodes(@Field("data") query: String): OverpassResponse

  companion object {
    fun create(): OverpassApiService {
      val logging = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
      }
      val client = OkHttpClient.Builder()
        .addInterceptor { chain ->
          val req = chain.request().newBuilder()
            .header("User-Agent", "LourdesAPe-AccessibilityApp/1.0")
            .build()
          chain.proceed(req)
        }
        .addInterceptor(logging)
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

      val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

      return Retrofit.Builder()
        .baseUrl("https://overpass-api.de/")
        .client(client)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OverpassApiService::class.java)
    }
  }
}
