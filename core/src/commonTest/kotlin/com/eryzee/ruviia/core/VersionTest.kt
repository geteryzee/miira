package com.eryzee.ruviia.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VersionTest {
    @Test
    fun appVersionTidakKosong() {
        assertTrue(appVersion().isNotBlank())
    }

    @Test
    fun appVersionSamaDenganKonstanta() {
        assertEquals(APP_VERSION, appVersion())
    }
}
