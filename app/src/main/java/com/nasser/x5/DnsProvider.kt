package com.nasser.x5

enum class DnsTransport { DOH, DOT }

data class DnsProvider(
    val id: String,
    val title: String,
    val host: String,
    val transport: DnsTransport,
    val path: String = "/dns-query",
    val port: Int = if (transport == DnsTransport.DOT) 853 else 443,
    val description: String
)

object DnsProviders {
    val all = listOf(
        DnsProvider("cloudflare-doh", "Cloudflare DoH", "cloudflare-dns.com", DnsTransport.DOH, description = "DNS over HTTPS · Cloudflare"),
        DnsProvider("google-doh", "Google DoH", "dns.google", DnsTransport.DOH, path = "/dns-query", description = "DNS over HTTPS · Google"),
        DnsProvider("quad9-doh", "Quad9 DoH", "dns.quad9.net", DnsTransport.DOH, description = "DNS over HTTPS · Quad9"),
        DnsProvider("mullvad-doh", "Mullvad DoH", "dns.mullvad.net", DnsTransport.DOH, description = "DNS over HTTPS · Mullvad"),
        DnsProvider("adguard-doh", "AdGuard DoH", "dns.adguard-dns.com", DnsTransport.DOH, description = "DNS over HTTPS · AdGuard"),
        DnsProvider("cloudflare-dot", "Cloudflare DoT", "cloudflare-dns.com", DnsTransport.DOT, description = "DNS over TLS · Cloudflare"),
        DnsProvider("google-dot", "Google DoT", "dns.google", DnsTransport.DOT, description = "DNS over TLS · Google"),
        DnsProvider("quad9-dot", "Quad9 DoT", "dns.quad9.net", DnsTransport.DOT, description = "DNS over TLS · Quad9"),
        DnsProvider("adguard-dot", "AdGuard DoT", "dns.adguard-dns.com", DnsTransport.DOT, description = "DNS over TLS · AdGuard")
    )
}
