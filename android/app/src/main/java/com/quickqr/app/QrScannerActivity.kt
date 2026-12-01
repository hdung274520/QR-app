package com.quickqr.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.zxing.BarcodeFormat
import com.journeyapps.barcodescanner.BarcodeCallback
import com.journeyapps.barcodescanner.BarcodeResult
import com.journeyapps.barcodescanner.BarcodeView
import com.journeyapps.barcodescanner.DefaultDecoderFactory
import com.quickqr.app.qr.QrBitmapRenderer
import com.quickqr.app.ui.QuickQrTheme

class QrScannerActivity : ComponentActivity() {
    private var isActivityResumed by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val initialGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED

        setContent {
            QuickQrTheme(darkTheme = true) {
                var hasCameraPermission by remember { mutableStateOf(initialGranted) }
                val permissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission(),
                ) { granted ->
                    hasCameraPermission = granted
                }

                // Request camera permission automatically on first open
                DisposableEffect(Unit) {
                    if (!hasCameraPermission) {
                        permissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                    onDispose {}
                }

                PortraitScannerScreen(
                    hasCameraPermission = hasCameraPermission,
                    isActivityResumed = isActivityResumed,
                    onRequestPermission = {
                        permissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                    onDecoded = { content ->
                        setResult(
                            Activity.RESULT_OK,
                            Intent().putExtra(EXTRA_QR_CONTENT, content),
                        )
                        finish()
                    },
                    onCancel = { finish() },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        isActivityResumed = true
    }

    override fun onPause() {
        isActivityResumed = false
        super.onPause()
    }

    companion object {
        const val EXTRA_QR_CONTENT = "extra_qr_content"
    }
}

@Composable
private fun PortraitScannerScreen(
    hasCameraPermission: Boolean,
    isActivityResumed: Boolean,
    onRequestPermission: () -> Unit,
    onDecoded: (String) -> Unit,
    onCancel: () -> Unit,
) {
    val context = LocalContext.current
    var torchOn by remember { mutableStateOf(false) }
    var handledResult by remember { mutableStateOf(false) }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            val decoded = QrBitmapRenderer.decodeQrFromUri(context, uri)
            if (!decoded.isNullOrBlank()) {
                onDecoded(decoded)
            } else {
                Toast.makeText(context, "Không tìm thấy mã QR trong ảnh", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val barcodeView = remember(context) {
        BarcodeView(context).apply {
            decoderFactory = DefaultDecoderFactory(listOf(BarcodeFormat.QR_CODE))
            decodeContinuous(
                object : BarcodeCallback {
                    override fun barcodeResult(result: BarcodeResult?) {
                        val text = result?.text
                        if (!handledResult && !text.isNullOrBlank()) {
                            handledResult = true
                            onDecoded(text)
                        }
                    }
                },
            )
        }
    }

    DisposableEffect(hasCameraPermission, isActivityResumed) {
        if (hasCameraPermission && isActivityResumed) {
            barcodeView.resume()
        } else {
            barcodeView.pause()
        }
        onDispose {
            barcodeView.pause()
        }
    }

    DisposableEffect(torchOn, hasCameraPermission) {
        if (hasCameraPermission) {
            runCatching { barcodeView.setTorch(torchOn) }
        }
        onDispose {}
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF090D16)),
    ) {
        if (hasCameraPermission) {
            AndroidView(
                factory = { barcodeView },
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Translucent viewfinder overlay with rounded cutout and animated Emerald/Mint scan beam
        ScannerViewfinderOverlay(
            showCameraFrame = hasCameraPermission,
        )

        // Top floating bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .systemBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                IconButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.52f)),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Quay lại",
                        tint = Color.White,
                    )
                }
                Column {
                    Text(
                        text = "Quét mã QR",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "VietQR · Ví MoMo",
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 12.sp,
                    )
                }
            }

            if (hasCameraPermission) {
                Box(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (torchOn) Color(0xFF10B981) else Color.Black.copy(alpha = 0.52f),
                        )
                        .clickable { torchOn = !torchOn }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (torchOn) "Đèn: Bật" else "Bật đèn",
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // Permission fallback card in center if user denied Camera
        if (!hasCameraPermission) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 28.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF17191C))
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Cần quyền Camera để quét QR",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
                Text(
                    text = "Bạn có thể cấp quyền camera hoặc chọn ảnh mã QR có sẵn từ thư viện máy.",
                    color = Color(0xFF94A3B8),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = onRequestPermission,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F766E)),
                ) {
                    Text("Cấp quyền Camera", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Bottom thumb-zone controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .systemBarsPadding()
                .padding(horizontal = 20.dp, vertical = 22.dp)
                .align(Alignment.BottomCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (hasCameraPermission) {
                Text(
                    text = "Đưa mã VietQR hoặc MoMo vào giữa khung",
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                )
            }

            Box(
                modifier = Modifier
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
                    .clickable {
                        galleryLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    }
                    .padding(horizontal = 22.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Chọn ảnh QR từ thư viện",
                    color = Color.White,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun ScannerViewfinderOverlay(showCameraFrame: Boolean) {
    if (!showCameraFrame) return

    val transition = rememberInfiniteTransition(label = "ScanBeam")
    val beamProgress by transition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "BeamY",
    )

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
    ) {
        val frameSize = (size.minDimension * 0.66f).coerceIn(220.dp.toPx(), 290.dp.toPx())
        val left = (size.width - frameSize) / 2f
        val top = (size.height - frameSize) / 2f - 18.dp.toPx()
        val cornerRadius = 26.dp.toPx()

        // Dimmed backdrop with transparent rounded cutout
        drawRect(color = Color.Black.copy(alpha = 0.56f))
        drawRoundRect(
            color = Color.Transparent,
            topLeft = Offset(left, top),
            size = Size(frameSize, frameSize),
            cornerRadius = CornerRadius(cornerRadius, cornerRadius),
            blendMode = BlendMode.Clear,
        )

        // Subtle frame outline
        drawRoundRect(
            color = Color.White.copy(alpha = 0.22f),
            topLeft = Offset(left, top),
            size = Size(frameSize, frameSize),
            cornerRadius = CornerRadius(cornerRadius, cornerRadius),
            style = Stroke(width = 1.5.dp.toPx()),
        )

        // Animated glowing Mint scan beam
        val beamY = top + frameSize * beamProgress
        val beamPad = 14.dp.toPx()
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color(0x005EEAD4),
                    Color(0xFF5EEAD4),
                    Color(0x005EEAD4),
                ),
                startX = left + beamPad,
                endX = left + frameSize - beamPad,
            ),
            start = Offset(left + beamPad, beamY),
            end = Offset(left + frameSize - beamPad, beamY),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round,
        )

        // 4 crisp corner brackets matching Mẫu 1 Emerald Scan Pulse
        val strokePx = 4.5.dp.toPx()
        val arm = 30.dp.toPx()
        val r = cornerRadius
        val right = left + frameSize
        val bottom = top + frameSize
        val cornerBrush = Brush.linearGradient(
            colors = listOf(Color(0xFF5EEAD4), Color(0xFF10B981)),
        )

        val brackets = Path().apply {
            // Top-left
            moveTo(left, top + arm)
            lineTo(left, top + r)
            quadraticTo(left, top, left + r, top)
            lineTo(left + arm, top)
            // Top-right
            moveTo(right - arm, top)
            lineTo(right - r, top)
            quadraticTo(right, top, right, top + r)
            lineTo(right, top + arm)
            // Bottom-left
            moveTo(left, bottom - arm)
            lineTo(left, bottom - r)
            quadraticTo(left, bottom, left + r, bottom)
            lineTo(left + arm, bottom)
            // Bottom-right
            moveTo(right - arm, bottom)
            lineTo(right - r, bottom)
            quadraticTo(right, bottom, right, bottom - r)
            lineTo(right, bottom - arm)
        }
        drawPath(
            path = brackets,
            brush = cornerBrush,
            style = Stroke(width = strokePx, cap = StrokeCap.Round),
        )
    }
}
