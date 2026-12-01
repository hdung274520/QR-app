package com.quickqr.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.quickqr.app.data.AccountRepository
import com.quickqr.app.data.BankCatalog
import com.quickqr.app.data.MomoQrMode
import com.quickqr.app.data.PaymentAccount
import com.quickqr.app.data.PaymentProvider
import com.quickqr.app.data.ProviderKind
import com.quickqr.app.qr.QrBitmapRenderer
import com.quickqr.app.qr.VietQrGenerator
import com.quickqr.app.ui.LocalQuickQrPalette
import com.quickqr.app.ui.QuickQrTheme
import java.io.File
import java.io.FileOutputStream

private enum class PopupStep {
    INPUT,
    QR,
}

private data class LaunchArgs(
    val amountDigits: String = "",
    val memo: String? = null,
    val bankBin: String? = null,
    val accountNumber: String? = null,
    val accountName: String? = null,
    val momoMode: MomoQrMode? = null,
    val autoScan: Boolean = false,
)

private val Md3EmphasizedEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

class MainActivity : ComponentActivity() {
    private var reloadTick by mutableIntStateOf(0)
    private var launchArgs by mutableStateOf(LaunchArgs())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyBackdropBlur()
        launchArgs = parseIntentArgs(intent)

        setContent {
            QuickQrTheme {
                FloatingQrPopupScreen(
                    reloadTick = reloadTick,
                    launchArgs = launchArgs,
                    onKeepScreenAwake = { awake, maxBright ->
                        if (awake) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        }
                        val lp = window.attributes
                        lp.screenBrightness = if (awake && maxBright) 1.0f else -1.0f
                        window.attributes = lp
                    },
                    onOpenManageAccounts = {
                        startActivity(Intent(this, ManageAccountsActivity::class.java))
                    },
                    onDismissPopup = { finish() },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        reloadTick++
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        launchArgs = parseIntentArgs(intent)
        reloadTick++
    }

    private fun applyBackdropBlur() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            window.attributes = window.attributes.apply {
                blurBehindRadius = 96
                dimAmount = 0.58f
            }
        }
    }

    private fun parseIntentArgs(intent: Intent?): LaunchArgs {
        val data = intent?.data ?: return LaunchArgs()
        val rawAmount = data.getQueryParameter("amount") ?: data.getQueryParameter("a") ?: ""
        val digits = rawAmount.replace(Regex("[^\\d]"), "").take(11)
        val memo = data.getQueryParameter("memo") ?: data.getQueryParameter("m")
        val rawBank = data.getQueryParameter("bank") ?: data.getQueryParameter("bin")
        val bankBin = rawBank?.let {
            BankCatalog.findProvider(it)?.bin ?: it.takeIf { b -> Regex("^\\d{6}$").matches(b) }
        }
        val stk = data.getQueryParameter("stk") ?: data.getQueryParameter("acc") ?: data.getQueryParameter("phone")
        val name = data.getQueryParameter("name")
        val qr = data.getQueryParameter("qr")
        val scan = data.getQueryParameter("scan")
        return LaunchArgs(
            amountDigits = digits,
            memo = memo,
            bankBin = bankBin,
            accountNumber = stk,
            accountName = name,
            momoMode = qr?.let { MomoQrMode.fromWire(it) },
            autoScan = scan == "1" || scan == "true",
        )
    }
}

