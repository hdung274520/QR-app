package com.quickqr.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class AccountRepository(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadAccounts(): List<PaymentAccount> {
        val raw = prefs.getString(KEY_ACCOUNTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val accountNumber = obj.optString("accountNumber").trim()
                    if (accountNumber.isEmpty()) continue
                    val bankBin = obj.optString("bankBin").trim().ifEmpty { BankCatalog.DEFAULT_BANK_BIN }
                    add(
                        PaymentAccount(
                            id = obj.optString("id").ifEmpty { "acc-${System.currentTimeMillis()}-$i" },
                            bankBin = bankBin,
                            accountNumber = accountNumber,
                            accountName = obj.optString("accountName"),
                            defaultMemo = obj.optString("defaultMemo"),
                            label = obj.optString("label"),
                            momoMode = if (bankBin == BankCatalog.MOMO_BIN) {
                                MomoQrMode.fromWire(obj.optString("momoMode"))
                            } else {
                                MomoQrMode.VIETQR
                            },
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveAccounts(accounts: List<PaymentAccount>) {
        val arr = JSONArray()
        accounts.forEach { acc ->
            arr.put(
                JSONObject().apply {
                    put("id", acc.id)
                    put("bankBin", acc.bankBin)
                    put("accountNumber", acc.accountNumber)
                    put("accountName", acc.accountName)
                    put("defaultMemo", acc.defaultMemo)
                    put("label", acc.label)
                    put("momoMode", acc.momoMode.wireValue)
                },
            )
        }
        prefs.edit().putString(KEY_ACCOUNTS, arr.toString()).apply()
    }

    fun loadActiveAccountId(): String = prefs.getString(KEY_ACTIVE_ID, "") ?: ""

    fun saveActiveAccountId(id: String) {
        prefs.edit().putString(KEY_ACTIVE_ID, id).apply()
    }

    fun upsertAccount(account: PaymentAccount): List<PaymentAccount> {
        val current = loadAccounts()
        val exists = current.any { it.id == account.id }
        val next = if (exists) {
            current.map { if (it.id == account.id) account else it }
        } else {
            current + account
        }
        saveAccounts(next)
        saveActiveAccountId(account.id)
        return next
    }

    fun deleteAccount(id: String): List<PaymentAccount> {
        val next = loadAccounts().filterNot { it.id == id }
        saveAccounts(next)
        if (loadActiveAccountId() == id) {
            saveActiveAccountId(next.firstOrNull()?.id ?: "")
        }
        return next
    }

    fun loadQuickAmounts(): List<Long> {
        val raw = prefs.getString(KEY_QUICK_AMOUNTS, null) ?: return DEFAULT_QUICK_AMOUNTS
        return runCatching {
            val arr = JSONArray(raw)
            val parsed = buildList {
                for (i in 0 until arr.length()) {
                    val v = arr.optLong(i, 0L)
                    if (v > 0L) add(v)
                }
            }
            if (parsed.isEmpty()) DEFAULT_QUICK_AMOUNTS else parsed.take(6)
        }.getOrDefault(DEFAULT_QUICK_AMOUNTS)
    }

    companion object {
        private const val PREFS_NAME = "quickqr_storage"
        private const val KEY_ACCOUNTS = "accounts_v1"
        private const val KEY_ACTIVE_ID = "active_account_id_v1"
        private const val KEY_QUICK_AMOUNTS = "quick_amounts_v1"

        val DEFAULT_QUICK_AMOUNTS = listOf(20_000L, 50_000L, 100_000L, 200_000L, 500_000L, 1_000_000L)
    }
}
