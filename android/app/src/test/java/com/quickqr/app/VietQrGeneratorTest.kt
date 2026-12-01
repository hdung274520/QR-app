package com.quickqr.app

import com.quickqr.app.data.BankCatalog
import com.quickqr.app.data.InstalledBankApps
import com.quickqr.app.data.MomoQrMode
import com.quickqr.app.data.PaymentAccount
import com.quickqr.app.data.ProviderKind
import com.quickqr.app.qr.DecodedQrFormat
import com.quickqr.app.qr.VietQrGenerator
import com.quickqr.app.qr.VietQrParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
    fun `VietQrParser decodes VietQR and MoMo native QR accurately`() {
        val vietQr = VietQrGenerator.buildVietQrPayload(
            bankBin = "970422",
            accountNumber = "0987654321",
            amount = 125_000L,
            memo = "Tra tien com",
        )
        val parsedBank = VietQrParser.parse(vietQr)
        assertEquals(DecodedQrFormat.VIETQR, parsedBank.format)
        assertEquals("970422", parsedBank.bankBin)
        assertEquals("MBBank", parsedBank.provider?.shortName)
        assertEquals("0987654321", parsedBank.accountNumber)
        assertEquals(125_000L, parsedBank.amount)
        assertEquals("Tra tien com", parsedBank.memo)
        assertEquals(true, parsedBank.crcValid)

        val momoQr = "2|99|0901234567|NGUYEN VAN A||0|0|50000|Tra sua|transfer_myqr"
        val parsedMomo = VietQrParser.parse(momoQr)
        assertEquals(DecodedQrFormat.MOMO_NATIVE, parsedMomo.format)
        assertEquals(BankCatalog.MOMO_BIN, parsedMomo.bankBin)
        assertEquals("MoMo", parsedMomo.provider?.shortName)
        assertEquals("0901234567", parsedMomo.accountNumber)
        assertEquals("NGUYEN VAN A", parsedMomo.recipientName)
        assertEquals(50_000L, parsedMomo.amount)
        assertEquals("Tra sua", parsedMomo.memo)
        assertNull(parsedMomo.crcValid)
    }

    @Test
    fun `buildMomoDirectLink builds nhantien momo url only for real phone or momo link`() {
        val momoParsed = VietQrParser.parse("2|99|0901234567|NGUYEN A||0|0|50000|Tra sua|transfer_myqr")
        assertEquals(
            "https://nhantien.momo.vn/0901234567?amount=50000&note=Tra+sua",
            InstalledBankApps.buildMomoDirectLink(momoParsed),
        )

        val momoLinkParsed = VietQrParser.parse("https://nhantien.momo.vn/0901234567?amount=25000&note=Cafe")
        assertEquals(DecodedQrFormat.MOMO_LINK, momoLinkParsed.format)
        assertEquals("0901234567", momoLinkParsed.accountNumber)
        assertEquals(25_000L, momoLinkParsed.amount)
        assertEquals("Cafe", momoLinkParsed.memo)

        // MoMo multi-purpose VietQR virtual alias ID must NOT be mangled into a phone URL
        val momoAliasQr = VietQrGenerator.buildVietQrPayload(BankCatalog.MOMO_BIN, "99MM24071012345", 50_000L, "")
        val aliasParsed = VietQrParser.parse(momoAliasQr)
        assertEquals("99MM24071012345", aliasParsed.accountNumber)
        assertEquals("99MM 2407 1012 345", VietQrGenerator.formatAccountDisplay(aliasParsed.accountNumber, ProviderKind.EWALLET))
        assertEquals("0901 234 567", VietQrGenerator.formatAccountDisplay("0901234567", ProviderKind.EWALLET))
        assertNull(InstalledBankApps.buildMomoDirectLink(aliasParsed))

        val bankParsed = VietQrParser.parse(
            VietQrGenerator.buildVietQrPayload("970436", "1012345678", 50_000L, "Test"),
        )
        assertNull(InstalledBankApps.buildMomoDirectLink(bankParsed))
    }

    @Test
    fun `readVndInVietnamese formats amounts naturally`() {
        assertEquals("Năm mươi nghìn đồng", VietQrGenerator.readVndInVietnamese(50_000L))
        assertEquals("Một triệu không trăm lẻ năm nghìn đồng", VietQrGenerator.readVndInVietnamese(1_005_000L))
    }
}
