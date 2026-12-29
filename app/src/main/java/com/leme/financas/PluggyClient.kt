package com.leme.financas

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object PluggyClient {
    private const val BASE = "https://api.pluggy.ai"

    fun fetchSnapshot(clientId: String, clientSecret: String, itemIdsRaw: String, monthLabel: String): FinanceSnapshot {
        val apiKey = authenticate(clientId, clientSecret)
        val itemIds = itemIdsRaw.split(",", ";", "\n").map { it.trim() }.filter { it.isNotEmpty() }
        if (itemIds.isEmpty()) {
            throw IllegalArgumentException("Informe pelo menos um itemId da sua conta Pluggy.")
        }

        val accounts = mutableListOf<BankAccount>()
        val transactions = mutableListOf<FinanceTx>()
        var cardBill = 0.0
        var income = 0.0
        var expense = 0.0

        for (itemId in itemIds) {
            val accJson = getJson("$BASE/accounts?itemId=$itemId", apiKey)
            val results = accJson.optJSONArray("results") ?: continue
            for (i in 0 until results.length()) {
                val acc = results.getJSONObject(i)
                val accId = acc.optString("id", "")
                val name = acc.optString("name", "Conta")
                val type = acc.optString("type", "")
                val balance = acc.optDouble("balance", 0.0)
                if (type.equals("CREDIT", true)) {
                    cardBill += balance
                } else {
                    val badge = when {
                        name.contains("Nu", true) -> "nu"
                        name.contains("Mercado", true) -> "MP"
                        name.contains("Brasil", true) -> "BB"
                        else -> name.take(2).uppercase()
                    }
                    val (bg, fg) = when (badge) {
                        "nu" -> 0xFFF3E8FF.toInt() to 0xFF7C3AED.toInt()
                        "MP" -> 0xFFE0F2FE.toInt() to 0xFF0284C7.toInt()
                        "BB" -> 0xFFFEF9C3.toInt() to 0xFF1D4ED8.toInt()
                        else -> 0xFFE2E8F0.toInt() to 0xFF0F172A.toInt()
                    }
                    accounts.add(BankAccount(name, balance, badge, bg, fg))
                }

                if (accId.isNotEmpty()) {
                    try {
                        val txJson = getJson("$BASE/transactions?accountId=$accId&pageSize=30", apiKey)
                        val txArr = txJson.optJSONArray("results") ?: continue
                        for (j in 0 until txArr.length()) {
                            val t = txArr.getJSONObject(j)
                            val amount = t.optDouble("amount", 0.0)
                            if (amount >= 0) income += amount else expense += -amount
                            transactions.add(
                                FinanceTx(
                                    id = t.optString("id", "$accId-$j"),
                                    description = t.optString("description", "Transação"),
                                    category = t.optString("category", "Outros"),
                                    date = t.optString("date", "").take(10),
                                    amount = amount,
                                    accountName = name
                                )
                            )
                        }
                    } catch (_: Exception) {
                    }
                }
            }
        }

        return FinanceSnapshot(
            monthLabel = monthLabel,
            income = income,
            expense = expense,
            predictedLabel = "salário + DEJEM • cai 08/01",
            predictedAmount = 8540.60,
            cardTitle = "Cartão Nubank",
            cardSubtitle = "Fatura $monthLabel • Open Finance",
            cardBill = cardBill,
            investments = 2571.70,
            accounts = accounts.ifEmpty { FinanceStore.defaultSnapshot(monthLabel).accounts },
            transactions = transactions,
            isLivePluggy = true
        )
    }

    private fun authenticate(clientId: String, clientSecret: String): String {
        val conn = URL("$BASE/auth").openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.doOutput = true
        conn.connectTimeout = 15000
        conn.readTimeout = 20000
        conn.setRequestProperty("Content-Type", "application/json")
        val payload = JSONObject().put("clientId", clientId).put("clientSecret", clientSecret).toString()
        conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader(Charsets.UTF_8)?.readText() ?: ""
        if (code !in 200..299) throw IllegalStateException("Pluggy Auth HTTP $code")
        return JSONObject(body).getString("apiKey")
    }

    private fun getJson(url: String, apiKey: String): JSONObject {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.connectTimeout = 15000
        conn.readTimeout = 25000
        conn.setRequestProperty("X-API-KEY", apiKey)
        val code = conn.responseCode
        val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader(Charsets.UTF_8)?.readText() ?: ""
        if (code !in 200..299) throw IllegalStateException("Pluggy HTTP $code")
        return JSONObject(body)
    }
}
