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
    fun supportsAllConfiguredProvidersUsingEncryptedTransports() {
        assertTrue(DnsProviders.all.isNotEmpty())
        assertTrue(DnsProviders.all.all { it.transport == DnsTransport.DOH || it.transport == DnsTransport.DOT })
        assertEquals(9, DnsProviders.all.size)
    }
}
