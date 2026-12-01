package com.quickqr.app.data

import android.content.Context
import android.content.Intent

data class InstalledBankApp(
    val packageName: String,
    val label: String,
    val colorHex: Long,
)

object InstalledBankApps {
    private val KNOWN_APPS = listOf(
        InstalledBankApp("com.mservice.momotransfer", "MoMo", 0xFFA50064L),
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

    fun getInstalled(context: Context): List<InstalledBankApp> {
        val pm = context.packageManager
        return KNOWN_APPS.filter { app ->
            pm.getLaunchIntentForPackage(app.packageName) != null
        }
    }

    fun launchApp(context: Context, packageName: String): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launchIntent)
        return true
    }
}
