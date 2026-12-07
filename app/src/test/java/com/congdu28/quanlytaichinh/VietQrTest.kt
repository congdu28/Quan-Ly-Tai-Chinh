package com.congdu28.quanlytaichinh

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VietQrTest {
    @Test fun readsNapasDynamicPaymentExample() {
        val code = "00020101021238570010A00000072701270006970403011300110123456780208QRIBFTTA" +
            "530370454061800005802VN62340107NPS68690819thanh toan don hang63042E2E"

        assertEquals(VietQr("970403", "•••• 5678", 180_000L, "thanh toan don hang"), parseVietQr(code))
        assertNull(parseVietQr(code.replace("180000", "190000")))
    }

    @Test fun leavesAmountBlankForStaticVietQr() {
        val code = "00020101021138570010A00000072701270006970403011300110123456780208QRIBFTTA53037045802VN63049E6F"
        assertEquals(VietQr("970403", "•••• 5678", null, ""), parseVietQr(code))
    }

    @Test fun rejectsInvalidFieldsEvenWithCorrectChecksum() {
        val account = "00020101021138570010A00000072701270006970403011300110123456780208QRIBFTTA"
        assertNull(parseVietQr(account + "53038405802VN630403AE"))
        assertNull(parseVietQr(account + "53037045802VN5802VN6304E101"))
        assertNull(parseVietQr(account + "530370454071200.505802VN630488C8"))
        assertNull(parseVietQr("https://example.com/"))
    }
}
