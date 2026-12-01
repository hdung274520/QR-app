package com.quickqr.app.qr

import com.quickqr.app.data.BankCatalog
import com.quickqr.app.data.MomoQrMode
import com.quickqr.app.data.PaymentAccount
import com.quickqr.app.data.ProviderKind
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.Normalizer
import java.util.Locale

object VietQrGenerator {
    private const val NAPAS_GUID = "A000000727"
    private const val SERVICE_ACCOUNT_TRANSFER = "QRIBFTTA"
    private const val CURRENCY_VND = "704"

    private val DIGITS = arrayOf("không", "một", "hai", "ba", "bốn", "năm", "sáu", "bảy", "tám", "chín")
    private val UNITS = arrayOf("", "nghìn", "triệu", "tỷ")

    fun normalizeAscii(input: String): String =
        Normalizer.normalize(input, Normalizer.Form.NFD)
            .replace(Regex("[\\u0300-\\u036f]"), "")
            .replace('đ', 'd')
            .replace('Đ', 'D')
            .replace(Regex("[^a-zA-Z0-9\\s\\-.,:/]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    fun sanitizeAccountNumber(input: String): String =
        input.replace(Regex("[^a-zA-Z0-9]"), "").uppercase(Locale.US).take(19)

    fun sanitizePhoneNumber(input: String): String {
        var digits = input.replace(Regex("[^\\d]"), "")
        if (digits.startsWith("84") && digits.length >= 11) {
            digits = "0${digits.drop(2)}"
        }
        return digits.take(15)
    }

    private fun formatTlv(tag: String, value: String): String {
        val byteLen = value.toByteArray(Charsets.UTF_8).size
        val lenStr = byteLen.toString().padStart(2, '0')
        return "$tag$lenStr$value"
    }

    fun computeCrc16Ccitt(payload: String): String {
        val bytes = payload.toByteArray(Charsets.UTF_8)
        var crc = 0xFFFF
        for (b in bytes) {
            crc = crc xor ((b.toInt() and 0xFF) shl 8)
            repeat(8) {
                crc = if ((crc and 0x8000) != 0) {
                    ((crc shl 1) xor 0x1021) and 0xFFFF
                } else {
                    (crc shl 1) and 0xFFFF
                }
            }
        }
        return crc.toString(16).uppercase(Locale.US).padStart(4, '0')
    }

    fun buildVietQrPayload(
        bankBin: String,
        accountNumber: String,
        amount: Long = 0L,
        memo: String = "",
    ): String {
        val cleanBin = bankBin.trim()
        val cleanAccount = sanitizeAccountNumber(accountNumber)
        if (!Regex("^\\d{6}$").matches(cleanBin) || cleanAccount.isEmpty()) return ""

        val validAmount = if (amount > 0L) amount else 0L
        val cleanMemo = normalizeAscii(memo).take(50)

        val beneficiaryOrg = formatTlv("00", cleanBin) + formatTlv("01", cleanAccount)
        val merchantAccountInfo =
            formatTlv("00", NAPAS_GUID) +
                formatTlv("01", beneficiaryOrg) +
                formatTlv("02", SERVICE_ACCOUNT_TRANSFER)

        val sb = StringBuilder()
        sb.append(formatTlv("00", "01"))
        sb.append(formatTlv("01", if (validAmount > 0L) "12" else "11"))
        sb.append(formatTlv("38", merchantAccountInfo))
        sb.append(formatTlv("53", CURRENCY_VND))
        if (validAmount > 0L) {
            sb.append(formatTlv("54", validAmount.toString()))
        }
        sb.append(formatTlv("58", "VN"))
        if (cleanMemo.isNotEmpty()) {
            sb.append(formatTlv("62", formatTlv("08", cleanMemo)))
        }
        sb.append("6304")
        val body = sb.toString()
        return body + computeCrc16Ccitt(body)
    }

    fun buildMomoNativePayload(
        phone: String,
        accountName: String = "",
        amount: Long = 0L,
        memo: String = "",
    ): String {
        val cleanPhone = sanitizePhoneNumber(phone)
        if (cleanPhone.isEmpty()) return ""

        val cleanName = normalizeAscii(accountName).replace("|", " ").uppercase(Locale.US).take(40)
        val cleanMemo = normalizeAscii(memo).replace("|", " ").take(50)
        val amountStr = if (amount > 0L) amount.toString() else ""
        return "2|99|$cleanPhone|$cleanName||0|0|$amountStr|$cleanMemo|transfer_myqr"
    }

    fun buildPaymentQrPayload(
        account: PaymentAccount,
        amount: Long = 0L,
        memo: String = "",
    ): String =
        if (account.bankBin == BankCatalog.MOMO_BIN && account.momoMode == MomoQrMode.NATIVE) {
            buildMomoNativePayload(
                phone = account.accountNumber,
                accountName = account.accountName,
                amount = amount,
                memo = memo,
            )
        } else {
            buildVietQrPayload(
                bankBin = account.bankBin,
                accountNumber = account.accountNumber,
                amount = amount,
                memo = memo,
            )
        }

    fun formatVnd(amount: Long): String {
        if (amount <= 0L) return "0"
        val symbols = DecimalFormatSymbols(Locale("vi", "VN")).apply {
            groupingSeparator = '.'
        }
        return DecimalFormat("#,###", symbols).format(amount)
    }

    fun isValidVnPhoneNumber(input: String): Boolean {
        if (input.any { it.isLetter() }) return false
        val digits = sanitizePhoneNumber(input)
        return Regex("^0\\d{9,10}$").matches(digits)
    }

    fun formatAccountDisplay(accountNumber: String, kind: ProviderKind): String {
        val clean = if (kind == ProviderKind.EWALLET && isValidVnPhoneNumber(accountNumber)) {
            sanitizePhoneNumber(accountNumber)
        } else {
            sanitizeAccountNumber(accountNumber)
        }
        if (kind == ProviderKind.EWALLET && Regex("^0\\d{9}$").matches(clean)) {
            return "${clean.substring(0, 4)} ${clean.substring(4, 7)} ${clean.substring(7, 10)}"
        }
        if (clean.length <= 4) return clean
        return clean.chunked(4).joinToString(" ")
    }

    private fun readThreeDigits(num: Int, showZeroHundred: Boolean): String {
        val hundred = num / 100
        val ten = (num % 100) / 10
        val unit = num % 10
        val parts = mutableListOf<String>()

        if (hundred > 0 || showZeroHundred) {
            parts.add("${DIGITS[hundred]} trăm")
        }
        when {
            ten > 1 -> {
                parts.add("${DIGITS[ten]} mươi")
                when (unit) {
                    1 -> parts.add("mốt")
                    4 -> parts.add("tư")
                    5 -> parts.add("lăm")
                    in 2..9 -> parts.add(DIGITS[unit])
                }
            }
            ten == 1 -> {
                parts.add("mười")
                when (unit) {
                    5 -> parts.add("lăm")
                    in 1..9 -> parts.add(DIGITS[unit])
                }
            }
            ten == 0 && unit > 0 -> {
                if (hundred > 0 || showZeroHundred) parts.add("lẻ")
                parts.add(DIGITS[unit])
            }
        }
        return parts.joinToString(" ")
    }

    fun readVndInVietnamese(amount: Long): String {
        if (amount <= 0L) return ""
        if (amount >= 1_000_000_000_000L) return "Số tiền vượt quá 999 tỷ đồng"

        val groups = mutableListOf<Int>()
        var remaining = amount
        while (remaining > 0L) {
            groups.add((remaining % 1000L).toInt())
            remaining /= 1000L
        }

        val parts = mutableListOf<String>()
        for (i in groups.indices.reversed()) {
            val g = groups[i]
            if (g > 0) {
                val showZeroHundred = i < groups.size - 1
                val text = readThreeDigits(g, showZeroHundred)
                val unit = UNITS.getOrElse(i) { "" }
                parts.add(if (unit.isNotEmpty()) "$text $unit" else text)
            }
        }
        val sentence = parts.joinToString(" ").trim()
        if (sentence.isEmpty()) return ""
        return sentence.replaceFirstChar { it.uppercase(Locale("vi", "VN")) } + " đồng"
    }
}
