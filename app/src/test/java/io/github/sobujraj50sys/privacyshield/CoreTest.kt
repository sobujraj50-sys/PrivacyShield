package io.github.sobujraj50sys.privacyshield

import io.github.sobujraj50sys.privacyshield.data.Dns
import io.github.sobujraj50sys.privacyshield.data.DnsQuery
import io.github.sobujraj50sys.privacyshield.data.DomainSet
import io.github.sobujraj50sys.privacyshield.data.Grades
import io.github.sobujraj50sys.privacyshield.data.TrackerInfo
import io.github.sobujraj50sys.privacyshield.data.UpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreTest {

    private fun udpPacket(payload: ByteArray): ByteArray {
        val q = DnsQuery(byteArrayOf(10, 111, 222.toByte(), 2), byteArrayOf(10, 111, 222.toByte(), 1),
            53, 40000, ByteArray(0), "", 0)
        // build a packet "from app to DNS": swap roles of the response builder
        return Dns.buildResponsePacket(q, payload)
    }

    @Test fun parsesQueryPacket() {
        val msg = Dns.buildQuery(0x1234, "Ads.Example.com", Dns.TYPE_A)
        val pkt = udpPacket(msg)
        val q = Dns.parseQuery(pkt, pkt.size)
        assertNotNull(q)
        assertEquals("ads.example.com", q!!.name)
        assertEquals(Dns.TYPE_A, q.type)
        assertEquals(40000, q.srcPort)
        assertEquals(53, q.dstPort)
    }

    @Test fun ignoresNonDns() {
        assertNull(Dns.parseQuery(ByteArray(10), 10))
    }

    @Test fun blockedAnswerForA() {
        val msg = Dns.buildQuery(7, "tracker.com", Dns.TYPE_A)
        val r = Dns.blockedResponse(msg)
        assertEquals(msg.size + 16, r.size)
        assertEquals(0x80, r[2].toInt() and 0x80) // QR
        assertEquals(0, r[3].toInt() and 0x0F)    // NOERROR
        assertEquals(1, r[7].toInt())             // one answer
        assertEquals(0, r.last().toInt())         // 0.0.0.0
    }

    @Test fun nxdomainForOtherTypes() {
        val msg = Dns.buildQuery(7, "tracker.com", 65)
        val r = Dns.blockedResponse(msg)
        assertEquals(msg.size, r.size)
        assertEquals(3, r[3].toInt() and 0x0F)
    }

    @Test fun ipChecksumIsValid() {
        val pkt = udpPacket(Dns.buildQuery(1, "a.com", 1))
        assertEquals(0, Dns.checksum(pkt, 0, 20))
    }

    @Test fun domainSetMatchesSubdomains() {
        val s = DomainSet(listOf("doubleclick.net", "app-measurement.com"))
        assertTrue(s.contains("ad.doubleclick.net"))
        assertTrue(s.contains("doubleclick.net"))
        assertFalse(s.contains("notdoubleclick.net"))
        assertFalse(s.contains("google.com"))
    }

    @Test fun parsesHostsFormat() {
        val s = DomainSet()
        DomainSet.parseLines(sequenceOf("# c", "0.0.0.0 ads.x.com", "127.0.0.1 localhost", "plain.org", "0.0.0.0 0.0.0.0"), s)
        assertEquals(2, s.size)
        assertTrue(s.contains("ads.x.com"))
        assertTrue(s.contains("plain.org"))
    }

    @Test fun companyLookup() {
        assertEquals("Google", TrackerInfo.lookup("ssl.google-analytics.com")?.companyKey)
        assertEquals("Meta", TrackerInfo.lookup("connect.facebook.net")?.companyKey)
        assertNull(TrackerInfo.lookup("example.org"))
    }

    @Test fun grades() {
        assertEquals("A+", Grades.grade(0, 0, false))
        assertEquals("F", Grades.grade(7, 900, true))
    }

    @Test fun versions() {
        assertTrue(UpdateChecker.isNewer("1.0.1", "1.0.0"))
        assertTrue(UpdateChecker.isNewer("1.1", "1.0.9"))
        assertFalse(UpdateChecker.isNewer("1.0.0", "1.0.0"))
        assertFalse(UpdateChecker.isNewer("0.9.0", "1.0.0-debug"))
    }
}
