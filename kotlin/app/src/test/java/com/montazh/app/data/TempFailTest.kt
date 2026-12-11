package com.montazh.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** Временная падающая проверка: убедиться, что CI не выпускает APK. */
class TempFailTest {
    @Test
    fun alwaysFails() = assertEquals(1, 2)
}
