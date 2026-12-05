package com.music.ONEFLIX

import com.music.ONEFLIX.data.WsrvImageProxy
import com.music.ONEFLIX.stream.data.TmdbClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class WsrvImageProxyTest {

    @Test
    fun `builds wsrv url using original tmdb path without q or w1280`() {
        val raw = TmdbClient.imageUrl("/abc123.jpg", "w500")!!
        val backdrop = TmdbClient.backdropUrl("xyz.png", "w1280")!!
        assertEquals("https://image.tmdb.org/t/p/original/abc123.jpg", raw)
        assertEquals("https://image.tmdb.org/t/p/original/xyz.png", backdrop)

        val proxied = WsrvImageProxy.proxyUrl(raw)!!
        assertEquals(
            "https://wsrv.nl/?url=https%3A%2F%2Fimage.tmdb.org%2Ft%2Fp%2Foriginal%2Fabc123.jpg",
            proxied,
        )
        assertFalse(proxied.contains("q="))
        assertFalse(proxied.contains("w1280"))
    }
}
