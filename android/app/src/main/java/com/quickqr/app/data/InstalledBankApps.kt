package com.quickqr.app.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import com.quickqr.app.qr.DecodedQrFormat
import com.quickqr.app.qr.ParsedQrData
import com.quickqr.app.qr.VietQrGenerator
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder

data class InstalledBankApp(
    val packageName: String,
    val label: String,
    val colorHex: Long,
)

object InstalledBankApps {
    const val MOMO_PACKAGE = "com.mservice.momotransfer"

    private val KNOWN_APPS = listOf(
        InstalledBankApp(MOMO_PACKAGE, "MoMo", 0xFFA50064L),
        InstalledBankApp("com.VCB", "VCB Digibank", 0xFF006B3DL),
        InstalledBankApp("com.mbmobile", "MBBank", 0xFF141ED2L),
        InstalledBankApp("vn.com.techcombank.bb.app", "Techcombank", 0xFFC8102EL),
        InstalledBankApp("com.vnpay.bidv", "BIDV SmartBanking", 0xFF005BAAL),
        InstalledBankApp("com.vietinbank.ipay", "VietinBank iPay", 0xFF005993L),
        InstalledBankApp("com.vnpay.Agribank365", "Agribank Plus", 0xFF9B1C2EL),
        InstalledBankApp("mobile.acb.com.vn", "ACB ONE", 0xFF0052A5L),
        InstalledBankApp("com.vnpay.vpbankonline", "VPBank NEO", 0xFF007A43L),
        InstalledBankApp("com.tpb.mb.gprsandroid", "TPBank", 0xFF662D91L),
        InstalledBankApp("com.sacombank.ewallet", "Sacombank Pay", 0xFF0057A0L),
        InstalledBankApp("com.vib.myvib2", "MyVIB", 0xFFC85A00L),
        InstalledBankApp("vn.com.vng.zalopay", "ZaloPay", 0xFF005CE6L),
        InstalledBankApp("com.bplus.vtpay", "Viettel Money", 0xFFCC002BL),
    )

    fun isMomoInstalled(context: Context): Boolean =
        context.packageManager.getLaunchIntentForPackage(MOMO_PACKAGE) != null

    fun getInstalled(context: Context): List<InstalledBankApp> {
        val pm = context.packageManager
        return KNOWN_APPS.filter { app ->
            pm.getLaunchIntentForPackage(app.packageName) != null
        }
    }

    fun launchApp(context: Context, packageName: String): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        launchIntent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED,
        )
        context.startActivity(launchIntent)
        return true
    }

    fun buildMomoDirectLink(parsed: ParsedQrData): String? {
        if (parsed.format == DecodedQrFormat.MOMO_LINK) {
            return parsed.rawPayload
        }
        val isMomoTarget =
            parsed.format == DecodedQrFormat.MOMO_NATIVE || parsed.bankBin == BankCatalog.MOMO_BIN
        if (!isMomoTarget) return null
        if (!VietQrGenerator.isValidVnPhoneNumber(parsed.accountNumber)) return null

        val phone = VietQrGenerator.sanitizePhoneNumber(parsed.accountNumber)
        if (phone.isEmpty()) return null

        val params = mutableListOf<String>()
        if (parsed.amount > 0L) {
            params.add("amount=${parsed.amount}")
        }
        val cleanMemo = VietQrGenerator.normalizeAscii(parsed.memo).take(50)
        if (cleanMemo.isNotEmpty()) {
            params.add("note=${URLEncoder.encode(cleanMemo, "UTF-8")}")
        }
        val query = if (params.isNotEmpty()) "?${params.joinToString("&")}" else ""
        return "https://nhantien.momo.vn/$phone$query"
    }

    fun launchMomoDirect(context: Context, parsed: ParsedQrData): Boolean {
        val url = buildMomoDirectLink(parsed) ?: return launchApp(context, MOMO_PACKAGE)
        val targeted = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            setPackage(MOMO_PACKAGE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (targeted.resolveActivity(context.packageManager) != null) {
            runCatching {
                context.startActivity(targeted)
                return true
            }
        }
        return launchApp(context, MOMO_PACKAGE)
    }

    /**
     * Attempts to send the QR PNG directly to MoMo via ACTION_SEND.
     * Returns true if MoMo accepted the direct image share intent, false if MoMo was opened as fallback.
     */
    fun sendQrImageToMomo(context: Context, qrBitmap: Bitmap): Boolean {
        val uri = runCatching {
            val dir = File(context.cacheDir, "qr_cards").apply { mkdirs() }
            val file = File(dir, "MoMoScan_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                qrBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull()

        if (uri != null) {
            val shareToMomo = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                setPackage(MOMO_PACKAGE)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (shareToMomo.resolveActivity(context.packageManager) != null) {
                val started = runCatching { context.startActivity(shareToMomo) }.isSuccess
                if (started) return true
            }
        }

        launchApp(context, MOMO_PACKAGE)
        return false
    }
}
