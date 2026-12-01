package com.quickqr.app.qr

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.FileOutputStream
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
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

    fun decodeQrFromUri(context: Context, uri: Uri): String? = runCatching {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
        var sampleSize = 1
        while (maxDim / sampleSize > 1600) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return@runCatching null

        try {
            decodeQrFromBitmap(bitmap)
        } finally {
            bitmap.recycle()
        }
    }.getOrNull()

    fun decodeQrFromBitmap(bitmap: Bitmap): String? {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return null
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        val source = RGBLuminanceSource(width, height, pixels)
        val binary = BinaryBitmap(HybridBinarizer(source))
        val hints = mapOf(
            DecodeHintType.TRY_HARDER to true,
            DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
        )
        return runCatching { MultiFormatReader().decode(binary, hints).text }.getOrNull()
    }

    fun saveQrToGallery(context: Context, bitmap: Bitmap, filePrefix: String = "QuickQR"): Boolean {
        val fileName = "${filePrefix}_${System.currentTimeMillis()}.png"
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/QuickQR")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@runCatching false
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: return@runCatching false
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                true
            } else {
                @Suppress("DEPRECATION")
                val picDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                val outDir = File(picDir, "QuickQR").apply { mkdirs() }
                val outFile = File(outDir, fileName)
                FileOutputStream(outFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(outFile.absolutePath),
                    arrayOf("image/png"),
                    null,
                )
                true
            }
        }.getOrDefault(false)
    }
}
