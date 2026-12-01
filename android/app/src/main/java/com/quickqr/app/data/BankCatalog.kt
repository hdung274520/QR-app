package com.quickqr.app.data

import java.text.Normalizer

enum class ProviderKind {
    BANK,
    EWALLET,
}

enum class MomoQrMode(val wireValue: String) {
    VIETQR("vietqr"),
    NATIVE("native");

    companion object {
        fun fromWire(value: String?): MomoQrMode =
            if (value.equals("native", ignoreCase = true)) NATIVE else VIETQR
    }
}

data class PaymentProvider(
    val bin: String,
    val code: String,
    val shortName: String,
    val name: String,
    val kind: ProviderKind,
    val colorHex: Long,
    val popular: Boolean = false,
    val supportsNativeMomo: Boolean = false,
)

data class PaymentAccount(
    val id: String,
    val bankBin: String,
    val accountNumber: String,
    val accountName: String,
    val defaultMemo: String,
    val label: String = "",
    val momoMode: MomoQrMode = MomoQrMode.VIETQR,
)

object BankCatalog {
    const val MOMO_BIN = "971025"
    const val DEFAULT_BANK_BIN = "970436"
    private const val DEFAULT_BANK_COLOR = 0xFF0F4C81L

    val providers: List<PaymentProvider> = listOf(
        PaymentProvider("971025", "MOMO", "MoMo", "Ví điện tử MoMo", ProviderKind.EWALLET, 0xFFA50064L, popular = true, supportsNativeMomo = true),
        PaymentProvider("970436", "VCB", "Vietcombank", "Ngân hàng TMCP Ngoại Thương Việt Nam", ProviderKind.BANK, 0xFF006B3DL, popular = true),
        PaymentProvider("970422", "MB", "MBBank", "Ngân hàng TMCP Quân đội", ProviderKind.BANK, 0xFF141ED2L, popular = true),
        PaymentProvider("970407", "TCB", "Techcombank", "Ngân hàng TMCP Kỹ thương Việt Nam", ProviderKind.BANK, 0xFFC8102EL, popular = true),
        PaymentProvider("970418", "BIDV", "BIDV", "Ngân hàng TMCP Đầu tư và Phát triển Việt Nam", ProviderKind.BANK, 0xFF005BAAL, popular = true),
        PaymentProvider("970415", "ICB", "VietinBank", "Ngân hàng TMCP Công thương Việt Nam", ProviderKind.BANK, 0xFF005993L, popular = true),
        PaymentProvider("970405", "VBA", "Agribank", "Ngân hàng Nông nghiệp và Phát triển Nông thôn Việt Nam", ProviderKind.BANK, 0xFF9B1C2EL, popular = true),
        PaymentProvider("970416", "ACB", "ACB", "Ngân hàng TMCP Á Châu", ProviderKind.BANK, 0xFF0052A5L, popular = true),
        PaymentProvider("970432", "VPB", "VPBank", "Ngân hàng TMCP Việt Nam Thịnh Vượng", ProviderKind.BANK, 0xFF007A43L, popular = true),
        PaymentProvider("970423", "TPB", "TPBank", "Ngân hàng TMCP Tiên Phong", ProviderKind.BANK, 0xFF662D91L, popular = true),
        PaymentProvider("970403", "STB", "Sacombank", "Ngân hàng TMCP Sài Gòn Thương Tín", ProviderKind.BANK, 0xFF0057A0L, popular = true),
        PaymentProvider("970441", "VIB", "VIB", "Ngân hàng TMCP Quốc tế Việt Nam", ProviderKind.BANK, 0xFFC85A00L, popular = true),
        PaymentProvider("970437", "HDB", "HDBank", "Ngân hàng TMCP Phát triển TP.HCM", ProviderKind.BANK, 0xFFB80F24L, popular = true),
        PaymentProvider("970443", "SHB", "SHB", "Ngân hàng TMCP Sài Gòn - Hà Nội", ProviderKind.BANK, 0xFFC45100L, popular = true),
        PaymentProvider("970448", "OCB", "OCB", "Ngân hàng TMCP Phương Đông", ProviderKind.BANK, 0xFF00703CL, popular = true),
        PaymentProvider("970426", "MSB", "MSB", "Ngân hàng TMCP Hàng Hải", ProviderKind.BANK, 0xFFC4161CL, popular = true),
        PaymentProvider("970449", "LPB", "LPBank", "Ngân hàng TMCP Lộc Phát Việt Nam", ProviderKind.BANK, 0xFF9A5B00L, popular = true),
        PaymentProvider("970431", "EIB", "Eximbank", "Ngân hàng TMCP Xuất Nhập khẩu Việt Nam", ProviderKind.BANK, 0xFF005A9CL, popular = true),
        PaymentProvider("970454", "VCCB", "BVBank", "Ngân hàng TMCP Bản Việt", ProviderKind.BANK, 0xFF005B94L, popular = true),
        PaymentProvider("546034", "CAKE", "CAKE", "Ngân hàng số CAKE by VPBank", ProviderKind.BANK, 0xFFB8006BL, popular = true),
        PaymentProvider("963388", "TIMO", "Timo", "Ngân hàng số Timo by Ban Viet Bank", ProviderKind.BANK, 0xFF5A32A3L, popular = true),
        PaymentProvider("971101", "ZALOPAY", "ZaloPay", "Ví điện tử ZaloPay", ProviderKind.EWALLET, 0xFF005CE6L, popular = true),
        PaymentProvider("971005", "VTLMONEY", "ViettelMoney", "Viettel Money", ProviderKind.EWALLET, 0xFFCC002BL, popular = true),
        PaymentProvider("971011", "VNPTMONEY", "VNPTMoney", "VNPT Money", ProviderKind.EWALLET, 0xFF005BA1L, popular = true),

        PaymentProvider("970400", "SGICB", "SaigonBank", "Ngân hàng TMCP Sài Gòn Công Thương", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("970409", "BAB", "BacABank", "Ngân hàng TMCP Bắc Á", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("970412", "PVCB", "PVcomBank", "Ngân hàng TMCP Đại Chúng Việt Nam", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("971133", "PVDB", "PVcomBank Pay", "Ngân hàng số PVcomBank", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("970414", "MBV", "MBV", "Ngân hàng TNHH MTV Việt Nam Hiện Đại", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("970419", "NCB", "NCB", "Ngân hàng TMCP Quốc Dân", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("970424", "SHBVN", "ShinhanBank", "Ngân hàng TNHH MTV Shinhan Việt Nam", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("970425", "ABB", "ABBANK", "Ngân hàng TMCP An Bình", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("970427", "VAB", "VietABank", "Ngân hàng TMCP Việt Á", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("970428", "NAB", "NamABank", "Ngân hàng TMCP Nam Á", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("970429", "SCB", "SCB", "Ngân hàng TMCP Sài Gòn", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("970430", "PGB", "PGBank", "Ngân hàng TMCP Thịnh vượng và Phát triển", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("970433", "VIETBANK", "VietBank", "Ngân hàng TMCP Việt Nam Thương Tín", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("970438", "BVB", "BaoVietBank", "Ngân hàng TMCP Bảo Việt", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("970440", "SEAB", "SeABank", "Ngân hàng TMCP Đông Nam Á", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("970446", "COOPBANK", "COOPBANK", "Ngân hàng Hợp tác xã Việt Nam", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("970452", "KLB", "KienLongBank", "Ngân hàng TMCP Kiên Long", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("963326", "TNEX", "TNEX", "TNEX by MSB", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("970406", "VIKKI", "Vikki", "Ngân hàng TNHH MTV số Vikki", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("546035", "UBANK", "Ubank", "Ngân hàng số Ubank by VPBank", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("668888", "KBANK", "KBank", "Ngân hàng Đại chúng TNHH Kasikornbank", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("458761", "HSBC", "HSBC", "Ngân hàng TNHH MTV HSBC Việt Nam", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("970457", "WVN", "Woori", "Ngân hàng TNHH MTV Woori Việt Nam", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("970458", "UOB", "UOB", "Ngân hàng United Overseas - CN TP.HCM", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("970410", "SCVN", "StandardChartered", "Standard Chartered Bank Việt Nam", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("422589", "CIMB", "CIMB", "Ngân hàng TNHH MTV CIMB Việt Nam", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("970439", "PBVN", "PublicBank", "Ngân hàng TNHH MTV Public Việt Nam", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("970434", "IVB", "IndovinaBank", "Ngân hàng TNHH Indovina", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("970442", "HLBVN", "HongLeong", "Ngân hàng TNHH MTV Hong Leong Việt Nam", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("970444", "CBB", "CBBank", "Ngân hàng Ngoại thương Công nghệ số", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("970408", "GPB", "GPBank", "Ngân hàng TM TNHH MTV Dầu Khí Toàn Cầu", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("970421", "VRB", "VRB", "Ngân hàng Liên doanh Việt - Nga", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("970462", "KBHN", "KookminHN", "Ngân hàng Kookmin - CN Hà Nội", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("970463", "KBHCM", "KookminHCM", "Ngân hàng Kookmin - CN TP.HCM", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("970455", "IBKHN", "IBKHN", "Ngân hàng Công nghiệp Hàn Quốc - CN Hà Nội", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("970456", "IBKHCM", "IBKHCM", "Ngân hàng Công nghiệp Hàn Quốc - CN TP.HCM", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("970466", "KEBHANAHCM", "KEBHanaHCM", "Ngân hàng KEB Hana - CN TP.HCM", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("970467", "KEBHANAHN", "KEBHanaHN", "Ngân hàng KEB Hana - CN Hà Nội", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("999888", "VBSP", "VBSP", "Ngân hàng Chính sách Xã hội", ProviderKind.BANK, DEFAULT_BANK_COLOR),
        PaymentProvider("971032", "MVAS", "MVAS", "Trung tâm Dịch vụ số Mobifone", ProviderKind.EWALLET, DEFAULT_BANK_COLOR),
    )

    val popularProviders: List<PaymentProvider> = providers.filter { it.popular }

    private fun normalizeSearch(input: String): String =
        Normalizer.normalize(input, Normalizer.Form.NFD)
            .replace(Regex("[\\u0300-\\u036f]"), "")
            .replace('đ', 'd')
            .replace('Đ', 'D')
            .lowercase()
            .trim()

    fun findProvider(binOrCode: String): PaymentProvider? {
        val raw = binOrCode.trim()
        if (raw.isEmpty()) return null
        val norm = normalizeSearch(raw)
        return providers.firstOrNull {
            it.bin == raw ||
                it.code.equals(raw, ignoreCase = true) ||
                normalizeSearch(it.shortName) == norm
        }
    }

    fun getProviderOrDefault(bin: String): PaymentProvider {
        findProvider(bin)?.let { return it }
        val cleanBin = bin.trim()
        if (Regex("^\\d{6}$").matches(cleanBin)) {
            return PaymentProvider(
                bin = cleanBin,
                code = cleanBin,
                shortName = "BIN $cleanBin",
                name = "Ngân hàng NAPAS ($cleanBin)",
                kind = ProviderKind.BANK,
                colorHex = DEFAULT_BANK_COLOR,
            )
        }
        return providers.first { it.bin == DEFAULT_BANK_BIN }
    }

    fun searchProviders(query: String): List<PaymentProvider> {
        val q = normalizeSearch(query)
        if (q.isEmpty()) return providers
        return providers.filter {
            it.bin.contains(q) ||
                normalizeSearch(it.code).contains(q) ||
                normalizeSearch(it.shortName).contains(q) ||
                normalizeSearch(it.name).contains(q)
        }
    }
}
