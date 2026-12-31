package com.nasser.x5

import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.URL
import java.security.SecureRandom
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

object DnsProbe {
    private const val TIMEOUT_MS = 8000
    private const val MAX_DNS_RESPONSE = 4096

    data class Result(val provider: String, val transport: DnsTransport, val elapsedMs: Long, val answerCount: Int, val rcode: Int)

    fun test(provider: DnsProvider, domain: String = "example.com"): Result {
        require(domain.length in 1..253 && domain.split('.').all { it.isNotEmpty() && it.length <= 63 }) {
            "اسم النطاق غير صالح"
        }
        val query = buildQuery(domain)
        val started = System.nanoTime()
        val response = when (provider.transport) {
            DnsTransport.DOH -> queryDoh(provider, query)
            DnsTransport.DOT -> queryDot(provider, query)
        }
        val parsed = parseResponse(response, query)
        return Result(provider.title, provider.transport, (System.nanoTime() - started) / 1_000_000, parsed.first, parsed.second)
    }

    internal fun buildQuery(domain: String, id: Int = SecureRandom().nextInt(65536)): ByteArray {
        val out = ArrayList<Byte>()
        fun word(value: Int) { out.add((value ushr 8).toByte()); out.add(value.toByte()) }
        word(id)
        word(0x0100) // recursion desired
        word(1); word(0); word(0); word(0)
        domain.split('.').forEach { label ->
            val bytes = label.toByteArray(Charsets.US_ASCII)
            require(bytes.isNotEmpty() && bytes.size <= 63 && bytes.all { (it.toInt() and 0x80) == 0 }) {
                "اسم النطاق يجب أن يكون ASCII أو Punycode"
            }
            out.add(bytes.size.toByte())
            bytes.forEach { out.add(it) }
        }
        out.add(0.toByte())
        word(1) // A
        word(1) // IN
        return out.toByteArray()
    }

    private fun queryDoh(provider: DnsProvider, query: ByteArray): ByteArray {
        val connection = (URL("https://${provider.host}${provider.path}").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            doOutput = true
            setRequestProperty("Accept", "application/dns-message")
            setRequestProperty("Content-Type", "application/dns-message")
            setFixedLengthStreamingMode(query.size)
        }
        try {
            connection.outputStream.use { it.write(query) }
            val code = connection.responseCode
            if (code !in 200..299) throw IllegalStateException("خادم DoH أعاد HTTP $code")
            val contentType = connection.contentType.orEmpty().substringBefore(';').trim().lowercase()
            if (contentType != "application/dns-message") {
                throw IllegalStateException("نوع استجابة DoH غير متوقع: ${contentType.ifBlank { "غير محدد" }}")
            }
            return connection.inputStream.use { readBounded(it) }
        } finally {
            connection.disconnect()
        }
    }

    private fun queryDot(provider: DnsProvider, query: ByteArray): ByteArray {
        val socket = (SSLSocketFactory.getDefault() as SSLSocketFactory).createSocket() as SSLSocket
        try {
            socket.soTimeout = TIMEOUT_MS
            socket.sslParameters = socket.sslParameters.apply { endpointIdentificationAlgorithm = "HTTPS" }
            socket.connect(InetSocketAddress(provider.host, provider.port), TIMEOUT_MS)
            socket.startHandshake()
            val output = DataOutputStream(socket.getOutputStream())
            output.writeShort(query.size)
            output.write(query)
            output.flush()
            val input = DataInputStream(socket.getInputStream())
            val length = input.readUnsignedShort()
            if (length !in 12..MAX_DNS_RESPONSE) throw IllegalStateException("حجم رد DoT غير صالح")
            return ByteArray(length).also { input.readFully(it) }
        } finally {
            socket.close()
        }
    }

    private fun readBounded(input: java.io.InputStream): ByteArray {
        val output = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(1024)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (output.size() + count > MAX_DNS_RESPONSE) throw IllegalStateException("استجابة DNS أكبر من الحد المسموح")
            output.write(buffer, 0, count)
        }
        return output.toByteArray()
    }

    private fun parseResponse(response: ByteArray, query: ByteArray): Pair<Int, Int> {
        if (response.size < 12) throw IllegalStateException("استجابة DNS ناقصة")
        val id = ((response[0].toInt() and 0xff) shl 8) or (response[1].toInt() and 0xff)
        val expectedId = ((query[0].toInt() and 0xff) shl 8) or (query[1].toInt() and 0xff)
        if (id != expectedId) throw IllegalStateException("معرّف استجابة DNS لا يطابق الطلب")
        val flags = ((response[2].toInt() and 0xff) shl 8) or (response[3].toInt() and 0xff)
        if ((flags and 0x8000) == 0) throw IllegalStateException("الرد ليس استجابة DNS")
        if ((flags and 0x0200) != 0) throw IllegalStateException("استجابة DNS مبتورة")
        val answers = ((response[6].toInt() and 0xff) shl 8) or (response[7].toInt() and 0xff)
        return answers to (flags and 0x000f)
    }
}
