package com.example.myapplication.data.model

import com.google.gson.annotations.SerializedName

data class PlatformList(val results: List<WatchProvider>)

data class WatchProviderResponse(
    val id: Int,
    val results: Map<String, WatchProviderCountryResult>?
)

data class WatchProviderCountryResult(
    val link: String?,
    val flatrate: List<WatchProvider>?,
    val rent: List<WatchProvider>?,
    val buy: List<WatchProvider>?,
    val free: List<WatchProvider>? = null,
    val ads: List<WatchProvider>? = null
) {
    fun providers() = listOfNotNull(flatrate, free, ads, rent, buy)
        .flatten().distinctBy { it.providerId }
}

data class WatchProvider(
    @SerializedName("provider_id")
    val providerId: Int,
    @SerializedName("provider_name")
    val providerName: String,
    @SerializedName("logo_path")
    val logoPath: String?
)