@Composable
private fun FloatingQrPopupScreen(
    reloadTick: Int,
    launchArgs: LaunchArgs,
    onKeepScreenAwake: (awake: Boolean, maxBrightness: Boolean) -> Unit,
    onOpenManageAccounts: () -> Unit,
    onDismissPopup: () -> Unit,
) {
    val context = LocalContext.current
    val palette = LocalQuickQrPalette.current
    val repo = remember(context) { AccountRepository(context) }

    var accounts by remember { mutableStateOf(repo.loadAccounts()) }
    var activeId by remember { mutableStateOf(repo.loadActiveAccountId()) }
    var quickAmounts by remember { mutableStateOf(repo.loadQuickAmounts()) }

    var step by remember { mutableStateOf(if (launchArgs.autoScan) PopupStep.QR else PopupStep.INPUT) }
    var amountDigits by remember { mutableStateOf(launchArgs.amountDigits) }
    var memo by remember { mutableStateOf(launchArgs.memo ?: "") }
    var maxBright by remember { mutableStateOf(false) }

    LaunchedEffect(reloadTick) {
        accounts = repo.loadAccounts()
        activeId = repo.loadActiveAccountId()
        quickAmounts = repo.loadQuickAmounts()
        if (activeId.isEmpty() || accounts.none { it.id == activeId }) {
            activeId = accounts.firstOrNull()?.id ?: ""
        }
        if (memo.isEmpty()) {
            val currentAcc = accounts.firstOrNull { it.id == activeId } ?: accounts.firstOrNull()
            if (currentAcc != null && currentAcc.defaultMemo.isNotEmpty()) {
                memo = currentAcc.defaultMemo
            }
        }
    }

    LaunchedEffect(launchArgs) {
        if (launchArgs.amountDigits.isNotEmpty()) amountDigits = launchArgs.amountDigits
        if (launchArgs.memo != null) memo = launchArgs.memo
        if (launchArgs.autoScan) step = PopupStep.QR
    }

    val urlOverrideAccount = remember(launchArgs) {
        if (!launchArgs.accountNumber.isNullOrBlank()) {
            val bin = launchArgs.bankBin ?: BankCatalog.DEFAULT_BANK_BIN
            PaymentAccount(
                id = "url-override",
                bankBin = bin,
                accountNumber = launchArgs.accountNumber,
                accountName = launchArgs.accountName ?: "",
                defaultMemo = "",
                momoMode = launchArgs.momoMode ?: MomoQrMode.VIETQR,
            )
        } else {
            null
        }
    }

    val activeAccount = remember(accounts, activeId, urlOverrideAccount) {
        accounts.firstOrNull { it.id == activeId } ?: urlOverrideAccount ?: accounts.firstOrNull()
    }
    val provider = remember(activeAccount?.bankBin) {
        BankCatalog.getProviderOrDefault(activeAccount?.bankBin ?: BankCatalog.DEFAULT_BANK_BIN)
    }
    val brandColor = Color(provider.colorHex)

    val amountValue = amountDigits.toLongOrNull() ?: 0L
    val payload = remember(activeAccount, amountValue, memo) {
        if (activeAccount == null) "" else VietQrGenerator.buildPaymentQrPayload(activeAccount, amountValue, memo)
    }

    DisposableEffect(step, maxBright) {
        onKeepScreenAwake(step == PopupStep.QR, maxBright)
        onDispose {
            onKeepScreenAwake(false, false)
        }
    }

    // Translucent centered backdrop: tapping outside dismisses popup back to underlying app
    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismissPopup,
            )
            .padding(horizontal = 16.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .border(1.dp, palette.borderSubtle, RoundedCornerShape(28.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
            shape = RoundedCornerShape(28.dp),
            color = palette.popupSurface,
            shadowElevation = 20.dp,
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                // Expressive One UI header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 10.dp, top = 16.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (step == PopupStep.QR) {
                            IconButton(
                                onClick = { step = PopupStep.INPUT },
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(palette.chipSurface),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Quay lại",
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(if (activeAccount != null) brandColor else palette.primaryTeal),
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            val isMomoNative =
                                provider.supportsNativeMomo && activeAccount?.momoMode == MomoQrMode.NATIVE
                            Text(
                                text = if (step == PopupStep.INPUT) {
                                    "Nhận tiền nhanh"
                                } else {
                                    "${provider.shortName} · ${if (isMomoNative) "MoMo QR" else "VietQR"}"
                                },
                                color = palette.textPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (step == PopupStep.INPUT) {
                                    if (activeAccount != null) {
                                        "${provider.shortName} · ${VietQrGenerator.formatAccountDisplay(activeAccount.accountNumber, provider.kind)}"
                                    } else {
                                        "Chưa lưu tài khoản"
                                    }
                                } else if (isMomoNative) {
                                    "Quét bằng app MoMo · Nội bộ"
                                } else {
                                    "NAPAS 247 · BIN ${provider.bin}"
                                },
                                color = palette.textSecondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onOpenManageAccounts,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(palette.chipSurface),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = "Quản lý STK",
                                tint = palette.textPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(
                            onClick = onDismissPopup,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(palette.chipSurface),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Đóng",
                                tint = palette.textPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                // Body
                if (activeAccount == null) {
                    Column(
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = "Thêm tài khoản ngân hàng hoặc ví MoMo để tạo QR ngay từ cửa sổ nổi.",
                            fontSize = 14.sp,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                        Button(
                            onClick = onOpenManageAccounts,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primaryTeal),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Thêm ngân hàng / MoMo", fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    val displayedAccounts = remember(accounts, activeAccount) {
                        if (accounts.any { it.id == activeAccount.id }) {
                            accounts
                        } else {
                            listOf(activeAccount) + accounts
                        }
                    }

                    AnimatedContent(
                        targetState = step,
                        transitionSpec = {
                            val toQr = targetState == PopupStep.QR
                            (slideInHorizontally(
                                animationSpec = tween(240, easing = Md3EmphasizedEasing),
                                initialOffsetX = { fullWidth -> if (toQr) fullWidth / 3 else -fullWidth / 3 },
                            ) + fadeIn(tween(200))) togetherWith
                                (slideOutHorizontally(
                                    animationSpec = tween(220, easing = Md3EmphasizedEasing),
                                    targetOffsetX = { fullWidth -> if (toQr) -fullWidth / 3 else fullWidth / 3 },
                                ) + fadeOut(tween(160)))
                        },
                        label = "PopupStepTransition",
                    ) { targetStep ->
                        if (targetStep == PopupStep.INPUT) {
                            PopupInputStep(
                                accounts = displayedAccounts,
                                activeAccount = activeAccount,
                                provider = provider,
                                brandColor = brandColor,
                                amountDigits = amountDigits,
                                memo = memo,
                                quickAmounts = quickAmounts,
                                onSelectAccount = { acc ->
                                    val prevDefault = activeAccount.defaultMemo
                                    activeId = acc.id
                                    repo.saveActiveAccountId(acc.id)
                                    if (memo.isEmpty() || memo == prevDefault) {
                                        memo = acc.defaultMemo
                                    }
                                },
                                onAmountDigitsChange = { amountDigits = it },
                                onMemoChange = { memo = it },
                                onManageAccounts = onOpenManageAccounts,
                                onGenerateQr = { step = PopupStep.QR },
                            )
                        } else {
                            PopupQrStep(
                                account = activeAccount,
                                provider = provider,
                                brandColor = brandColor,
                                payload = payload,
                                amountValue = amountValue,
                                memo = memo,
                                maxBright = maxBright,
                                onToggleMaxBright = { maxBright = !maxBright },
                                onChangeMomoMode = { mode ->
                                    val updated = activeAccount.copy(momoMode = mode)
                                    accounts = repo.upsertAccount(updated)
                                },
                                onCopyAccount = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("STK", activeAccount.accountNumber))
                                    Toast.makeText(context, "Đã chép ${activeAccount.accountNumber}", Toast.LENGTH_SHORT).show()
                                },
                                onShareCard = {
                                    shareQrCard(context, payload, provider, activeAccount, amountValue, memo)
                                },
                                onBackToInput = { step = PopupStep.INPUT },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PopupInputStep(
    accounts: List<PaymentAccount>,
    activeAccount: PaymentAccount,
    provider: PaymentProvider,
    brandColor: Color,
    amountDigits: String,
    memo: String,
    quickAmounts: List<Long>,
    onSelectAccount: (PaymentAccount) -> Unit,
    onAmountDigitsChange: (String) -> Unit,
    onMemoChange: (String) -> Unit,
    onManageAccounts: () -> Unit,
    onGenerateQr: () -> Unit,
) {
    val palette = LocalQuickQrPalette.current
    val amountValue = amountDigits.toLongOrNull() ?: 0L
    val words = if (amountValue > 0L) VietQrGenerator.readVndInVietnamese(amountValue) else ""

    Column(
        modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Horizontal pill carousel (no OS scrollbar, smooth 1-tap switching)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Chọn ngân hàng / Ví",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textSecondary,
            )
            TextButton(
                onClick = onManageAccounts,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "+ Quản lý STK",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryTeal,
                )
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(accounts, key = { it.id }) { acc ->
                val prov = BankCatalog.getProviderOrDefault(acc.bankBin)
                val selected = acc.id == activeAccount.id
                val suffix = acc.accountNumber.takeLast(4)
                val chipTitle = buildString {
                    append(prov.shortName)
                    if (acc.label.isNotBlank()) append(" (${acc.label})") else append(" ···$suffix")
                }

                Row(
                    modifier = Modifier
                        .height(42.dp)
                        .clip(CircleShape)
                        .background(if (selected) Color(prov.colorHex) else palette.chipSurface)
                        .clickable { onSelectAccount(acc) }
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (selected) Color.White else Color(prov.colorHex)),
                    )
                    Text(
                        text = chipTitle,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Color.White else palette.textPrimary,
                        maxLines = 1,
                    )
                }
            }
        }

        // One UI Tonal Amount Container
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(palette.container)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Số tiền nhận (VNĐ)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textSecondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (amountValue in 1L..999_999L) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.primaryTeal.copy(alpha = 0.16f))
                                .clickable {
                                    val next = amountValue * 1000L
                                    if (next <= 99_999_999_999L) onAmountDigitsChange(next.toString())
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "×1.000",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.primaryTeal,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.chipSurface)
                            .clickable {
                                val next = amountValue + 10_000L
                                if (next <= 99_999_999_999L) onAmountDigitsChange(next.toString())
                            }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "+10k",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.accentHint,
                        )
                    }
                }
            }

            OutlinedTextField(
                value = amountDigits,
                onValueChange = { raw ->
                    onAmountDigitsChange(raw.replace(Regex("[^\\d]"), "").take(11))
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Để trống nếu người gửi tự nhập", fontSize = 13.sp) },
                suffix = {
                    Text(
                        text = "₫",
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = palette.textSecondary,
                    )
                },
                supportingText = if (amountValue > 0L) {
                    {
                        Text(
                            text = "${VietQrGenerator.formatVnd(amountValue)} ₫ · $words",
                            color = palette.accentHint,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                        )
                    }
                } else null,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { onGenerateQr() }),
                shape = RoundedCornerShape(16.dp),
            )

            // Selected account summary line
            val formattedStk = VietQrGenerator.formatAccountDisplay(activeAccount.accountNumber, provider.kind)
            Text(
                text = "${provider.shortName} · $formattedStk" +
                    if (activeAccount.accountName.isNotBlank()) " · ${activeAccount.accountName}" else "",
                fontSize = 11.5.sp,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Pill quick amounts (2 rows of 3, >= 8dp gap)
        quickAmounts.chunked(3).forEach { rowValues ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowValues.forEach { valAmt ->
                    val isSel = amountValue == valAmt
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(CircleShape)
                            .background(if (isSel) palette.selectedChipBg else palette.chipSurface)
                            .clickable { onAmountDigitsChange(valAmt.toString()) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = VietQrGenerator.formatVnd(valAmt),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = if (isSel) palette.selectedChipText else palette.textPrimary,
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = memo,
            onValueChange = { onMemoChange(it.take(50)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Nội dung chuyển khoản (tùy chọn)", fontSize = 12.sp) },
            shape = RoundedCornerShape(16.dp),
        )

        Button(
            onClick = onGenerateQr,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = brandColor, contentColor = Color.White),
        ) {
            Text("Hiện mã QR", fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PopupQrStep(
    account: PaymentAccount,
    provider: PaymentProvider,
    brandColor: Color,
    payload: String,
    amountValue: Long,
    memo: String,
    maxBright: Boolean,
    onToggleMaxBright: () -> Unit,
    onChangeMomoMode: (MomoQrMode) -> Unit,
    onCopyAccount: () -> Unit,
    onShareCard: () -> Unit,
    onBackToInput: () -> Unit,
) {
    val palette = LocalQuickQrPalette.current
    val qrBitmap: Bitmap? = remember(payload) { QrBitmapRenderer.renderQrBitmap(payload, 620) }
    val prefix = if (provider.kind == ProviderKind.EWALLET) "SĐT" else "STK"
    val words = if (amountValue > 0L) VietQrGenerator.readVndInVietnamese(amountValue) else ""

    Column(
        modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (provider.supportsNativeMomo) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(palette.container)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(
                    MomoQrMode.VIETQR to "VietQR (Mọi NH)",
                    MomoQrMode.NATIVE to "MoMo nội bộ (2|99|)",
                ).forEach { (mode, title) ->
                    val active = account.momoMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(CircleShape)
                            .background(if (active) Color(0xFFA50064) else Color.Transparent)
                            .clickable { onChangeMomoMode(mode) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = title,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (active) Color.White else palette.textSecondary,
                        )
                    }
                }
            }
        }

        // Always pure white QR card with generous quiet zone so dark mode never breaks scanning
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White)
                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(22.dp))
                .padding(14.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (qrBitmap != null) {
                Image(
                    bitmap = qrBitmap.asImageBitmap(),
                    contentDescription = "Mã QR nhận tiền",
                    modifier = Modifier.size(226.dp),
                )
            } else {
                Text("Không thể tạo mã QR", color = Color(0xFFBE123C), fontSize = 13.sp)
            }
        }

        if (amountValue > 0L) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${VietQrGenerator.formatVnd(amountValue)} ₫",
                    fontSize = 29.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    color = if (palette.isDark) palette.textPrimary else brandColor,
                )
                if (words.isNotEmpty()) {
                    Text(text = words, fontSize = 12.sp, color = palette.textSecondary)
                }
            }
        } else {
            Text(
                text = "Người chuyển tự nhập số tiền khi quét",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = palette.textSecondary,
            )
        }

        HorizontalDivider(color = palette.borderSubtle)

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (account.accountName.isNotBlank()) {
                Text(
                    text = VietQrGenerator.normalizeAscii(account.accountName).uppercase(),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                )
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(palette.container)
                    .clickable(onClick = onCopyAccount)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Text(
                    text = "$prefix: ${VietQrGenerator.formatAccountDisplay(account.accountNumber, provider.kind)} · Chạm chép",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                    color = palette.textPrimary,
                )
            }
            val cleanMemo = VietQrGenerator.normalizeAscii(memo).take(50)
            if (cleanMemo.isNotEmpty()) {
                Text(
                    text = "Nội dung: $cleanMemo",
                    fontSize = 12.sp,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }
        }

        // Bottom thumb-zone pill actions (>= 46dp touch targets, 8dp gap)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onBackToInput,
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
                shape = CircleShape,
            ) {
                Text("Nhập lại", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = onToggleMaxBright,
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
                shape = CircleShape,
            ) {
                Text(
                    text = if (maxBright) "Sáng: Bật" else "Độ sáng",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            Button(
                onClick = onShareCard,
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = brandColor, contentColor = Color.White),
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.size(4.dp))
                Text("Chia sẻ", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun shareQrCard(
    context: Context,
    payload: String,
    provider: PaymentProvider,
    account: PaymentAccount,
    amount: Long,
    memo: String,
) {
    val cardBitmap = QrBitmapRenderer.renderShareableCard(payload, provider, account, amount, memo)
    if (cardBitmap == null) {
        Toast.makeText(context, "Không thể tạo ảnh QR", Toast.LENGTH_SHORT).show()
        return
    }
    runCatching {
        val dir = File(context.cacheDir, "qr_cards").apply { mkdirs() }
        val file = File(dir, "QuickQR_${provider.code}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            cardBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Chia sẻ mã QR"))
    }.onFailure {
        Toast.makeText(context, "Không thể chia sẻ ảnh QR", Toast.LENGTH_SHORT).show()
    }
}
