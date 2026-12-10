package com.mawaqiti.prayertimes

import org.junit.Assert.assertEquals
import org.junit.Test

class ProjectFoundationTest {
    @Test
    fun applicationIdIsTheExpectedPackage() {
        assertEquals("com.mawaqiti.prayertimes", BuildConfig.APPLICATION_ID)
    }
}
