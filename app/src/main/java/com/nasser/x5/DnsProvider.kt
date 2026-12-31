package com.nasser.x5

enum class DnsTransport { DOH, DOT }

data class DnsProvider(
    val id: String,
    val title: String,
    val endpoint: String,
    val description: String,
    val transport: DnsTransport = DnsTransport.DOH,
    val host: String = endpoint.removePrefix("https://").removePrefix("tls://").substringBefore('/').substringBefore(':'),
    val path: String = endpoint.substringAfter(host, "").substringBefore('?').ifBlank { "/dns-query" },
    val port: Int = if (transport == DnsTransport.DOT) 853 else 443
)

object DnsProviders {
    val all = listOf(
        DnsProvider("cloudflare-doh", "Cloudflare DoH", "https://cloudflare-dns.com/dns-query", "DNS over HTTPS · Cloudflare"),
        DnsProvider("google-doh", "Google DoH", "https://dns.google/dns-query", "DNS over HTTPS · Google"),
        DnsProvider("quad9-doh", "Quad9 DoH", "https://dns.quad9.net/dns-query", "DNS over HTTPS · Quad9"),
        DnsProvider("mullvad-doh", "Mullvad DoH", "https://dns.mullvad.net/dns-query", "DNS over HTTPS · Mullvad"),
        DnsProvider("adguard-doh", "AdGuard DoH", "https://dns.adguard-dns.com/dns-query", "DNS over HTTPS · AdGuard"),
        DnsProvider("cloudflare-dot", "Cloudflare DoT", "tls://cloudflare-dns.com:853", "DNS over TLS · Cloudflare", DnsTransport.DOT),
        DnsProvider("google-dot", "Google DoT", "tls://dns.google:853", "DNS over TLS · Google", DnsTransport.DOT),
        DnsProvider("quad9-dot", "Quad9 DoT", "tls://dns.quad9.net:853", "DNS over TLS · Quad9", DnsTransport.DOT),
        DnsProvider("adguard-dot", "AdGuard DoT", "tls://dns.adguard-dns.com:853", "DNS over TLS · AdGuard", DnsTransport.DOT)
    )
}
