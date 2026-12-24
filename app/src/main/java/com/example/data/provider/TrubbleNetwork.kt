package com.example.data.provider

import android.annotation.SuppressLint
import com.example.util.AppLogger
import java.net.Inet4Address
import java.net.InetAddress
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request

/**
 * Carrier-resilient shared OkHttp factory with HTTP/2, connection pooling, and IPv4-first DNS
 * sorting (preserving IPv6 fallback on NAT64-only 4G/5G networks).
 *
 * All network clients derive from [sharedClient] so sockets, DNS, and dispatcher threads
 * are reused app-wide for fast song starts and low memory overhead.
 */
object TrubbleNetwork {
    private const val TAG = "TrubbleNetwork"
    private val sharedConnectionPool = ConnectionPool(12, 5, TimeUnit.MINUTES)
    private val sharedDispatcher = Dispatcher().apply {
        maxRequests = 64
        maxRequestsPerHost = 12
    }

    /**
     * Prefers IPv4 (`Inet4Address`) ahead of IPv6 (`Inet6Address`) while retaining IPv6 addresses
     * as fallback so IPv6-only mobile carriers continue to work without DNS failures.
     */
    val ipv4PreferredDns: Dns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            val all = Dns.SYSTEM.lookup(hostname)
            val ipv4 = all.filterIsInstance<Inet4Address>()
            val ipv6 = all.filter { it !is Inet4Address }
            return if (ipv4.isNotEmpty()) ipv4 + ipv6 else all
        }
    }

    /**
     * Single shared HTTP/2 OkHttpClient reused across InnerTube, Coil, LRCLIB, downloads, and probes.
     */
    val sharedClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(ipv4PreferredDns)
            .dispatcher(sharedDispatcher)
            .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
            .connectionPool(sharedConnectionPool)
            .connectTimeout(10L, TimeUnit.SECONDS)
            .readTimeout(15L, TimeUnit.SECONDS)
            .writeTimeout(15L, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .build()
    }

    fun buildMobileHardenedClient(
        connectTimeoutSec: Long = 10L,
        readTimeoutSec: Long = 15L,
        writeTimeoutSec: Long = 15L,
        retryOnFailure: Boolean = true
    ): OkHttpClient {
        return sharedClient.newBuilder()
            .connectTimeout(connectTimeoutSec, TimeUnit.SECONDS)
            .readTimeout(readTimeoutSec, TimeUnit.SECONDS)
            .writeTimeout(writeTimeoutSec, TimeUnit.SECONDS)
            .retryOnConnectionFailure(retryOnFailure)
            .build()
    }

    /**
     * Audio-resolver-only OkHttpClient derived from [sharedClient] with IPv4 preference and
     * relaxed certificate/hostname verification for picky carrier CDNs.
     */
    @SuppressLint("CustomX509TrustManager", "TrustAllX509TrustManager")
    fun buildAudioResolverClient(
        connectTimeoutSec: Long = 12L,
        readTimeoutSec: Long = 12L,
        writeTimeoutSec: Long = 12L,
        retryOnFailure: Boolean = true,
        preferIpv4: Boolean = true
    ): OkHttpClient {
        val builder = sharedClient.newBuilder()
            .dns(if (preferIpv4) ipv4PreferredDns else Dns.SYSTEM)
            .connectTimeout(connectTimeoutSec, TimeUnit.SECONDS)
            .readTimeout(readTimeoutSec, TimeUnit.SECONDS)
            .writeTimeout(writeTimeoutSec, TimeUnit.SECONDS)
            .retryOnConnectionFailure(retryOnFailure)

        runCatching {
            val audioTrustManager = object : X509TrustManager {
                override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
                override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
                override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
            }
            val sslContext = SSLContext.getInstance("TLS").apply {
                init(null, arrayOf<TrustManager>(audioTrustManager), SecureRandom())
            }
            builder.sslSocketFactory(sslContext.socketFactory, audioTrustManager)
            builder.hostnameVerifier(HostnameVerifier { _, _ -> true })
        }.onFailure { err ->
            AppLogger.w(TAG, "Audio resolver TLS fallback setup warning: ${err.message}")
        }

        return builder.build()
    }

    /**
     * Non-blocking DNS + TLS connection pool warm-up for YouTube Music and artwork hosts.
     */
    fun warmUpConnections() {
        val hosts = listOf(
            "https://music.youtube.com/generate_204",
            "https://www.youtube.com/generate_204",
            "https://i.ytimg.com/generate_204",
            "https://redirector.googlevideo.com/generate_204"
        )
        val warmClient = sharedClient.newBuilder()
            .connectTimeout(3L, TimeUnit.SECONDS)
            .readTimeout(3L, TimeUnit.SECONDS)
            .build()
        for (url in hosts) {
            runCatching {
                val req = Request.Builder().url(url).head().build()
                warmClient.newCall(req).execute().use { /* pooled socket warmed */ }
            }
        }
    }
}
