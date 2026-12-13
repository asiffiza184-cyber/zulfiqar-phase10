package com.zulfiqaresports.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PlayerInputValidatorTest {
    @Test
    fun normalizesNamePhoneAndUid() {
        val result = PlayerInputValidator.validate(
            rawName = "  Ali   Khan  ",
            rawPhone = "+92 (300) 123-4567",
            rawUid = " 123456789 "
        )

        assertEquals("Ali Khan", result.name)
        assertEquals("+923001234567", result.phone)
        assertEquals("123456789", result.freeFireUid)
    }

    @Test
    fun rejectsShortName() {
        assertThrows(IllegalArgumentException::class.java) {
            PlayerInputValidator.validate("A", "03001234567", "12345678")
        }
    }

    @Test
    fun rejectsInvalidPhone() {
        assertThrows(IllegalArgumentException::class.java) {
            PlayerInputValidator.validate("Ali Khan", "phone-number", "12345678")
        }
    }

    @Test
    fun rejectsNonNumericOrShortUid() {
        assertThrows(IllegalArgumentException::class.java) {
            PlayerInputValidator.validate("Ali Khan", "03001234567", "12AB")
        }
    }
}
