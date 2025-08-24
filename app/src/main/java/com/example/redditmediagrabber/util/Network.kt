package com.example.redditmediagrabber.util

import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

object Network {
    val client: OkHttpClient = OkHttpClient.Builder()
        .callTimeout(60, TimeUnit.SECONDS)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()
}
