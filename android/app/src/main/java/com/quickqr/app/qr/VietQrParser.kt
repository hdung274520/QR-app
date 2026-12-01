package com.quickqr.app.qr

import com.quickqr.app.data.BankCatalog
import com.quickqr.app.data.MomoQrMode
import com.quickqr.app.data.PaymentProvider
import java.net.URI
import java.net.URLDecoder

enum class DecodedQrFormat {
    VIETQR,
    MOMO_NATIVE,
    MOMO_LINK,
    TEXT_FALLBACK,
}

data class ParsedQrData(
    val rawPayload: String,
    val format: DecodedQrFormat,
    val provider: PaymentProvider?,
    val bankBin: String,
    val accountNumber: String,
    val recipientName: String,
    val amount: Long,
    val memo: String,
    val crcValid: Boolean?,
    val momoMode: MomoQrMode = MomoQrMode.VIETQR,
)

object VietQrParser {
    fun parse(rawInput: String): ParsedQrData {
        val raw = rawInput.trim()
        if (raw.startsWith("2|99|")) {
            return parseMomoNative(raw)
        }
        if (raw.startsWith("https://nhantien.momo.vn/", ignoreCase = true) ||
            raw.startsWith("http://nhantien.momo.vn/", ignoreCase = true)
        ) {
            parseMomoLink(raw)?.let { return it }
        }
        if (raw.startsWith("000201")) {
            parseEmvVietQr(raw)?.let { return it }
        }
        return ParsedQrData(
            rawPayload = raw,
            format = DecodedQrFormat.TEXT_FALLBACK,
            provider = null,
            bankBin = "",
            accountNumber = "",
            recipientName = "",
            amount = 0L,
            memo = "",
            crcValid = null,
        )
    }

    private fun parseMomoLink(raw: String): ParsedQrData? = runCatching {
        val uri = URI(raw)
        val slug = uri.path?.trim('/')?.substringBefore('/')?.trim().orEmpty()
        if (slug.isEmpty()) return@runCatching null

        var amount = 0L
        var memo = ""
        uri.rawQuery?.split("&")?.forEach { pair ->
            val key = pair.substringBefore("=")
            val value = pair.substringAfter("=", "")
            val decoded = URLDecoder.decode(value, "UTF-8")
            when (key.lowercase()) {
                "amount", "a" -> amount = decoded.replace(Regex("[^\\d]"), "").toLongOrNull() ?: 0L
                "note", "memo", "n" -> memo = decoded.trim()
            }
        }

        ParsedQrData(
            rawPayload = raw,
            format = DecodedQrFormat.MOMO_LINK,
            provider = BankCatalog.getProviderOrDefault(BankCatalog.MOMO_BIN),
            bankBin = BankCatalog.MOMO_BIN,
            accountNumber = slug,
            recipientName = "",
            amount = amount,
            memo = memo,
            crcValid = null,
            momoMode = MomoQrMode.VIETQR,
        )
    }.getOrNull()

    private fun parseMomoNative(raw: String): ParsedQrData {
        val parts = raw.split("|")
        val phone = VietQrGenerator.sanitizePhoneNumber(parts.getOrElse(2) { "" })
        val name = parts.getOrElse(3) { "" }.trim()
        val amount = parts.getOrElse(7) { "" }.replace(Regex("[^\\d]"), "").toLongOrNull() ?: 0L
        val memo = parts.getOrElse(8) { "" }.trim()
        val momoProvider = BankCatalog.getProviderOrDefault(BankCatalog.MOMO_BIN)

        return ParsedQrData(
            rawPayload = raw,
            format = DecodedQrFormat.MOMO_NATIVE,
            provider = momoProvider,
            bankBin = BankCatalog.MOMO_BIN,
            accountNumber = phone,
            recipientName = name,
            amount = amount,
            memo = memo,
            crcValid = null,
            momoMode = MomoQrMode.NATIVE,
        )
    }

    private fun parseEmvVietQr(raw: String): ParsedQrData? {
        val topTags = parseTlvBytes(raw.toByteArray(Charsets.UTF_8))
        if (topTags.isEmpty()) return null

        val crcValid = topTags["63"]?.let { crcHex ->
            val bodyIdx = raw.lastIndexOf("6304")
            if (bodyIdx >= 0) {
                val expected = VietQrGenerator.computeCrc16Ccitt(raw.substring(0, bodyIdx + 4))
                expected.equals(crcHex, ignoreCase = true)
            } else {
                null
            }
        }

        val merchantBytes = (topTags["38"] ?: topTags["39"])?.toByteArray(Charsets.UTF_8)
        val merchantTags = merchantBytes?.let { parseTlvBytes(it) } ?: emptyMap()
        val beneficiaryBytes = merchantTags["01"]?.toByteArray(Charsets.UTF_8)
        val beneficiaryTags = beneficiaryBytes?.let { parseTlvBytes(it) } ?: emptyMap()

        val bankBin = beneficiaryTags["00"]?.trim().orEmpty()
        val accountNumber = beneficiaryTags["01"]?.trim().orEmpty()
        if (bankBin.isEmpty() && accountNumber.isEmpty()) return null

        val amountRaw = topTags["54"]?.trim().orEmpty()
        val amount = amountRaw.substringBefore('.').replace(Regex("[^\\d]"), "").toLongOrNull() ?: 0L
        val recipientName = topTags["59"]?.trim().orEmpty()

        val additionalTags = topTags["62"]?.toByteArray(Charsets.UTF_8)?.let { parseTlvBytes(it) } ?: emptyMap()
        val memo = (additionalTags["08"] ?: additionalTags["01"] ?: additionalTags["05"]).orEmpty().trim()

        val provider = if (bankBin.isNotEmpty()) BankCatalog.getProviderOrDefault(bankBin) else null

        return ParsedQrData(
            rawPayload = raw,
            format = DecodedQrFormat.VIETQR,
            provider = provider,
            bankBin = bankBin,
            accountNumber = accountNumber,
            recipientName = recipientName,
            amount = amount,
            memo = memo,
            crcValid = crcValid,
            momoMode = MomoQrMode.VIETQR,
        )
    }

    private fun parseTlvBytes(bytes: ByteArray): Map<String, String> {
        val map = linkedMapOf<String, String>()
        var idx = 0
        while (idx + 4 <= bytes.size) {
            val tag = String(bytes, idx, 2, Charsets.UTF_8)
            val lenStr = String(bytes, idx + 2, 2, Charsets.UTF_8)
            val len = lenStr.toIntOrNull() ?: break
            idx += 4
            if (len < 0 || idx + len > bytes.size) break
            val value = String(bytes, idx, len, Charsets.UTF_8)
            map[tag] = value
            idx += len
        }
        return map
    }
}
