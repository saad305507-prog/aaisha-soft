package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AaishaFinanceEntry
import com.example.data.model.AaishaProduct
import com.example.data.model.AaishaSaleTransaction
import com.example.data.model.UiState
import com.example.ui.components.AaishaDatePickerModal
import com.example.ui.components.AaishaScreenHeader
import com.example.ui.components.KpiMiniCard
import com.example.ui.components.formatDateOnly
import com.example.ui.components.formatMoney
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalBlue
import java.util.Calendar
import java.util.Locale
import kotlin.math.max

@Composable
fun ReportsBalancesScreen(
    productsState: UiState<List<AaishaProduct>>,
    salesState: UiState<List<AaishaSaleTransaction>>,
    financeState: UiState<List<AaishaFinanceEntry>>,
    investedCapital: Double,
    onSaveInvestedCapital: (Double) -> Unit,
    onBackClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onLockClick: () -> Unit,
    onExitAppClick: () -> Unit,
    onOpenFullInvestmentClick: () -> Unit = {}
) {
    var showInvestmentDialog by remember { mutableStateOf(false) }

    val nowMillis = remember { System.currentTimeMillis() }
    val todayBounds = remember(nowMillis) {
        val startCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        startCal.timeInMillis to endCal.timeInMillis
    }

    var rangePreset by remember { mutableStateOf("الكل") }
    var fromDateMillis by remember { mutableLongStateOf(todayBounds.first - 30L * 86_400_000L) }
    var toDateMillis by remember { mutableLongStateOf(todayBounds.second) }
    var pickingFromDate by remember { mutableStateOf(false) }
    var pickingToDate by remember { mutableStateOf(false) }

    val products = (productsState as? UiState.Success)?.data ?: emptyList()
    val sales = (salesState as? UiState.Success)?.data ?: emptyList()
    val finance = (financeState as? UiState.Success)?.data ?: emptyList()

    val isLoading = productsState is UiState.Loading || salesState is UiState.Loading || financeState is UiState.Loading

    // Today's Summary Dashboard Metrics
    val todaySales = remember(sales, todayBounds) {
        sales.filter { it.saleDateMillis in todayBounds.first..todayBounds.second }.sumOf { it.total }
    }
    val todayPurchases = remember(finance, todayBounds) {
        finance.filter { it.kind == "purchase" && it.entryDateMillis in todayBounds.first..todayBounds.second }.sumOf { it.amount }
    }
    val todayExpenses = remember(finance, todayBounds) {
        finance.filter { (it.kind == "expense" || it.kind == "return") && it.entryDateMillis in todayBounds.first..todayBounds.second }.sumOf { it.amount }
    }
    val todayProfit = (todaySales - todayPurchases - todayExpenses)

    // Profit Report Filtered Metrics
    val filteredSales = remember(sales, rangePreset, fromDateMillis, toDateMillis) {
        if (rangePreset == "الكل") sales
        else sales.filter { it.saleDateMillis in fromDateMillis..toDateMillis }
    }
    val filteredFinance = remember(finance, rangePreset, fromDateMillis, toDateMillis) {
        if (rangePreset == "الكل") finance
        else finance.filter { it.entryDateMillis in fromDateMillis..toDateMillis }
    }

    val rangeSalesTotal = filteredSales.sumOf { it.total }
    val rangePurchasesTotal = filteredFinance.filter { it.kind == "purchase" }.sumOf { it.amount }
    val rangeExpensesReturns = filteredFinance.filter { it.kind == "expense" || it.kind == "return" }.sumOf { it.amount }
    val rangeNetProfit = rangeSalesTotal - rangePurchasesTotal - rangeExpensesReturns

    val stockSellValue = products.sumOf { it.totalSell }
    val stockCostValue = products.sumOf { it.totalCost }
    val salesTotal = sales.sumOf { it.total }
    val expensesAndReturns = finance
        .filter { it.kind == "expense" || it.kind == "return" }
        .sumOf { it.amount }
    val purchasesTotal = finance
        .filter { it.kind == "purchase" }
        .sumOf { it.amount }
    val netProfit = salesTotal - (salesTotal * 0.75) - expensesAndReturns

    val cashSales = sales.filter { it.paymentType == "كاش" || it.paymentType == "نقدي" }.sumOf { it.total }
    val creditSales = sales.filter { it.paymentType == "آجل" }.sumOf { it.total }
    val bankSales = sales.filter { it.paymentType == "انستا باي" || it.paymentType == "بنكي" }.sumOf { it.total }

    val totalInvestment = investedCapital + stockSellValue
    val roiPercent = if (totalInvestment <= 0.0) 0.0 else (netProfit / totalInvestment) * 100.0

    if (pickingFromDate) {
        AaishaDatePickerModal(
            initialDateMillis = fromDateMillis,
            onDismiss = { pickingFromDate = false },
            onConfirm = { picked ->
                fromDateMillis = picked
                rangePreset = "مخصص"
                pickingFromDate = false
            }
        )
    }

    if (pickingToDate) {
        AaishaDatePickerModal(
            initialDateMillis = toDateMillis,
            onDismiss = { pickingToDate = false },
            onConfirm = { picked ->
                val endCal = Calendar.getInstance().apply {
                    timeInMillis = picked
                    set(Calendar.HOUR_OF_DAY, 23)
                    set(Calendar.MINUTE, 59)
                    set(Calendar.SECOND, 59)
                }
                toDateMillis = endCal.timeInMillis
                rangePreset = "مخصص"
                pickingToDate = false
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AaishaScreenHeader(
            title = "الأرصدة والتقارير",
            subtitle = "أداء اليوم، تقرير الأرباح والرسوم البيانية",
            onBackClick = onBackClick,
            onLockClick = onLockClick,
            onSettingsClick = onSettingsClick,
            onExitAppClick = onExitAppClick,
            actions = {
                TextButton(
                    onClick = onOpenFullInvestmentClick,
                    modifier = Modifier.testTag("open_investment_equation_button")
                ) {
                    Icon(Icons.Filled.Calculate, contentDescription = "معادلة الاستثمار", tint = AmberGold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("استثمار", color = AmberGold, fontWeight = FontWeight.Bold)
                }
            }
        )

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. TODAY PERFORMANCE SUMMARY DASHBOARD (Native Compose Donut Ring Visual)
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth().testTag("reports_today_summary_card"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Today, contentDescription = null, tint = RoyalBlue)
                                Text("ملخص أداء اليوم", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Native Compose Donut Chart
                                Box(
                                    modifier = Modifier.size(132.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val sVal = max(0.0, todaySales).toFloat()
                                    val pVal = max(0.0, todayPurchases).toFloat()
                                    val eVal = max(0.0, todayExpenses).toFloat()
                                    val totalRing = (sVal + pVal + eVal).coerceAtLeast(1f)
                                    val hasData = (sVal + pVal + eVal) > 0f

                                    Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                                        val strokeWidth = 22f
                                        if (!hasData) {
                                            drawArc(
                                                color = Color(0xFFE2E8F0),
                                                startAngle = 0f,
                                                sweepAngle = 360f,
                                                useCenter = false,
                                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                            )
                                        } else {
                                            var start = -90f
                                            val slices = listOf(
                                                sVal to EmeraldDark,
                                                pVal to RoyalBlue,
                                                eVal to CrimsonAlert
                                            )
                                            slices.forEach { (value, color) ->
                                                if (value > 0f) {
                                                    val sweep = (value / totalRing) * 360f
                                                    drawArc(
                                                        color = color,
                                                        startAngle = start,
                                                        sweepAngle = sweep.coerceAtLeast(4f),
                                                        useCenter = false,
                                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                                                    )
                                                    start += sweep
                                                }
                                            }
                                        }
                                    }

                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("صافي اليوم", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = formatMoney(todayProfit),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (todayProfit >= 0.0) EmeraldDark else CrimsonAlert
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    LegendMetricRow("مبيعات اليوم", formatMoney(todaySales), EmeraldDark)
                                    LegendMetricRow("مشتريات اليوم", formatMoney(todayPurchases), RoyalBlue)
                                    LegendMetricRow("مصروفات اليوم", formatMoney(todayExpenses), CrimsonAlert)
                                    LegendMetricRow("الربح اليومي", formatMoney(todayProfit), AmberGold)
                                }
                            }
                        }
                    }
                }

                // 2. PROFIT REPORT WITH DATE RANGE FILTER & GROUPED BAR CHART
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth().testTag("reports_profit_chart_card"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.BarChart, contentDescription = null, tint = EmeraldDark)
                                Text("تقرير الأرباح (فلتر التاريخ)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("اليوم", "آخر 7 أيام", "هذا الشهر", "الكل").forEach { preset ->
                                    FilterChip(
                                        selected = rangePreset == preset,
                                        onClick = {
                                            rangePreset = preset
                                            when (preset) {
                                                "اليوم" -> {
                                                    fromDateMillis = todayBounds.first
                                                    toDateMillis = todayBounds.second
                                                }
                                                "آخر 7 أيام" -> {
                                                    fromDateMillis = todayBounds.first - 6L * 86_400_000L
                                                    toDateMillis = todayBounds.second
                                                }
                                                "هذا الشهر" -> {
                                                    val cal = Calendar.getInstance().apply {
                                                        set(Calendar.DAY_OF_MONTH, 1)
                                                        set(Calendar.HOUR_OF_DAY, 0)
                                                        set(Calendar.MINUTE, 0)
                                                        set(Calendar.SECOND, 0)
                                                    }
                                                    fromDateMillis = cal.timeInMillis
                                                    toDateMillis = todayBounds.second
                                                }
                                            }
                                        },
                                        label = { Text(preset) }
                                    )
                                }
                            }

                            if (rangePreset != "الكل") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { pickingFromDate = true },
                                        modifier = Modifier.weight(1f).testTag("report_from_date_button")
                                    ) {
                                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("من: ${formatDateOnly(fromDateMillis)}", style = MaterialTheme.typography.labelSmall)
                                    }
                                    OutlinedButton(
                                        onClick = { pickingToDate = true },
                                        modifier = Modifier.weight(1f).testTag("report_to_date_button")
                                    ) {
                                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("إلى: ${formatDateOnly(toDateMillis)}", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }

                            // Native Grouped Bar Chart Canvas (المبيعات vs المشتريات vs الربح)
                            val maxBar = maxOf(
                                rangeSalesTotal,
                                rangePurchasesTotal,
                                kotlin.math.abs(rangeNetProfit),
                                1.0
                            ).toFloat()

                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(140.dp)
                                    ) {
                                        val bars = listOf(
                                            Triple("المبيعات", rangeSalesTotal.toFloat().coerceAtLeast(0f), EmeraldDark),
                                            Triple("المشتريات", rangePurchasesTotal.toFloat().coerceAtLeast(0f), RoyalBlue),
                                            Triple("المصروفات", rangeExpensesReturns.toFloat().coerceAtLeast(0f), CrimsonAlert),
                                            Triple("صافي الربح", kotlin.math.abs(rangeNetProfit.toFloat()), AmberGold)
                                        )
                                        val slotWidth = size.width / bars.size
                                        val barWidth = (slotWidth * 0.44f).coerceAtMost(72f)
                                        val usableHeight = size.height - 16f

                                        // Baseline
                                        drawLine(
                                            color = Color(0xFF94A3B8),
                                            start = Offset(0f, usableHeight),
                                            end = Offset(size.width, usableHeight),
                                            strokeWidth = 2f
                                        )

                                        bars.forEachIndexed { idx, (_, value, color) ->
                                            val ratio = (value / maxBar).coerceIn(0f, 1f)
                                            val barH = if (value > 0f) (usableHeight * ratio).coerceAtLeast(10f) else 4f
                                            val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                                            val y = usableHeight - barH
                                            drawRoundRect(
                                                color = color,
                                                topLeft = Offset(x, y),
                                                size = Size(barWidth, barH),
                                                cornerRadius = CornerRadius(12f, 12f)
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        ChartBarLabel("المبيعات", formatMoney(rangeSalesTotal), EmeraldDark)
                                        ChartBarLabel("المشتريات", formatMoney(rangePurchasesTotal), RoyalBlue)
                                        ChartBarLabel("المصروفات", formatMoney(rangeExpensesReturns), CrimsonAlert)
                                        ChartBarLabel("الربح", formatMoney(rangeNetProfit), AmberGold)
                                    }
                                }
                            }
                        }
                    }
                }

                // Overall KPIs
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        KpiMiniCard(
                            label = "صافي الربح الإجمالي",
                            value = formatMoney(netProfit),
                            accentColor = if (netProfit >= 0) EmeraldDark else CrimsonAlert,
                            icon = Icons.AutoMirrored.Filled.TrendingUp,
                            modifier = Modifier.weight(1f)
                        )
                        KpiMiniCard(
                            label = "المخزون بسعر البيع",
                            value = formatMoney(stockSellValue),
                            accentColor = AmberGold,
                            icon = Icons.Filled.Inventory2,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        KpiMiniCard(
                            label = "إجمالي المبيعات",
                            value = formatMoney(salesTotal),
                            accentColor = RoyalBlue,
                            icon = Icons.Filled.PointOfSale,
                            modifier = Modifier.weight(1f)
                        )
                        KpiMiniCard(
                            label = "إجمالي المشتريات",
                            value = formatMoney(purchasesTotal),
                            accentColor = RoyalBlue,
                            icon = Icons.Filled.ShoppingBag,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        KpiMiniCard(
                            label = "المخزون بالتكلفة",
                            value = formatMoney(stockCostValue),
                            accentColor = RoyalBlue,
                            icon = Icons.Filled.AccountBalance,
                            modifier = Modifier.weight(1f)
                        )
                        KpiMiniCard(
                            label = "المصروفات والمرتجعات",
                            value = formatMoney(expensesAndReturns),
                            accentColor = CrimsonAlert,
                            icon = Icons.Filled.Payments,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Investment Equation Summary Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("معادلة الاستثمار والعائد (ROI)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                OutlinedButton(
                                    onClick = { showInvestmentDialog = true },
                                    modifier = Modifier.testTag("edit_investment_capital_button")
                                ) {
                                    Text("تعديل رأس المال")
                                }
                            }
                            Text("رأس المال المستثمر: ${formatMoney(investedCapital)}", style = MaterialTheme.typography.bodyMedium)
                            Text("إجمالي الاستثمار (رأس المال + المخزون): ${formatMoney(totalInvestment)}", style = MaterialTheme.typography.bodyMedium, color = RoyalBlue, fontWeight = FontWeight.Bold)
                            Text(
                                text = "نسبة العائد على الاستثمار (ROI): ${String.format(Locale.US, "%.2f%%", roiPercent)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (roiPercent >= 0) EmeraldDark else CrimsonAlert,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                // Sales by Payment Method
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("توزيع المبيعات حسب نوع الدفع (${sales.size} فاتورة)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("نقدي / كاش")
                                Text(formatMoney(cashSales), fontWeight = FontWeight.Bold, color = EmeraldDark)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("آجل")
                                Text(formatMoney(creditSales), fontWeight = FontWeight.Bold, color = AmberGold)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("انستا باي / بنكي")
                                Text(formatMoney(bankSales), fontWeight = FontWeight.Bold, color = RoyalBlue)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showInvestmentDialog) {
        var capText by remember { mutableStateOf(investedCapital.toString()) }
        val capVal = capText.trim().toDoubleOrNull() ?: investedCapital
        val previewTotalInv = capVal + stockSellValue
        val previewRoi = if (previewTotalInv <= 0.0) 0.0 else (netProfit / previewTotalInv) * 100.0

        AlertDialog(
            onDismissRequest = { showInvestmentDialog = false },
            title = { Text("معادلة الاستثمار", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = capText,
                        onValueChange = { capText = it },
                        label = { Text("رأس المال المستثمر") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("investment_capital_input")
                    )
                    Text(
                        text = "إجمالي الاستثمار: ${formatMoney(previewTotalInv)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = RoyalBlue,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "نسبة العائد (ROI): ${String.format(Locale.US, "%.2f%%", previewRoi)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (previewRoi >= 0) EmeraldDark else CrimsonAlert,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveInvestedCapital(capVal.coerceAtLeast(0.0))
                        showInvestmentDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                    modifier = Modifier.testTag("save_investment_capital_button")
                ) {
                    Text("حفظ")
                }
            },
            dismissButton = {
                TextButton(onClick = { showInvestmentDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun LegendMetricRow(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(color, CircleShape)
            )
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = color)
    }
}

@Composable
private fun ChartBarLabel(title: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold)
        Text(value, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
    }
}
