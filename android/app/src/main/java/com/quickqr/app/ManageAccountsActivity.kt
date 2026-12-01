package com.quickqr.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quickqr.app.data.AccountRepository
import com.quickqr.app.data.BankCatalog
import com.quickqr.app.data.MomoQrMode
import com.quickqr.app.data.PaymentAccount
import com.quickqr.app.data.ProviderKind
import com.quickqr.app.qr.VietQrGenerator
import com.quickqr.app.ui.LocalQuickQrPalette
import com.quickqr.app.ui.QuickQrTheme

class ManageAccountsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            QuickQrTheme {
                ManageAccountsScreen(onBack = { finish() })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManageAccountsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val palette = LocalQuickQrPalette.current
    val repo = remember(context) { AccountRepository(context) }

    var accounts by remember { mutableStateOf(repo.loadAccounts()) }
    var activeId by remember { mutableStateOf(repo.loadActiveAccountId()) }

    var editingId by remember { mutableStateOf<String?>(null) }
    var selectedBin by remember { mutableStateOf(BankCatalog.DEFAULT_BANK_BIN) }
    var accountNumber by remember { mutableStateOf("") }
    var accountName by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("") }
    var defaultMemo by remember { mutableStateOf("") }
    var momoMode by remember { mutableStateOf(MomoQrMode.VIETQR) }
    var formError by remember { mutableStateOf<String?>(null) }
    var showBankPickerDialog by remember { mutableStateOf(false) }

    val provider = remember(selectedBin) { BankCatalog.getProviderOrDefault(selectedBin) }
    val isEwallet = provider.kind == ProviderKind.EWALLET
    val isMomo = provider.bin == BankCatalog.MOMO_BIN

    fun resetForm() {
        editingId = null
        selectedBin = BankCatalog.DEFAULT_BANK_BIN
        accountNumber = ""
        accountName = ""
        label = ""
        defaultMemo = ""
        momoMode = MomoQrMode.VIETQR
        formError = null
    }

    Scaffold(
        containerColor = palette.pageBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Ngân hàng & Ví MoMo",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = palette.textPrimary,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Quay lại",
                            tint = palette.textPrimary,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = palette.cardSurface,
                    titleContentColor = palette.textPrimary,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (accounts.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = palette.cardSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(24.dp)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Tài khoản đã lưu (${accounts.size})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = palette.textPrimary,
                            )
                            if (editingId != null) {
                                TextButton(onClick = { resetForm() }) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Thêm mới", fontSize = 12.sp)
                                }
                            }
                        }

                        accounts.forEach { acc ->
                            val prov = BankCatalog.getProviderOrDefault(acc.bankBin)
                            val isActive = acc.id == activeId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (isActive) palette.container else palette.pageBackground)
                                    .border(
                                        width = if (isActive) 1.5.dp else 1.dp,
                                        color = if (isActive) palette.primaryTeal else palette.borderSubtle,
                                        shape = RoundedCornerShape(18.dp),
                                    )
                                    .clickable {
                                        activeId = acc.id
                                        repo.saveActiveAccountId(acc.id)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color(prov.colorHex)),
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 10.dp),
                                ) {
                                    val header = buildString {
                                        append(prov.shortName)
                                        if (acc.label.isNotBlank()) append(" (${acc.label})")
                                        if (isActive) append(" · Đang chọn")
                                    }
                                    Text(
                                        text = header,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = palette.textPrimary,
                                    )
                                    Text(
                                        text = VietQrGenerator.formatAccountDisplay(acc.accountNumber, prov.kind),
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 13.sp,
                                        color = palette.textSecondary,
                                    )
                                    if (acc.accountName.isNotBlank()) {
                                        Text(
                                            text = acc.accountName,
                                            fontSize = 12.sp,
                                            color = palette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        editingId = acc.id
                                        selectedBin = acc.bankBin
                                        accountNumber = acc.accountNumber
                                        accountName = acc.accountName
                                        label = acc.label
                                        defaultMemo = acc.defaultMemo
                                        momoMode = acc.momoMode
                                        formError = null
                                    },
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Sửa", tint = palette.textSecondary)
                                }

                                IconButton(
                                    onClick = {
                                        accounts = repo.deleteAccount(acc.id)
                                        activeId = repo.loadActiveAccountId()
                                        if (editingId == acc.id) resetForm()
                                    },
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Xóa", tint = palette.destructive)
                                }
                            }
                        }
                    }
                }
            }

            // Form Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = palette.cardSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(24.dp)),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = if (editingId != null) "Cập nhật tài khoản / ví" else "Thêm tài khoản ngân hàng hoặc MoMo",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = palette.textPrimary,
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.container)
                            .border(1.dp, palette.borderSubtle, RoundedCornerShape(16.dp))
                            .clickable { showBankPickerDialog = true }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(Color(provider.colorHex)),
                            )
                            Column {
                                Text(
                                    text = "${provider.shortName} · BIN ${provider.bin}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = palette.textPrimary,
                                )
                                Text(
                                    text = provider.name,
                                    fontSize = 12.sp,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Text(
                            text = "Đổi",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primaryTeal,
                        )
                    }

                    // Horizontal pill row with no OS scrollbar
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        items(BankCatalog.popularProviders, key = { it.bin }) { p ->
                            val isSel = p.bin == provider.bin
                            Box(
                                modifier = Modifier
                                    .height(38.dp)
                                    .clip(CircleShape)
                                    .background(if (isSel) Color(p.colorHex) else palette.chipSurface)
                                    .clickable {
                                        selectedBin = p.bin
                                        formError = null
                                    }
                                    .padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = p.shortName,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSel) Color.White else palette.textPrimary,
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = accountNumber,
                        onValueChange = { raw ->
                            accountNumber = if (isEwallet) {
                                VietQrGenerator.sanitizePhoneNumber(raw)
                            } else {
                                VietQrGenerator.sanitizeAccountNumber(raw)
                            }
                            formError = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = {
                            Text(
                                if (isMomo) "Số điện thoại MoMo (bắt buộc)"
                                else if (isEwallet) "Số điện thoại ${provider.shortName} (bắt buộc)"
                                else "Số tài khoản ${provider.shortName} (bắt buộc)",
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (isEwallet) KeyboardType.Phone else KeyboardType.Ascii,
                            capitalization = KeyboardCapitalization.Characters,
                        ),
                        shape = RoundedCornerShape(16.dp),
                    )

                    if (isMomo) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Chuẩn QR mặc định cho MoMo",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textSecondary,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CircleShape)
                                    .background(palette.container)
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                listOf(
                                    MomoQrMode.VIETQR to "VietQR (971025)",
                                    MomoQrMode.NATIVE to "MoMo nội bộ (2|99|)",
                                ).forEach { (mode, title) ->
                                    val active = momoMode == mode
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                            .clip(CircleShape)
                                            .background(if (active) Color(0xFFA50064) else Color.Transparent)
                                            .clickable { momoMode = mode },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = title,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (active) Color.White else palette.textSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = accountName,
                        onValueChange = { accountName = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Tên chủ tài khoản (tùy chọn)") },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        shape = RoundedCornerShape(16.dp),
                    )

                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it.take(24) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Nhãn ngắn (VD: Cá nhân, Quán...)") },
                        shape = RoundedCornerShape(16.dp),
                    )

                    OutlinedTextField(
                        value = defaultMemo,
                        onValueChange = { defaultMemo = it.take(50) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Nội dung chuyển khoản mặc định (tùy chọn)") },
                        shape = RoundedCornerShape(16.dp),
                    )

                    if (formError != null) {
                        Text(text = formError!!, color = palette.destructive, fontSize = 13.sp)
                    }

                    Button(
                        onClick = {
                            val cleaned = if (isEwallet) {
                                VietQrGenerator.sanitizePhoneNumber(accountNumber)
                            } else {
                                VietQrGenerator.sanitizeAccountNumber(accountNumber)
                            }
                            val minLen = if (isEwallet) 9 else 6
                            if (cleaned.length < minLen) {
                                formError = if (isEwallet) {
                                    "Số điện thoại ${provider.shortName} cần ít nhất 9 chữ số."
                                } else {
                                    "Số tài khoản ${provider.shortName} cần ít nhất 6 ký tự."
                                }
                                return@Button
                            }
                            val item = PaymentAccount(
                                id = editingId ?: "acc-${System.currentTimeMillis()}",
                                bankBin = provider.bin,
                                accountNumber = cleaned,
                                accountName = VietQrGenerator.normalizeAscii(accountName).uppercase().take(40),
                                defaultMemo = VietQrGenerator.normalizeAscii(defaultMemo).take(50),
                                label = label.trim().take(24),
                                momoMode = if (isMomo) momoMode else MomoQrMode.VIETQR,
                            )
                            accounts = repo.upsertAccount(item)
                            activeId = item.id
                            resetForm()
                            Toast.makeText(context, "Đã lưu ${provider.shortName}", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(provider.colorHex),
                            contentColor = Color.White,
                        ),
                    ) {
                        Text(
                            text = if (editingId != null) "Lưu thay đổi" else "Lưu & chọn tài khoản này",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = palette.cardSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(24.dp)),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Gắn vào Samsung Modes & Routines",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = "Cài đặt → Chế độ và Lịch trình → Thì (Then) → Ứng dụng → Mở ứng dụng → QuickQR. Khi kích hoạt, cửa sổ popup mờ nền sẽ nổi ngay giữa màn hình.",
                        fontSize = 12.sp,
                        color = palette.textSecondary,
                    )
                }
            }
        }
    }

    if (showBankPickerDialog) {
        BankPickerDialog(
            selectedBin = selectedBin,
            onSelect = { bin ->
                selectedBin = bin
                formError = null
                showBankPickerDialog = false
            },
            onDismiss = { showBankPickerDialog = false },
        )
    }
}

@Composable
private fun BankPickerDialog(
    selectedBin: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalQuickQrPalette.current
    var query by remember { mutableStateOf("") }
    val results = remember(query) { BankCatalog.searchProviders(query) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardSurface,
        title = {
            Text(
                text = "Chọn ngân hàng / Ví",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = palette.textPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    placeholder = { Text("Tìm VCB, MB, TCB, MoMo, BIN...") },
                    shape = CircleShape,
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                ) {
                    items(results, key = { it.bin }) { p ->
                        val isSel = p.bin == selectedBin
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(p.bin) }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color(p.colorHex)),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${p.shortName} (${p.code})",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = palette.textPrimary,
                                    )
                                    Text(
                                        text = p.name,
                                        fontSize = 11.sp,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (isSel) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = palette.primaryTeal)
                            }
                        }
                        HorizontalDivider(color = palette.borderSubtle)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Đóng", color = palette.primaryTeal, fontWeight = FontWeight.Bold)
            }
        },
    )
}
