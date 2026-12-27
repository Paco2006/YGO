package com.duelscan.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@Serializable
data class SetInfoDto(
    val id: Long,
    val name: String,
    @SerialName("set_name") val setName: String = "",
    @SerialName("set_code") val setCode: String = "",
    @SerialName("set_rarity") val setRarity: String = "",
    @SerialName("set_price") val setPrice: String? = null,
)

@Serializable
data class CardInfoResponse(val data: List<CardDto> = emptyList())

@Serializable
data class CardDto(
    val id: Long,
    val name: String,
    @SerialName("name_en") val nameEn: String? = null,
    val type: String = "",
    val desc: String = "",
    @SerialName("card_sets") val sets: List<CardSetDto> = emptyList(),
    @SerialName("card_images") val images: List<CardImageDto> = emptyList(),
    @SerialName("card_prices") val prices: List<CardPriceDto> = emptyList(),
)

@Serializable
data class CardSetDto(
    @SerialName("set_name") val setName: String = "",
    @SerialName("set_code") val setCode: String = "",
    @SerialName("set_rarity") val setRarity: String = "",
    @SerialName("set_price") val setPrice: String? = null,
)

@Serializable
data class CardImageDto(val id: Long = 0, @SerialName("image_url") val url: String = "")

@Serializable
data class CardPriceDto(
    @SerialName("cardmarket_price") val cardmarket: String? = null,
    @SerialName("tcgplayer_price") val tcgplayer: String? = null,
    @SerialName("ebay_price") val ebay: String? = null,
)

interface YgoApi {
    @GET("cardsetsinfo.php")
    suspend fun setInfo(@Query("setcode") setCode: String): SetInfoDto

    @GET("cardinfo.php")
    suspend fun cardById(@Query("id") id: Long): CardInfoResponse

    @GET("cardinfo.php")
    suspend fun cardsByName(@Query("fname") name: String, @Query("language") language: String? = null): CardInfoResponse

    companion object {
        /** Spaces requests 60 ms apart, safely below the 20 per second limit. */
        private class RateLimiter : Interceptor {
            private var next = 0L
            override fun intercept(chain: Interceptor.Chain): okhttp3.Response {
                val wait = synchronized(this) {
                    val now = System.currentTimeMillis()
                    val slot = maxOf(now, next)
                    next = slot + 60
                    slot - now
                }
                if (wait > 0) Thread.sleep(wait)
                return chain.proceed(chain.request())
            }
        }

        fun create(): YgoApi {
            val client = OkHttpClient.Builder()
                .addInterceptor(RateLimiter())
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .build()
            val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }
            return Retrofit.Builder()
                .baseUrl("https://db.ygoprodeck.com/api/v7/")
                .client(client)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(YgoApi::class.java)
        }
    }
}
