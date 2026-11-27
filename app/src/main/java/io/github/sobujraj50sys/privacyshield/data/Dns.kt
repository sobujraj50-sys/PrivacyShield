package io.github.sobujraj50sys.privacyshield.data

/**
 * Minimal IPv4 / UDP / DNS packet handling for the on-device filter.
 * Pure Kotlin (no Android types) so it can be unit tested.
 */
class DnsQuery(
    val srcIp: ByteArray,
    val dstIp: ByteArray,
    val srcPort: Int,
    val dstPort: Int,
    /** Raw DNS message (UDP payload). */
    val payload: ByteArray,
    /** Lower-case query name without trailing dot, e.g. "ads.example.com". */
    val name: String,
    /** DNS QTYPE (1 = A, 28 = AAAA, 65 = HTTPS ...). */
    val type: Int,
)

object Dns {
    const val TYPE_A = 1
    const val TYPE_AAAA = 28

    private fun u8(b: ByteArray, i: Int) = b[i].toInt() and 0xFF
    private fun u16(b: ByteArray, i: Int) = (u8(b, i) shl 8) or u8(b, i + 1)

    /** Parses an IPv4 UDP packet carrying a DNS query. Returns null for anything else. */
    fun parseQuery(packet: ByteArray, length: Int): DnsQuery? {
        if (length < 28) return null
        if ((u8(packet, 0) shr 4) != 4) return null
        val ihl = (u8(packet, 0) and 0x0F) * 4
        if (ihl < 20 || length < ihl + 8) return null
        if (u8(packet, 9) != 17) return null // UDP only
        val totalLen = u16(packet, 2).coerceAtMost(length)
        val srcIp = packet.copyOfRange(12, 16)
        val dstIp = packet.copyOfRange(16, 20)
        val srcPort = u16(packet, ihl)
        val dstPort = u16(packet, ihl + 2)
        if (dstPort != 53) return null
        val payloadStart = ihl + 8
        if (totalLen <= payloadStart) return null
        val payload = packet.copyOfRange(payloadStart, totalLen)
        val q = parseQuestion(payload) ?: return null
        return DnsQuery(srcIp, dstIp, srcPort, dstPort, payload, q.first, q.second)
    }

    /** Returns (name, qtype) of the first question, or null if malformed. */
    fun parseQuestion(msg: ByteArray): Pair<String, Int>? {
        if (msg.size < 12) return null
        val flags = u16(msg, 2)
        if (flags and 0x8000 != 0) return null // a response, not a query
        if (u16(msg, 4) < 1) return null
        val end = questionEnd(msg) ?: return null
        val sb = StringBuilder()
        var i = 12
        while (true) {
            val len = u8(msg, i)
            if (len == 0) break
            if (sb.isNotEmpty()) sb.append('.')
            for (k in 1..len) sb.append((msg[i + k].toInt() and 0xFF).toChar())
            i += len + 1
        }
        val type = u16(msg, end - 4)
        return sb.toString().lowercase() to type
    }

    /** Index just after the first question (name + QTYPE + QCLASS). */
    private fun questionEnd(msg: ByteArray): Int? {
        var i = 12
        var labels = 0
        while (true) {
            if (i >= msg.size) return null
            val len = u8(msg, i)
            if (len == 0) { i += 1; break }
            if (len and 0xC0 != 0) return null // no compression in questions
            i += len + 1
            if (++labels > 127) return null
        }
        if (i + 4 > msg.size) return null
        return i + 4
    }

    /**
     * Builds a "blocked" DNS answer: 0.0.0.0 / :: for A / AAAA, NXDOMAIN otherwise.
     */
    fun blockedResponse(query: ByteArray): ByteArray {
        val end = questionEnd(query) ?: return query
        val type = u16(query, end - 4)
        val rdata = when (type) {
            TYPE_A -> ByteArray(4)
            TYPE_AAAA -> ByteArray(16)
            else -> null
        }
        val head = query.copyOfRange(0, end)
        val rd = u8(query, 2) and 0x01
        head[2] = (0x80 or rd).toByte()            // QR=1, opcode=0, RD copied
        head[3] = if (rdata != null) 0x80.toByte() else 0x83.toByte() // RA=1, RCODE 0 or 3
        head[4] = 0; head[5] = 1                   // QDCOUNT = 1
        head[6] = 0; head[7] = if (rdata != null) 1 else 0 // ANCOUNT
        head[8] = 0; head[9] = 0; head[10] = 0; head[11] = 0
        if (rdata == null) return head
        val answer = ByteArray(12 + rdata.size)
        answer[0] = 0xC0.toByte(); answer[1] = 0x0C     // pointer to the question name
        answer[2] = (type shr 8).toByte(); answer[3] = type.toByte()
        answer[4] = 0; answer[5] = 1                    // class IN
        answer[6] = 0; answer[7] = 0; answer[8] = 0x01; answer[9] = 0x2C // TTL 300
        answer[10] = 0; answer[11] = rdata.size.toByte()
        System.arraycopy(rdata, 0, answer, 12, rdata.size)
        return head + answer
    }

    /** Wraps a DNS answer in an IPv4/UDP packet going back to the asking app. */
    fun buildResponsePacket(q: DnsQuery, dnsPayload: ByteArray): ByteArray {
        val total = 20 + 8 + dnsPayload.size
        val p = ByteArray(total)
        p[0] = 0x45
        p[2] = (total shr 8).toByte(); p[3] = total.toByte()
        p[6] = 0x40 // don't fragment
        p[8] = 64   // TTL
        p[9] = 17   // UDP
        System.arraycopy(q.dstIp, 0, p, 12, 4) // from the virtual DNS server
        System.arraycopy(q.srcIp, 0, p, 16, 4) // to the app
        val cs = checksum(p, 0, 20)
        p[10] = (cs shr 8).toByte(); p[11] = cs.toByte()
        p[20] = (q.dstPort shr 8).toByte(); p[21] = q.dstPort.toByte()
        p[22] = (q.srcPort shr 8).toByte(); p[23] = q.srcPort.toByte()
        val udpLen = 8 + dnsPayload.size
        p[24] = (udpLen shr 8).toByte(); p[25] = udpLen.toByte()
        // UDP checksum 0 = "not computed", allowed for IPv4.
        System.arraycopy(dnsPayload, 0, p, 28, dnsPayload.size)
        return p
    }

    fun checksum(b: ByteArray, off: Int, len: Int): Int {
        var sum = 0L
        var i = off
        while (i < off + len - 1) {
            sum += u16(b, i)
            i += 2
        }
        if (len % 2 == 1) sum += (u8(b, off + len - 1) shl 8)
        while (sum shr 16 != 0L) sum = (sum and 0xFFFF) + (sum shr 16)
        return (sum.inv() and 0xFFFF).toInt()
    }

    /** Builds a DNS query message (used by tests). */
    fun buildQuery(id: Int, name: String, type: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        out.write(id shr 8); out.write(id and 0xFF)
        out.write(0x01); out.write(0x00) // RD
        out.write(0); out.write(1); repeat(6) { out.write(0) }
        for (label in name.split('.')) {
            out.write(label.length)
            out.write(label.toByteArray(Charsets.US_ASCII))
        }
        out.write(0)
        out.write(type shr 8); out.write(type and 0xFF)
        out.write(0); out.write(1)
        return out.toByteArray()
    }
}
