package com.quickqr.app.qr

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.quickqr.app.data.MomoQrMode
import com.quickqr.app.data.PaymentAccount
import com.quickqr.app.data.PaymentProvider
import com.quickqr.app.data.ProviderKind

object QrBitmapRenderer {
    fun renderQrBitmap(payload: String, sizePx: Int = 640): Bitmap? {
        if (payload.isEmpty()) return null
        return runCatching {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to 1,
            )
            val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val width = matrix.width
            val height = matrix.height
            val pixels = IntArray(width * height)
            val dark = Color.parseColor("#0F172A")
            val light = Color.WHITE
            for (y in 0 until height) {
                val rowOffset = y * width
                for (x in 0 until width) {
                    pixels[rowOffset + x] = if (matrix[x, y]) dark else light
                }
            }
            Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
        }.getOrNull()
    }

    fun renderShareableCard(
        payload: String,
        provider: PaymentProvider,
        account: PaymentAccount,
        amount: Long,
        memo: String,
    ): Bitmap? {
        val qrBitmap = renderQrBitmap(payload, 540) ?: return null
        val width = 900
        val height = 1180
        val card = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(card)
        canvas.drawColor(Color.WHITE)

        val brandColor = provider.colorHex.toInt()
        val isMomoNative = provider.supportsNativeMomo && account.momoMode == MomoQrMode.NATIVE
        val headerTitle = "${provider.shortName} · ${if (isMomoNative) "MoMo QR" else "VietQR"}"
        val headerSubtitle = if (isMomoNative) "Chuyển tiền Ví MoMo (Nội bộ)" else "Chuyển nhanh NAPAS 247"
        val accountLabel = if (provider.kind == ProviderKind.EWALLET) "SĐT" else "STK"

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = brandColor
        canvas.drawRect(0f, 0f, width.toFloat(), 168f, paint)

        paint.textAlign = Paint.Align.CENTER
        paint.color = Color.WHITE
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 42f
        canvas.drawText(headerTitle, width / 2f, 84f, paint)

        paint.color = Color.argb(225, 255, 255, 255)
        paint.typeface = Typeface.DEFAULT
        paint.textSize = 24f
        canvas.drawText(headerSubtitle, width / 2f, 130f, paint)

        val qrX = (width - qrBitmap.width) / 2f
        val qrY = 216f
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        paint.color = Color.parseColor("#E2E8F0")
        canvas.drawRoundRect(
            RectF(qrX - 20f, qrY - 20f, qrX + qrBitmap.width + 20f, qrY + qrBitmap.height + 20f),
            28f,
            28f,
            paint,
        )
        paint.style = Paint.Style.FILL
        canvas.drawBitmap(qrBitmap, qrX, qrY, null)

        var cursorY = qrY + qrBitmap.height + 92f
        if (amount > 0L) {
            paint.color = brandColor
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            paint.textSize = 54f
            canvas.drawText("${VietQrGenerator.formatVnd(amount)} ₫", width / 2f, cursorY, paint)
            cursorY += 54f
        } else {
            paint.color = Color.parseColor("#475569")
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 28f
            canvas.drawText("Quét mã và nhập số tiền cần chuyển", width / 2f, cursorY - 6f, paint)
            cursorY += 46f
        }

        paint.color = Color.parseColor("#E2E8F0")
        paint.strokeWidth = 2f
        canvas.drawLine(110f, cursorY, width - 110f, cursorY, paint)
        cursorY += 54f

        if (account.accountName.isNotBlank()) {
            paint.color = Color.parseColor("#0F172A")
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 34f
            canvas.drawText(VietQrGenerator.normalizeAscii(account.accountName).uppercase(), width / 2f, cursorY, paint)
            cursorY += 50f
        }

        paint.color = Color.parseColor("#334155")
        paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        paint.textSize = 32f
        val formattedAcc = VietQrGenerator.formatAccountDisplay(account.accountNumber, provider.kind)
        canvas.drawText("$accountLabel: $formattedAcc", width / 2f, cursorY, paint)
        cursorY += 46f

        val cleanMemo = VietQrGenerator.normalizeAscii(memo).take(48)
        if (cleanMemo.isNotEmpty()) {
            paint.color = Color.parseColor("#64748B")
            paint.typeface = Typeface.DEFAULT
            paint.textSize = 26f
            canvas.drawText("Nội dung: $cleanMemo", width / 2f, cursorY, paint)
        }

        return card
    }
}
