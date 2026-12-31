package com.nasser.x5

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DnsProbeTest {
    @Test
    fun buildsStandardDnsAQuery() {
        val query = DnsProbe.buildQuery("example.com", 0x1234)
        assertEquals(29, query.size)
        assertEquals(0x12, query[0].toInt() and 0xff)
        assertEquals(0x34, query[1].toInt() and 0xff)
        assertEquals(1, query[5].toInt() and 0xff)
        assertEquals(1, query[query.size - 3].toInt() and 0xff)
        assertEquals(1, query[query.size - 1].toInt() and 0xff)
    }

    @Test
    fun importsAllUniqueEncryptedProvidersFromV10Pool() {
        assertEquals(61, DnsProviders.all.size)
        assertEquals(61, DnsProviders.all.map { it.endpoint }.distinct().size)
        assertEquals(55, DnsProviders.all.count { it.transport == DnsTransport.DOH })
        assertEquals(6, DnsProviders.all.count { it.transport == DnsTransport.DOT })
        assertTrue(DnsProviders.all.all {
            it.endpoint.startsWith("https://") || it.endpoint.startsWith("tls://")
        })
    }
}
