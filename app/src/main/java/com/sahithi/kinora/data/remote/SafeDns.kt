package com.sahithi.kinora.data.remote

import okhttp3.Dns
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.dnsoverhttps.DnsOverHttps
import java.net.InetAddress
import java.net.UnknownHostException

/**
 * Some internet providers (seen on Indian ISPs) block or redirect TMDB at the DNS level,
 * so the app could not load anything even though the internet worked.
 * This resolver asks Google's and Cloudflare's DNS-over-HTTPS first and only then the
 * system DNS, so TMDB, its images and the sample video work on those networks too.
 */
object SafeDns : Dns {
    private val bootstrapClient = OkHttpClient()

    private val google = DnsOverHttps.Builder()
        .client(bootstrapClient)
        .url("https://dns.google/dns-query".toHttpUrl())
        .bootstrapDnsHosts(InetAddress.getByName("8.8.8.8"), InetAddress.getByName("8.8.4.4"))
        .build()

    private val cloudflare = DnsOverHttps.Builder()
        .client(bootstrapClient)
        .url("https://cloudflare-dns.com/dns-query".toHttpUrl())
        .bootstrapDnsHosts(InetAddress.getByName("1.1.1.1"), InetAddress.getByName("1.0.0.1"))
        .build()

    override fun lookup(hostname: String): List<InetAddress> {
        for (resolver in listOf(google, cloudflare)) {
            try {
                val addresses = resolver.lookup(hostname)
                if (addresses.isNotEmpty()) return addresses
            } catch (_: Exception) {
                // try the next resolver
            }
        }
        return try {
            Dns.SYSTEM.lookup(hostname)
        } catch (e: UnknownHostException) {
            throw e
        }
    }
}
