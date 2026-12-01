package com.quickqr.app

import com.quickqr.app.data.BankCatalog
import com.quickqr.app.data.MomoQrMode
import com.quickqr.app.data.PaymentAccount
import com.quickqr.app.qr.VietQrGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VietQrGeneratorTest {
    @Test
    fun `buildVietQrPayload creates valid static and dynamic payloads with CRC16`() {
        val cases = listOf(
            Triple("970436", "1012345678", 0L),
            Triple("970422", "0987654321", 150_000L),
            Triple(BankCatalog.MOMO_BIN, "0901234567", 50_000L),
        )

        for ((bin, acc, amount) in cases) {
            val payload = VietQrGenerator.buildVietQrPayload(
                bankBin = bin,
                accountNumber = acc,
                amount = amount,
                memo = "Thanh toán #1",
            )
            assertTrue(payload.startsWith("000201"))
            assertTrue(payload.contains(if (amount > 0L) "010212" else "010211"))
            assertTrue(payload.contains("0006$bin"))
            assertTrue(payload.contains("A000000727"))
            assertTrue(payload.contains("QRIBFTTA"))

            val body = payload.dropLast(4)
            val actualCrc = payload.takeLast(4)
            assertEquals(VietQrGenerator.computeCrc16Ccitt(body), actualCrc)
        }
    }

    @Test
    fun `buildMomoNativePayload formats 10 pipe segments and normalizes +84`() {
        val qr = VietQrGenerator.buildMomoNativePayload(
            phone = "+84 901-234-567",
            accountName = "Nguyễn Văn | A",
            amount = 75_000L,
            memo = "Cà phê | Sáng",
        )
        assertEquals("2|99|0901234567|NGUYEN VAN A||0|0|75000|Ca phe Sang|transfer_myqr", qr)
        assertEquals(10, qr.split("|").size)
    }

    @Test
    fun `buildPaymentQrPayload dispatches MoMo mode correctly`() {
        val vietQrAcc = PaymentAccount(
            id = "1",
            bankBin = BankCatalog.MOMO_BIN,
            accountNumber = "0901234567",
            accountName = "NGUYEN A",
            defaultMemo = "",
            momoMode = MomoQrMode.VIETQR,
        )
        assertTrue(VietQrGenerator.buildPaymentQrPayload(vietQrAcc, 50_000L).startsWith("000201"))

        val nativeAcc = vietQrAcc.copy(momoMode = MomoQrMode.NATIVE)
        assertTrue(VietQrGenerator.buildPaymentQrPayload(nativeAcc, 50_000L).startsWith("2|99|0901234567|"))
    }

    @Test
    fun `readVndInVietnamese formats amounts naturally`() {
        assertEquals("Năm mươi nghìn đồng", VietQrGenerator.readVndInVietnamese(50_000L))
        assertEquals("Một triệu không trăm linh năm nghìn đồng".replace("linh", "lẻ"), VietQrGenerator.readVndInVietnamese(1_005_000L))
    }
}
