package com.leme.financas

import android.app.AlertDialog
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.card.MaterialCardView
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {

    private lateinit var snapshot: FinanceSnapshot
    private var currentTab = 0 // 0=Início, 1=Receitas, 2=Despesas, 3=Investimentos
    private val months = listOf("nov/2026", "dez/2026", "jan/2027", "fev/2027", "mar/2027")
    private var monthIdx = 2

    private lateinit var tvMonthBalance: TextView
    private lateinit var tvIncome: TextView
    private lateinit var tvExpense: TextView
    private lateinit var tvPredictedLabel: TextView
    private lateinit var tvPredictedAmount: TextView
    private lateinit var tvCardTitle: TextView
    private lateinit var tvCardSubtitle: TextView
    private lateinit var tvCardBill: TextView
    private lateinit var tvAccountsTotal: TextView
    private lateinit var accountsRow: LinearLayout
    private lateinit var donutCard: MaterialCardView
    private lateinit var donutChart: DonutChartView
    private lateinit var donutLegend: LinearLayout
    private lateinit var bottomSummaryRow: LinearLayout
    private lateinit var tabListContainer: LinearLayout
    private lateinit var tvMonthLabel: TextView
    private lateinit var btnHide: TextView
    private lateinit var tvVersionFooter: TextView

    private val catColors = listOf(
        "Financiamento" to Color.parseColor("#8B5CF6"),
        "Alimentação" to Color.parseColor("#F97316"),
        "Compras" to Color.parseColor("#D946EF"),
        "Saúde" to Color.parseColor("#EF4444"),
        "Veículo" to Color.parseColor("#CA8A04"),
        "Outros" to Color.parseColor("#CBD5E1")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvMonthBalance = findViewById(R.id.tvMonthBalance)
        tvIncome = findViewById(R.id.tvIncome)
        tvExpense = findViewById(R.id.tvExpense)
        tvPredictedLabel = findViewById(R.id.tvPredictedLabel)
        tvPredictedAmount = findViewById(R.id.tvPredictedAmount)
        tvCardTitle = findViewById(R.id.tvCardTitle)
        tvCardSubtitle = findViewById(R.id.tvCardSubtitle)
        tvCardBill = findViewById(R.id.tvCardBill)
        tvAccountsTotal = findViewById(R.id.tvAccountsTotal)
        accountsRow = findViewById(R.id.accountsRow)
        donutCard = findViewById(R.id.donutCard)
        donutChart = findViewById(R.id.donutChart)
        donutLegend = findViewById(R.id.donutLegend)
        bottomSummaryRow = findViewById(R.id.bottomSummaryRow)
        tabListContainer = findViewById(R.id.tabListContainer)
        tvMonthLabel = findViewById(R.id.tvMonthLabel)
        btnHide = findViewById(R.id.btnHide)
        tvVersionFooter = findViewById(R.id.tvVersionFooter)

        snapshot = FinanceStore.loadSnapshot(this)

        btnHide.setOnClickListener {
            FinanceStore.setHidden(this, !FinanceStore.isHidden(this))
            render()
        }
        findViewById<TextView>(R.id.btnPluggyConfig).setOnClickListener { showPluggyDialog() }
        findViewById<TextView>(R.id.btnViewTx).setOnClickListener {
            currentTab = 2
            render()
        }
        findViewById<TextView>(R.id.btnPrevMonth).setOnClickListener {
            if (monthIdx > 0) monthIdx--
            render()
        }
        findViewById<TextView>(R.id.btnNextMonth).setOnClickListener {
            if (monthIdx < months.lastIndex) monthIdx++
            render()
        }
        findViewById<TextView>(R.id.tabHome).setOnClickListener { currentTab = 0; render() }
        findViewById<TextView>(R.id.tabIncome).setOnClickListener { currentTab = 1; render() }
        findViewById<TextView>(R.id.tabExpense).setOnClickListener { currentTab = 2; render() }
        findViewById<TextView>(R.id.tabInvest).setOnClickListener { currentTab = 3; render() }

        render()
    }

    private fun render() {
        val hidden = FinanceStore.isHidden(this)
        val density = resources.displayMetrics.density
        val month = months[monthIdx]
        tvMonthLabel.text = month
        btnHide.text = if (hidden) "Mostrar" else "Ocultar"

        val balance = snapshot.income - snapshot.expense
        tvMonthBalance.text = FinanceStore.formatBrl(balance, hidden)
        tvMonthBalance.setTextColor(if (balance >= 0) getColor(R.color.income_green) else getColor(R.color.expense_red))
        tvIncome.text = FinanceStore.formatBrl(snapshot.income, hidden)
        tvExpense.text = FinanceStore.formatBrl(snapshot.expense, hidden)
        tvPredictedLabel.text = snapshot.predictedLabel
        tvPredictedAmount.text = FinanceStore.formatBrl(snapshot.predictedAmount, hidden)
        tvCardTitle.text = snapshot.cardTitle
        tvCardSubtitle.text = "Fatura $month • vence 08/01"
        tvCardBill.text = FinanceStore.formatBrl(snapshot.cardBill, hidden)

        // Accounts row
        val totalAcc = snapshot.accounts.sumOf { it.balance }
        tvAccountsTotal.text = "Total ${FinanceStore.formatBrl(totalAcc, hidden)}"
        accountsRow.removeAllViews()
        snapshot.accounts.take(3).forEachIndexed { i, acc ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding((10 * density).toInt(), (10 * density).toInt(), (10 * density).toInt(), (10 * density).toInt())
                background = GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = 14 * density
                    setStroke((1 * density).toInt(), Color.parseColor("#E3E9F4"))
                }
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (i < 2) marginEnd = (6 * density).toInt()
                }
            }
            val badge = TextView(this).apply {
                text = acc.badge
                textSize = 11f
                paint.isFakeBoldText = true
                gravity = Gravity.CENTER
                setTextColor(acc.badgeTxt)
                background = GradientDrawable().apply {
                    setColor(acc.badgeBg)
                    cornerRadius = 8 * density
                }
                layoutParams = LinearLayout.LayoutParams((28 * density).toInt(), (24 * density).toInt())
            }
            card.addView(badge)
            card.addView(TextView(this).apply {
                text = acc.name
                textSize = 11f
                setTextColor(Color.parseColor("#64748B"))
                maxLines = 1
                setPadding(0, (6 * density).toInt(), 0, 2)
            })
            card.addView(TextView(this).apply {
                text = FinanceStore.formatBrl(acc.balance, hidden)
                textSize = 12f
                paint.isFakeBoldText = true
                setTextColor(Color.parseColor("#0F172A"))
                maxLines = 1
            })
            accountsRow.addView(card)
        }

        // Donut chart
        val grouped = snapshot.transactions.filter { it.amount < 0 }
            .groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { -it.amount } }
        val slices = catColors.mapNotNull { (cat, color) ->
            val v = grouped[cat] ?: 0.0
            if (v > 0) DonutSlice(cat, v, color) else null
        }
        val totalExp = slices.sumOf { it.value }.coerceAtLeast(0.01)
        donutChart.setData(slices, if (hidden) "••••" else FinanceStore.formatBrl(snapshot.expense))
        donutLegend.removeAllViews()
        slices.forEach { s ->
            val pct = ((s.value / totalExp) * 100.0).toInt()
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, 4, 0, 4)
            }
            val dot = View(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(s.color)
                }
                layoutParams = LinearLayout.LayoutParams((8 * density).toInt(), (8 * density).toInt()).apply {
                    marginEnd = (6 * density).toInt()
                }
            }
            row.addView(dot)
            row.addView(TextView(this).apply {
                text = s.label
                textSize = 11.5f
                setTextColor(Color.parseColor("#334155"))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            row.addView(TextView(this).apply {
                text = "$pct%"
                textSize = 11.5f
                paint.isFakeBoldText = true
                setTextColor(Color.parseColor("#0F172A"))
            })
            donutLegend.addView(row)
        }

        // Bottom 3 summary cards
        bottomSummaryRow.removeAllViews()
        val miniData = listOf(
            Triple("Despesas do mês", FinanceStore.formatBrl(snapshot.expense, hidden), Color.parseColor("#0F172A")),
            Triple("Saldo mês a mês", FinanceStore.formatBrl(balance, hidden), if (balance >= 0) Color.parseColor("#0D9488") else Color.parseColor("#E11D48")),
            Triple("Investimentos", FinanceStore.formatBrl(snapshot.investments, hidden), Color.parseColor("#0F172A"))
        )
        miniData.forEachIndexed { idx, (label, value, color) ->
            val c = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding((10 * density).toInt(), (10 * density).toInt(), (10 * density).toInt(), (10 * density).toInt())
                background = GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = 14 * density
                    setStroke((1 * density).toInt(), Color.parseColor("#E3E9F4"))
                }
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (idx < 2) marginEnd = (6 * density).toInt()
                }
            }
            c.addView(TextView(this).apply {
                text = label
                textSize = 10f
                setTextColor(Color.parseColor("#64748B"))
                maxLines = 1
            })
            c.addView(TextView(this).apply {
                text = value
                textSize = 11.5f
                paint.isFakeBoldText = true
                setTextColor(color)
                maxLines = 1
                setPadding(0, (4 * density).toInt(), 0, 0)
            })
            bottomSummaryRow.addView(c)
        }

        // Tabs visibility
        val isHome = currentTab == 0
        donutCard.visibility = if (isHome) View.VISIBLE else View.GONE
        bottomSummaryRow.visibility = if (isHome) View.VISIBLE else View.GONE
        tabListContainer.visibility = if (isHome) View.GONE else View.VISIBLE
        if (!isHome) {
            tabListContainer.removeAllViews()
            val list = when (currentTab) {
                1 -> snapshot.transactions.filter { it.amount >= 0 }
                2 -> snapshot.transactions.filter { it.amount < 0 }
                else -> emptyList()
            }
            if (currentTab == 3) {
                tabListContainer.addView(buildTxCard("Carteira de Investimentos", "Atualizado via Open Finance", snapshot.investments, hidden))
            } else if (list.isEmpty()) {
                tabListContainer.addView(TextView(this).apply {
                    text = "Nenhum lançamento neste período."
                    textSize = 13f
                    gravity = Gravity.CENTER
                    setTextColor(Color.parseColor("#64748B"))
                    setPadding(0, 32, 0, 32)
                })
            } else {
                list.forEach { tx ->
                    tabListContainer.addView(buildTxCard(tx.description, "${tx.category} • ${tx.date}", tx.amount, hidden))
                }
            }
        }

        // Update nav pills
        val tabs = listOf(
            findViewById<TextView>(R.id.tabHome),
            findViewById<TextView>(R.id.tabIncome),
            findViewById<TextView>(R.id.tabExpense),
            findViewById<TextView>(R.id.tabInvest)
        )
        tabs.forEachIndexed { i, tv ->
            if (i == currentTab) {
                tv.setBackgroundResource(R.drawable.bg_nav_active)
                tv.setTextColor(Color.WHITE)
                tv.paint.isFakeBoldText = true
            } else {
                tv.background = null
                tv.setTextColor(Color.parseColor("#64748B"))
                tv.paint.isFakeBoldText = false
            }
        }

        val appVer = try { packageManager.getPackageInfo(packageName, 0).versionName ?: "1.0" } catch (_: Exception) { "1.0" }
        val modeTxt = if (snapshot.isLivePluggy) "Pluggy ao vivo" else "Prévia demonstrativa"
        tvVersionFooter.text = "Leme Finanças • v$appVer • $modeTxt"
    }

    private fun buildTxCard(title: String, sub: String, amount: Double, hidden: Boolean): LinearLayout {
        val density = resources.displayMetrics.density
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding((14 * density).toInt(), (12 * density).toInt(), (14 * density).toInt(), (12 * density).toInt())
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = 14 * density
                setStroke((1 * density).toInt(), Color.parseColor("#E3E9F4"))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (8 * density).toInt() }
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                addView(TextView(this@MainActivity).apply {
                    text = title
                    textSize = 13.5f
                    paint.isFakeBoldText = true
                    setTextColor(Color.parseColor("#0F172A"))
                })
                addView(TextView(this@MainActivity).apply {
                    text = sub
                    textSize = 11f
                    setTextColor(Color.parseColor("#64748B"))
                })
            })
            addView(TextView(this@MainActivity).apply {
                text = FinanceStore.formatBrl(amount, hidden)
                textSize = 13.5f
                paint.isFakeBoldText = true
                setTextColor(if (amount >= 0) Color.parseColor("#0D9488") else Color.parseColor("#E11D48"))
            })
        }
    }

    private fun showPluggyDialog() {
        val (cid, csec, items) = FinanceStore.getPluggyCreds(this)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 12)
        }
        val etId = EditText(this).apply { hint = "Pluggy Client ID"; setText(cid) }
        val etSecret = EditText(this).apply { hint = "Pluggy Client Secret"; setText(csec) }
        val etItems = EditText(this).apply { hint = "itemId(s) separados por vírgula"; setText(items) }
        layout.addView(etId)
        layout.addView(etSecret)
        layout.addView(etItems)

        AlertDialog.Builder(this)
            .setTitle("Conectar Meu Pluggy")
            .setMessage("As chaves ficam salvas somente no seu celular.")
            .setView(layout)
            .setPositiveButton("Salvar e sincronizar") { _, _ ->
                val newId = etId.text.toString().trim()
                val newSec = etSecret.text.toString().trim()
                val newItems = etItems.text.toString().trim()
                FinanceStore.savePluggyCreds(this, newId, newSec, newItems)
                if (newId.isEmpty() || newSec.isEmpty() || newItems.isEmpty()) {
                    Toast.makeText(this, "Preencha clientId, clientSecret e itemId.", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                Toast.makeText(this, "Sincronizando com Open Finance…", Toast.LENGTH_SHORT).show()
                thread {
                    try {
                        val live = PluggyClient.fetchSnapshot(newId, newSec, newItems, months[monthIdx])
                        FinanceStore.saveCachedSnapshot(this, live)
                        runOnUiThread {
                            snapshot = live
                            render()
                            Toast.makeText(this, "Dados atualizados via Pluggy!", Toast.LENGTH_LONG).show()
                        }
                    } catch (e: Exception) {
                        runOnUiThread {
                            AlertDialog.Builder(this)
                                .setTitle("Falha ao sincronizar")
                                .setMessage(e.message ?: "Verifique as credenciais.")
                                .setPositiveButton("OK", null)
                                .show()
                        }
                    }
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}
