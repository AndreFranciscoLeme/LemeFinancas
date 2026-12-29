package com.leme.financas

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Locale

data class BankAccount(
    val name: String,
    val balance: Double,
    val badge: String,
    val badgeBg: Int,
    val badgeTxt: Int
)

data class FinanceTx(
    val id: String,
    val description: String,
    val category: String,
    val date: String,
    val amount: Double, // positive = income, negative = expense
    val accountName: String
)

data class FinanceSnapshot(
    val monthLabel: String,
    val income: Double,
    val expense: Double,
    val predictedLabel: String,
    val predictedAmount: Double,
    val cardTitle: String,
    val cardSubtitle: String,
    val cardBill: Double,
    val investments: Double,
    val accounts: List<BankAccount>,
    val transactions: List<FinanceTx>,
    val isLivePluggy: Boolean = false
)

object FinanceStore {
    private const val PREFS = "leme_financas_prefs"
    private const val KEY_CLIENT_ID = "pluggy_client_id"
    private const val KEY_CLIENT_SECRET = "pluggy_client_secret"
    private const val KEY_ITEM_IDS = "pluggy_item_ids"
    private const val KEY_HIDE = "hide_values"
    private const val KEY_CACHED_JSON = "cached_snapshot_json"

    private val brlFmt: NumberFormat = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))

    fun formatBrl(value: Double, hidden: Boolean = false): String {
        if (hidden) return "R$ •••••"
        return brlFmt.format(value)
    }

    fun isHidden(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_HIDE, false)

    fun setHidden(context: Context, hidden: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_HIDE, hidden).apply()
    }

    fun getPluggyCreds(context: Context): Triple<String, String, String> {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return Triple(
            p.getString(KEY_CLIENT_ID, "") ?: "",
            p.getString(KEY_CLIENT_SECRET, "") ?: "",
            p.getString(KEY_ITEM_IDS, "") ?: ""
        )
    }

    fun savePluggyCreds(context: Context, clientId: String, clientSecret: String, itemIds: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_CLIENT_ID, clientId.trim())
            .putString(KEY_CLIENT_SECRET, clientSecret.trim())
            .putString(KEY_ITEM_IDS, itemIds.trim())
            .apply()
    }

    fun defaultSnapshot(monthLabel: String = "jan/2027"): FinanceSnapshot {
        return FinanceSnapshot(
            monthLabel = monthLabel,
            income = 8828.60,
            expense = 12470.19,
            predictedLabel = "salário + DEJEM • cai 08/01",
            predictedAmount = 8540.60,
            cardTitle = "Cartão Nubank",
            cardSubtitle = "Fatura $monthLabel • vence 08/01",
            cardBill = 7798.69,
            investments = 2571.70,
            accounts = listOf(
                BankAccount("Nubank", 0.57, "nu", 0xFFF3E8FF.toInt(), 0xFF7C3AED.toInt()),
                BankAccount("Mercado Pago", 470.08, "MP", 0xFFE0F2FE.toInt(), 0xFF0284C7.toInt()),
                BankAccount("Banco do Brasil", 0.00, "BB", 0xFFFEF9C3.toInt(), 0xFF1D4ED8.toInt())
            ),
            transactions = listOf(
                FinanceTx("1", "Financiamento casa", "Financiamento", "05/01/2027", -3117.55, "Nubank"),
                FinanceTx("2", "Supermercado & Padaria", "Alimentação", "04/01/2027", -2494.04, "Nubank"),
                FinanceTx("3", "Compras online", "Compras", "03/01/2027", -1745.83, "Nubank"),
                FinanceTx("4", "Farmácia & Exames", "Saúde", "02/01/2027", -1122.32, "Mercado Pago"),
                FinanceTx("5", "Combustível & Revisão", "Veículo", "02/01/2027", -1122.32, "Nubank"),
                FinanceTx("6", "Outros gastos", "Outros", "01/01/2027", -2868.13, "Nubank"),
                FinanceTx("7", "Salário PMESP", "Salário", "01/01/2027", 6540.60, "Banco do Brasil"),
                FinanceTx("8", "DEJEM / Delegada", "Extra", "01/01/2027", 2288.00, "Banco do Brasil")
            ),
            isLivePluggy = false
        )
    }

    fun saveCachedSnapshot(context: Context, snap: FinanceSnapshot) {
        val accArr = JSONArray()
        snap.accounts.forEach { a ->
            accArr.put(JSONObject().apply {
                put("name", a.name); put("balance", a.balance)
                put("badge", a.badge); put("badgeBg", a.badgeBg); put("badgeTxt", a.badgeTxt)
            })
        }
        val txArr = JSONArray()
        snap.transactions.forEach { t ->
            txArr.put(JSONObject().apply {
                put("id", t.id); put("desc", t.description); put("cat", t.category)
                put("date", t.date); put("amount", t.amount); put("acc", t.accountName)
            })
        }
        val root = JSONObject().apply {
            put("monthLabel", snap.monthLabel)
            put("income", snap.income)
            put("expense", snap.expense)
            put("predictedLabel", snap.predictedLabel)
            put("predictedAmount", snap.predictedAmount)
            put("cardTitle", snap.cardTitle)
            put("cardSubtitle", snap.cardSubtitle)
            put("cardBill", snap.cardBill)
            put("investments", snap.investments)
            put("isLivePluggy", snap.isLivePluggy)
            put("accounts", accArr)
            put("transactions", txArr)
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_CACHED_JSON, root.toString()).apply()
    }

    fun loadSnapshot(context: Context): FinanceSnapshot {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_CACHED_JSON, null) ?: return defaultSnapshot()
        return try {
            val root = JSONObject(raw)
            val accs = mutableListOf<BankAccount>()
            val accArr = root.optJSONArray("accounts") ?: JSONArray()
            for (i in 0 until accArr.length()) {
                val o = accArr.getJSONObject(i)
                accs.add(
                    BankAccount(
                        o.getString("name"),
                        o.getDouble("balance"),
                        o.optString("badge", "BK"),
                        o.optInt("badgeBg", 0xFFE2E8F0.toInt()),
                        o.optInt("badgeTxt", 0xFF0F172A.toInt())
                    )
                )
            }
            val txs = mutableListOf<FinanceTx>()
            val txArr = root.optJSONArray("transactions") ?: JSONArray()
            for (i in 0 until txArr.length()) {
                val o = txArr.getJSONObject(i)
                txs.add(
                    FinanceTx(
                        o.getString("id"),
                        o.getString("desc"),
                        o.optString("cat", "Outros"),
                        o.optString("date", ""),
                        o.getDouble("amount"),
                        o.optString("acc", "")
                    )
                )
            }
            FinanceSnapshot(
                monthLabel = root.optString("monthLabel", "jan/2027"),
                income = root.optDouble("income", 0.0),
                expense = root.optDouble("expense", 0.0),
                predictedLabel = root.optString("predictedLabel", "salário + DEJEM • cai 08/01"),
                predictedAmount = root.optDouble("predictedAmount", 0.0),
                cardTitle = root.optString("cardTitle", "Cartão Nubank"),
                cardSubtitle = root.optString("cardSubtitle", "Fatura aberta"),
                cardBill = root.optDouble("cardBill", 0.0),
                investments = root.optDouble("investments", 0.0),
                accounts = accs,
                transactions = txs,
                isLivePluggy = root.optBoolean("isLivePluggy", true)
            )
        } catch (_: Exception) {
            defaultSnapshot()
        }
    }
}
