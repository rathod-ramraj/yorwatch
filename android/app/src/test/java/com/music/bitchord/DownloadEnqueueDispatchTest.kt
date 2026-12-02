package com.music.ONEFLIX

import com.music.ONEFLIX.download.Downloads
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertNotSame
import org.junit.Test

class DownloadEnqueueDispatchTest {

    @Test
    fun `enqueue decisions never run on the main thread`() {
        assertNotSame(
            Dispatchers.Main,
            Downloads.enqueueDispatcher,
        )
    }
}
