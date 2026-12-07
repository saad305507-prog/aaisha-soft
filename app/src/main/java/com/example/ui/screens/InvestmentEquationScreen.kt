package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.InvestmentInputsState
import com.example.data.model.AaishaCustomer
import com.example.data.model.AaishaEmployee
import com.example.data.model.AaishaFinanceEntry
import com.example.data.model.AaishaInstallmentContract
import com.example.data.model.AaishaProduct
import com.example.data.model.AaishaSaleTransaction
import com.example.data.model.AaishaSupplier
import com.example.data.model.UiState
import com.example.ui.components.AaishaScreenHeader
import com.example.ui.components.KpiMiniCard
import com.example.ui.components.formatMoney
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalBlue
import java.util.Locale
import kotlin.math.max

@Composable
fun InvestmentEquationScreen(
    productsState: UiState<List<AaishaProduct>>,
    salesState: UiState<List<AaishaSaleTransaction>>,
    financeState: UiState<List<AaishaFinanceEntry>>,
    customersState: UiState<List<AaishaCustomer>>,
    suppliersState: UiState<List<AaishaSupplier>> = UiState.Success(emptyList()),
    installmentsState: UiState<List<AaishaInstallmentContract>>,
    employeesState: UiState<List<AaishaEmployee>>,
    baseCapital: Double,
    investmentExtras: InvestmentInputsState,
    onSaveInvestmentExtras: (
        baseCapital: Double,
        additionalCapital: Double,
        fixedAssets: Double,
        operatingMonthlyCost: Double,
        withdrawals: Double
    ) -> Unit,
    onBackClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onLockClick: () -> Unit,
    onExitAppClick: () -> Unit
) {
    var baseCapText by remember(baseCapital) { mutableStateOf(baseCapital.toString()) }
    var addCapText by remember(investmentExtras.additionalCapital) { mutableStateOf(investmentExtras.additionalCapital.toString()) }
    var fixedAssetsText by remember(investmentExtras.fixedAssets) { mutableStateOf(investmentExtras.fixedAssets.toString()) }
    var operatingText by remember(investmentExtras.operatingMonthlyCost) { mutableStateOf(investmentExtras.operatingMonthlyCost.toString()) }
    var withdrawalsText by remember(investmentExtras.withdrawals) { mutableStateOf(investmentExtras.withdrawals.toString()) }

    val products = (productsState as? UiState.Success)?.data ?: emptyList()
    val sales = (salesState as? UiState.Success)?.data ?: emptyList()
    val finance = (financeState as? UiState.Success)?.data ?: emptyList()
    val customers = (customersState as? UiState.Success)?.data ?: emptyList()
    val suppliers = (suppliersState as? UiState.Success)?.data ?: emptyList()
    val installments = (installmentsState as? UiState.Success)?.data ?: emptyList()
    val employees = (employeesState as? UiState.Success)?.data ?: emptyList()

    val baseCapVal = max(0.0, baseCapText.trim().toDoubleOrNull() ?: baseCapital)
    val addCapVal = max(0.0, addCapText.trim().toDoubleOrNull() ?: investmentExtras.additionalCapital)
    val fixedAssetsVal = max(0.0, fixedAssetsText.trim().toDoubleOrNull() ?: investmentExtras.fixedAssets)
    val operatingVal = max(0.0, operatingText.trim().toDoubleOrNull() ?: investmentExtras.operatingMonthlyCost)
    val withdrawalsVal = max(0.0, withdrawalsText.trim().toDoubleOrNull() ?: investmentExtras.withdrawals)

    val stockCostValue = products.sumOf { it.totalCost }
    val stockSellValue = products.sumOf { it.totalSell }
    val expectedStockProfit = max(0.0, stockSellValue - stockCostValue)
    val salesTotal = sales.sumOf { it.total }
    val expensesTotal = finance.filter { it.kind == "expense" || it.kind == "return" }.sumOf { it.amount }
    val customerReceivables = customers.sumOf { it.openingBalance }
    val supplierPayables = suppliers.sumOf { it.balanceDueToSupplier }
    val installmentReceivables = installments.sumOf { it.remainingAmount }
    val activePayroll = employees.filter { it.status == "نشط" }.sumOf { it.netSalary }

    val totalPaidCapital = baseCapVal + addCapVal
    val totalInvestedCapital = totalPaidCapital + fixedAssetsVal + stockCostValue
    val totalBusinessValuation = (stockSellValue + fixedAssetsVal + customerReceivables + installmentReceivables - supplierPayables - withdrawalsVal).coerceAtLeast(0.0)
    val netCumulativeProfit = (salesTotal - (salesTotal * 0.72)) - expensesTotal - withdrawalsVal
    val netMonthlyProjectedProfit = (salesTotal * 0.28) - operatingVal - activePayroll
    val roiPercent = if (totalInvestedCapital <= 0.0) 0.0 else (netCumulativeProfit / totalInvestedCapital) * 100.0
    val paybackMonths = if (netMonthlyProjectedProfit > 0.0) totalInvestedCapital / netMonthlyProjectedProfit else 0.0
    val marginRatio = if (stockSellValue > 0.0) (expectedStockProfit / stockSellValue) else 0.25
    val breakEvenSales = if (marginRatio > 0.0) (operatingVal + activePayroll) / marginRatio else 0.0

    Column(modifier = Modifier.fillMaxSize()) {
        AaishaScreenHeader(
            title = "معادلة الاستثمار الكاملة",
            subtitle = "تحليل رأس المال والعائد (ROI) وفترة الاسترداد ونقطة التعادل",
            onBackClick = onBackClick,
            onLockClick = onLockClick,
            onSettingsClick = onSettingsClick,
            onExitAppClick = onExitAppClick
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiMiniCard(
                        label = "العائد على الاستثمار (ROI)",
                        value = String.format(Locale.US, "%.2f%%", roiPercent),
                        accentColor = if (roiPercent >= 0) EmeraldDark else CrimsonAlert,
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMiniCard(
                        label = "صافي تقييم المشروع",
                        value = formatMoney(totalBusinessValuation),
                        accentColor = RoyalBlue,
                        icon = Icons.Filled.AccountBalance,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiMiniCard(
                        label = "نقطة التعادل الشهرية",
                        value = formatMoney(breakEvenSales),
                        accentColor = AmberGold,
                        icon = Icons.Filled.Calculate,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMiniCard(
                        label = "استرداد رأس المال",
                        value = if (paybackMonths > 0.0) String.format(Locale.US, "%.1f شهر", paybackMonths) else "تحتاج مبيعات أعلى",
                        accentColor = EmeraldDark,
                        icon = Icons.Filled.Schedule,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Inputs Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("مدخلات رأس المال والتشغيل", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = baseCapText,
                                onValueChange = { baseCapText = it },
                                label = { Text("رأس المال الأساسي") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("inv_base_capital_input")
                            )
                            OutlinedTextField(
                                value = addCapText,
                                onValueChange = { addCapText = it },
                                label = { Text("رأس مال إضافي") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = fixedAssetsText,
                                onValueChange = { fixedAssetsText = it },
                                label = { Text("الأصول والتجهيزات") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = operatingText,
                                onValueChange = { operatingText = it },
                                label = { Text("مصاريف تشغيل شهرية") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = withdrawalsText,
                            onValueChange = { withdrawalsText = it },
                            label = { Text("المسحوبات الشخصية") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                onSaveInvestmentExtras(baseCapVal, addCapVal, fixedAssetsVal, operatingVal, withdrawalsVal)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_full_investment_button")
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("حفظ وتحديث معادلة الاستثمار", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Full Equation Breakdown Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Inventory2, contentDescription = null, tint = RoyalBlue)
                            Spacer(Modifier.width(8.dp))
                            Text("تفاصيل المعادلة الاستثمارية الحية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        EqRow("إجمالي رأس المال المدفوع:", formatMoney(totalPaidCapital))
                        EqRow("الأصول الثابتة والتجهيزات:", formatMoney(fixedAssetsVal))
                        EqRow("قيمة البضاعة الحالية (بالتكلفة):", formatMoney(stockCostValue))
                        EqRow("قيمة البضاعة الحالية (بسعر البيع):", formatMoney(stockSellValue), highlightColor = AmberGold)
                        EqRow("ديون العملاء + أقساط متبقية:", formatMoney(customerReceivables + installmentReceivables))
                        EqRow("التزامات ومستحقات الموردين:", formatMoney(supplierPayables), highlightColor = CrimsonAlert)
                        EqRow("رواتب الموظفين الشهرية + مصاريف التشغيل:", formatMoney(activePayroll + operatingVal))
                        EqRow("المسحوبات الشخصية:", formatMoney(withdrawalsVal), highlightColor = CrimsonAlert)
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        EqRow("إجمالي الاستثمار الفعلي:", formatMoney(totalInvestedCapital), highlightColor = RoyalBlue, bold = true)
                        EqRow("صافي الربح التراكمي التقديري:", formatMoney(netCumulativeProfit), highlightColor = if (netCumulativeProfit >= 0) EmeraldDark else CrimsonAlert, bold = true)
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = RoyalBlue.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Payments, contentDescription = null, tint = RoyalBlue)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "الصيغة المستخدمة: العائد (ROI) = (صافي الربح التراكمي ÷ إجمالي الاستثمار الفعلي) × 100. ونقطة التعادل = (التكاليف الثابتة والرواتب ÷ هامش الربح).",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EqRow(
    label: String,
    value: String,
    highlightColor: androidx.compose.ui.graphics.Color? = null,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = highlightColor ?: MaterialTheme.colorScheme.onSurface
        )
    }
}
