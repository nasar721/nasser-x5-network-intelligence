package com.nasser.x5

data class DnsProvider(val id: String, val title: String, val endpoint: String, val description: String)

object DnsProviders {
    val all = listOf(
        DnsProvider("cloudflare", "Cloudflare", "https://cloudflare-dns.com/dns-query", "DNS over HTTPS · 1.1.1.1"),
        DnsProvider("google", "Google Public DNS", "https://dns.google/resolve", "DNS over HTTPS · 8.8.8.8")
    )
}
