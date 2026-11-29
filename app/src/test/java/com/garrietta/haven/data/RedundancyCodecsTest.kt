package com.garrietta.haven.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RedundancyCodecsTest {
    private val offer = listOf(
        "v=0",
        "o=- 1 2 IN IP4 127.0.0.1",
        "s=-",
        "a=group:BUNDLE 0 1",
        "m=video 9 UDP/TLS/RTP/SAVPF 96 97 102 103 125 127",
        "a=mid:0",
        "a=rtpmap:96 VP8/90000",
        "a=rtcp-fb:96 nack",
        "a=rtpmap:97 rtx/90000",
        "a=fmtp:97 apt=96",
        "a=rtpmap:102 H264/90000",
        "a=rtcp-fb:102 nack",
        "a=fmtp:102 level-asymmetry-allowed=1;packetization-mode=1;profile-level-id=42e01f",
        "a=rtpmap:103 rtx/90000",
        "a=fmtp:103 apt=102",
        "a=rtpmap:125 red/90000",
        "a=rtpmap:127 ulpfec/90000",
        "a=recvonly",
        "m=audio 9 UDP/TLS/RTP/SAVPF 111 63",
        "a=mid:1",
        "a=rtpmap:111 opus/48000/2",
        "a=fmtp:111 minptime=10;useinbandfec=1",
        "a=rtpmap:63 red/48000/2",
        "a=fmtp:63 111/111",
        "a=recvonly",
        "",
    ).joinToString("\r\n")

    @Test
    fun redundancyCodecsAreOfferedNoMore() {
        val out = withoutRedundancyCodecs(offer)
        assertTrue(out.contains("m=video 9 UDP/TLS/RTP/SAVPF 96 102\r\n"))
        assertTrue(out.contains("m=audio 9 UDP/TLS/RTP/SAVPF 111\r\n"))
        for (gone in listOf("rtx/", "red/", "ulpfec/", "a=fmtp:97", "a=fmtp:103", "a=fmtp:63")) assertFalse(gone, out.contains(gone))
        // The codecs themselves, their feedback and parameters, and the rest of the session stay.
        for (kept in listOf("a=rtpmap:96 VP8/90000", "a=rtcp-fb:102 nack", "packetization-mode=1", "a=rtpmap:111 opus/48000/2", "useinbandfec=1", "a=group:BUNDLE 0 1", "a=mid:1")) {
            assertTrue(kept, out.contains(kept))
        }
        assertTrue(out.endsWith("\r\n"))
    }

    @Test
    fun anOfferWithoutThemIsUnchanged() {
        val plain = "v=0\r\nm=video 9 UDP/TLS/RTP/SAVPF 96\r\na=rtpmap:96 VP8/90000\r\n"
        assertEquals(plain, withoutRedundancyCodecs(plain))
    }
}
