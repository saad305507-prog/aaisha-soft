package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CreditScore
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.InstallmentPolicySettings
import com.example.data.model.AaishaConstants
import com.example.data.model.AaishaCustomer
import com.example.data.model.AaishaInstallmentContract
import com.example.data.model.AaishaProduct
import com.example.data.model.UiState
import com.example.ui.components.AaishaEmptyState
import com.example.ui.components.AaishaErrorCard
import com.example.ui.components.AaishaScreenHeader
import com.example.ui.components.KpiMiniCard
import com.example.ui.components.formatDateTime
import com.example.ui.components.formatMoney
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalBlue
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstallmentsScreen(
    installmentsState: UiState<List<AaishaInstallmentContract>>,
    customersState: UiState<List<AaishaCustomer>>,
    productsState: UiState<List<AaishaProduct>>,
    policy: InstallmentPolicySettings,
    onCreateContract: (AaishaInstallmentContract, () -> Unit) -> Unit,
    onCollectPayment: (AaishaInstallmentContract, Double) -> Unit,
    onDeleteContract: (String) -> Unit,
    onSavePolicy: (InstallmentPolicySettings) -> Unit,
    onBackClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onLockClick: () -> Unit,
    onExitAppClick: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var collectTarget by remember { mutableStateOf<AaishaInstallmentContract?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        AaishaScreenHeader(
            title = "البيع بالقسط والضمانات",
            subtitle = "عقود موثقة ببنود حماية قانونية وبيانات الضامن والتحصيل",
            onBackClick = onBackClick,
            onLockClick = onLockClick,
            onSettingsClick = onSettingsClick,
            onExitAppClick = onExitAppClick
        )

        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("عقد جديد") },
                modifier = Modifier.testTag("installment_tab_new")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("العقود والتحصيل") },
                modifier = Modifier.testTag("installment_tab_contracts")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("الإعدادات والبنود") },
                modifier = Modifier.testTag("installment_tab_policy")
            )
        }

        when (selectedTab) {
            0 -> NewInstallmentContractTab(
                customersState = customersState,
                productsState = productsState,
                policy = policy,
                onCreateContract = onCreateContract
            )
            1 -> InstallmentContractsListTab(
                installmentsState = installmentsState,
                onCollectClick = { collectTarget = it },
                onDeleteClick = onDeleteContract
            )
            else -> InstallmentPolicySettingsTab(
                policy = policy,
                onSavePolicy = onSavePolicy
            )
        }
    }

    if (collectTarget != null) {
        val contract = collectTarget!!
        var amountText by remember(contract.id) {
            val defaultAmt = contract.monthlyAmount.coerceAtMost(contract.remainingAmount)
            mutableStateOf(String.format(java.util.Locale.US, "%.2f", defaultAmt))
        }
        AlertDialog(
            onDismissRequest = { collectTarget = null },
            title = { Text("تحصيل قسط — ${contract.customerName}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("رقم العقد: ${contract.contractNumber} • المتبقي: ${formatMoney(contract.remainingAmount)}")
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("المبلغ المحصل (ج.م)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountText.trim().toDoubleOrNull() ?: 0.0
                        if (amt > 0.0) {
                            onCollectPayment(contract, amt)
                            collectTarget = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark)
                ) { Text("تأكيد التحصيل") }
            },
            dismissButton = { TextButton(onClick = { collectTarget = null }) { Text("إلغاء") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewInstallmentContractTab(
    customersState: UiState<List<AaishaCustomer>>,
    productsState: UiState<List<AaishaProduct>>,
    policy: InstallmentPolicySettings,
    onCreateContract: (AaishaInstallmentContract, () -> Unit) -> Unit
) {
    val customers = (customersState as? UiState.Success)?.data ?: emptyList()
    val products = (productsState as? UiState.Success)?.data ?: emptyList()

    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var customerNatId by remember { mutableStateOf("") }
    var custExpanded by remember { mutableStateOf(false) }

    var productName by remember { mutableStateOf("") }
    var prodExpanded by remember { mutableStateOf(false) }

    var priceText by remember { mutableStateOf("") }
    var downPaymentText by remember { mutableStateOf("") }
    var interestText by remember(policy.defaultInterestRate) { mutableStateOf(policy.defaultInterestRate.toString()) }
    var monthsText by remember { mutableStateOf("12") }

    var guarantorName by remember { mutableStateOf("") }
    var guarantorNatId by remember { mutableStateOf("") }
    var guarantorPhone by remember { mutableStateOf("") }
    var guarantorAddress by remember { mutableStateOf("") }
    var guaranteeType by remember { mutableStateOf(AaishaConstants.GUARANTEE_TYPES.first()) }
    var clausesAccepted by remember { mutableStateOf(false) }

    val cashPrice = max(0.0, priceText.trim().toDoubleOrNull() ?: 0.0)
    val downPayment = (downPaymentText.trim().toDoubleOrNull() ?: 0.0).coerceIn(0.0, cashPrice)
    val interestRate = max(0.0, interestText.trim().toDoubleOrNull() ?: policy.defaultInterestRate)
    val monthsCount = (monthsText.trim().toIntOrNull() ?: 12).coerceIn(1, 120)

    val financedBase = max(0.0, cashPrice - downPayment)
    val totalInterestValue = financedBase * (interestRate / 100.0)
    val remainingTotal = financedBase + totalInterestValue
    val monthlyAmount = if (monthsCount > 0) remainingTotal / monthsCount else remainingTotal
    val contractGrandTotal = downPayment + remainingTotal
    val minRecommendedDown = cashPrice * (policy.minDownPaymentPercent / 100.0)
    val downTooLow = cashPrice > 0.0 && downPayment < minRecommendedDown

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Customer & Item Details
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("1. بيانات المشتري والصنف", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                    ExposedDropdownMenuBox(
                        expanded = custExpanded,
                        onExpandedChange = { custExpanded = !custExpanded }
                    ) {
                        OutlinedTextField(
                            value = customerName,
                            onValueChange = { customerName = it },
                            label = { Text("اسم العميل *") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = custExpanded) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryEditable)
                                .testTag("inst_customer_name_input")
                        )
                        ExposedDropdownMenu(
                            expanded = custExpanded,
                            onDismissRequest = { custExpanded = false }
                        ) {
                            customers.forEach { c ->
                                DropdownMenuItem(
                                    text = { Text("${c.name} (${c.phone})") },
                                    onClick = {
                                        customerName = c.name
                                        if (customerPhone.isBlank()) customerPhone = c.phone
                                        custExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customerPhone,
                            onValueChange = { customerPhone = it },
                            label = { Text("هاتف العميل") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = customerNatId,
                            onValueChange = { customerNatId = it },
                            label = { Text("الرقم القومي للعميل *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("inst_customer_nat_id_input")
                        )
                    }

                    ExposedDropdownMenuBox(
                        expanded = prodExpanded,
                        onExpandedChange = { prodExpanded = !prodExpanded }
                    ) {
                        OutlinedTextField(
                            value = productName,
                            onValueChange = { productName = it },
                            label = { Text("الصنف / الجهاز المباع *") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = prodExpanded) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryEditable)
                                .testTag("inst_product_name_input")
                        )
                        ExposedDropdownMenu(
                            expanded = prodExpanded,
                            onDismissRequest = { prodExpanded = false }
                        ) {
                            products.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text("${p.name} (${formatMoney(p.sellPrice)})") },
                                    onClick = {
                                        productName = p.name
                                        priceText = p.sellPrice.toString()
                                        prodExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Financial Calculator
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Calculate, contentDescription = null, tint = RoyalBlue)
                        Spacer(Modifier.width(6.dp))
                        Text("2. حاسبة التقسيط والمقدم", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { priceText = it },
                            label = { Text("سعر الكاش *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("inst_cash_price_input")
                        )
                        OutlinedTextField(
                            value = downPaymentText,
                            onValueChange = { downPaymentText = it },
                            label = { Text("المقدم المدفوع") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("inst_down_payment_input")
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = interestText,
                            onValueChange = { interestText = it },
                            label = { Text("نسبة الفائدة %") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = monthsText,
                            onValueChange = { monthsText = it },
                            label = { Text("عدد الشهور") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (downTooLow) {
                        Text(
                            text = "تنبيه: المقدم أقل من الحد الموصى به (${policy.minDownPaymentPercent}% = ${formatMoney(minRecommendedDown)})",
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberGold,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Surface(
                        color = RoyalBlue.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("إجمالي العقد بالربح:", style = MaterialTheme.typography.bodySmall)
                                Text(formatMoney(contractGrandTotal), fontWeight = FontWeight.Bold)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("المتبقي للتقسيط ($monthsCount شهر):", style = MaterialTheme.typography.bodySmall)
                                Text(formatMoney(remainingTotal), fontWeight = FontWeight.Bold, color = RoyalBlue)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("قيمة القسط الشهري:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                                Text(formatMoney(monthlyAmount), style = MaterialTheme.typography.titleMedium, color = EmeraldDark, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }

        // Guarantor & Security Guarantee Section
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Gavel, contentDescription = null, tint = AmberGold)
                        Spacer(Modifier.width(6.dp))
                        Text("3. بيانات الضامن والضمان القانوني *", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    OutlinedTextField(
                        value = guarantorName,
                        onValueChange = { guarantorName = it },
                        label = { Text("اسم الضامن بالكامل *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("inst_guarantor_name_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = guarantorNatId,
                            onValueChange = { guarantorNatId = it },
                            label = { Text("الرقم القومي للضامن *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("inst_guarantor_nat_id_input")
                        )
                        OutlinedTextField(
                            value = guarantorPhone,
                            onValueChange = { guarantorPhone = it },
                            label = { Text("هاتف الضامن *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = guarantorAddress,
                        onValueChange = { guarantorAddress = it },
                        label = { Text("عنوان الضامن التفصيلي") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("نوع الضمانة الموثقة:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    AaishaConstants.GUARANTEE_TYPES.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { gt ->
                                FilterChip(
                                    selected = guaranteeType == gt,
                                    onClick = { guaranteeType = gt },
                                    label = { Text(gt) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Legal Clauses & Submit
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CrimsonAlert.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("بنود الحماية والإلزام القانوني لعقد التقسيط:", style = MaterialTheme.typography.titleSmall, color = CrimsonAlert, fontWeight = FontWeight.ExtraBold)
                    Text("• يلتزم المشتري بسداد الأقساط في مواعيدها؛ وبعد مهلة السماح (${policy.defaultGraceDays} أيام) تطبق غرامة تأخير ${policy.defaultLateFeePercent}%.", style = MaterialTheme.typography.bodySmall)
                    Text("• يظل المبيع مملوكاً للمنشأة لحين سداد كامل الأقساط أو تسوية العقد.", style = MaterialTheme.typography.bodySmall)
                    Text("• يقر الضامن بالتضامن الكامل في السداد بموجب الضمانة المحددة ($guaranteeType).", style = MaterialTheme.typography.bodySmall)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = clausesAccepted,
                            onCheckedChange = { clausesAccepted = it },
                            modifier = Modifier.testTag("inst_clauses_checkbox")
                        )
                        Text(
                            text = "أوافق على كافة البنود والضمانات القانونية وأؤكد صحة بيانات الضامن والعميل",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item {
            val canSave = customerName.isNotBlank() &&
                productName.isNotBlank() &&
                cashPrice > 0.0 &&
                guarantorName.isNotBlank() &&
                guarantorNatId.isNotBlank() &&
                clausesAccepted

            Button(
                onClick = {
                    val contract = AaishaInstallmentContract(
                        customerName = customerName.trim(),
                        customerPhone = customerPhone.trim(),
                        customerNationalId = customerNatId.trim(),
                        productName = productName.trim(),
                        totalPrice = contractGrandTotal,
                        downPayment = downPayment,
                        interestRate = interestRate,
                        monthsCount = monthsCount,
                        monthlyAmount = monthlyAmount,
                        paidAmount = downPayment,
                        remainingAmount = remainingTotal,
                        guarantorName = guarantorName.trim(),
                        guarantorNationalId = guarantorNatId.trim(),
                        guarantorPhone = guarantorPhone.trim(),
                        guarantorAddress = guarantorAddress.trim(),
                        guaranteeType = guaranteeType,
                        lateFeePercent = policy.defaultLateFeePercent,
                        graceDays = policy.defaultGraceDays,
                        clausesAccepted = true
                    )
                    onCreateContract(contract) {
                        customerName = ""
                        customerPhone = ""
                        customerNatId = ""
                        productName = ""
                        priceText = ""
                        downPaymentText = ""
                        guarantorName = ""
                        guarantorNatId = ""
                        guarantorPhone = ""
                        guarantorAddress = ""
                        clausesAccepted = false
                    }
                },
                enabled = canSave,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_installment_contract_button")
            ) {
                Icon(Icons.Filled.VerifiedUser, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("توثيق وحفظ عقد البيع بالقسط", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun InstallmentContractsListTab(
    installmentsState: UiState<List<AaishaInstallmentContract>>,
    onCollectClick: (AaishaInstallmentContract) -> Unit,
    onDeleteClick: (String) -> Unit
) {
    when (installmentsState) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        is UiState.Error -> Box(Modifier.padding(16.dp)) { AaishaErrorCard(installmentsState.message) }
        is UiState.Success -> {
            val list = remember(installmentsState.data) {
                installmentsState.data.sortedByDescending { it.contractDateMillis }
            }
            val totalRemaining = list.sumOf { it.remainingAmount }
            val totalCollected = list.sumOf { it.paidAmount }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        KpiMiniCard(
                            label = "المحصل بالقسط",
                            value = formatMoney(totalCollected),
                            accentColor = EmeraldDark,
                            icon = Icons.Filled.CreditScore,
                            modifier = Modifier.weight(1f)
                        )
                        KpiMiniCard(
                            label = "الأقساط المتبقية",
                            value = formatMoney(totalRemaining),
                            accentColor = AmberGold,
                            icon = Icons.Filled.AccountBalanceWallet,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (list.isEmpty()) {
                    item {
                        AaishaEmptyState(
                            title = "لا توجد عقود تقسيط حالياً",
                            hint = "أنشئ عقد تقسيط محمي ببيانات الضامن من تبويب «عقد جديد»."
                        )
                    }
                } else {
                    items(list, key = { it.id }) { contract ->
                        val progress = if (contract.totalPrice <= 0.0) 1f
                        else (contract.paidAmount / contract.totalPrice).toFloat().coerceIn(0f, 1f)

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text("${contract.customerName} (${contract.contractNumber})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("${contract.productName} • القسط: ${formatMoney(contract.monthlyAmount)}/شهر", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Surface(
                                        color = (if (contract.status == "مكتمل") EmeraldDark else AmberGold).copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = contract.status,
                                            color = if (contract.status == "مكتمل") EmeraldDark else AmberGold,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Text(
                                    text = "مدفوع: ${formatMoney(contract.paidAmount)} | متبقي: ${formatMoney(contract.remainingAmount)} | أقساط محصلة: ${contract.paidInstallments}/${contract.monthsCount}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RoyalBlue,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "الضامن: ${contract.guarantorName} (${contract.guaranteeType}) • ${contract.guarantorPhone}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatDateTime(contract.contractDateMillis),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (contract.remainingAmount > 0.01) {
                                        Button(
                                            onClick = { onCollectClick(contract) },
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                                            modifier = Modifier.height(44.dp)
                                        ) {
                                            Icon(Icons.Filled.Payment, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("تحصيل قسط")
                                        }
                                    } else {
                                        Text("تم سداد العقد بالكامل ✓", color = EmeraldDark, fontWeight = FontWeight.Bold)
                                    }
                                    IconButton(onClick = { onDeleteClick(contract.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "حذف العقد", tint = CrimsonAlert)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InstallmentPolicySettingsTab(
    policy: InstallmentPolicySettings,
    onSavePolicy: (InstallmentPolicySettings) -> Unit
) {
    var interestText by remember(policy.defaultInterestRate) { mutableStateOf(policy.defaultInterestRate.toString()) }
    var minDownText by remember(policy.minDownPaymentPercent) { mutableStateOf(policy.minDownPaymentPercent.toString()) }
    var lateFeeText by remember(policy.defaultLateFeePercent) { mutableStateOf(policy.defaultLateFeePercent.toString()) }
    var graceDaysText by remember(policy.defaultGraceDays) { mutableStateOf(policy.defaultGraceDays.toString()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("إعدادات وضوابط البيع بالتقسيط", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = interestText,
                        onValueChange = { interestText = it },
                        label = { Text("نسبة الفائدة الافتراضية (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = minDownText,
                        onValueChange = { minDownText = it },
                        label = { Text("الحد الأدنى للمقدم الموصى به (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = lateFeeText,
                        onValueChange = { lateFeeText = it },
                        label = { Text("غرامة التأخير (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = graceDaysText,
                        onValueChange = { graceDaysText = it },
                        label = { Text("فترة السماح قبل الغرامة (أيام)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onSavePolicy(
                                InstallmentPolicySettings(
                                    defaultInterestRate = interestText.trim().toDoubleOrNull() ?: policy.defaultInterestRate,
                                    minDownPaymentPercent = minDownText.trim().toDoubleOrNull() ?: policy.minDownPaymentPercent,
                                    defaultLateFeePercent = lateFeeText.trim().toDoubleOrNull() ?: policy.defaultLateFeePercent,
                                    defaultGraceDays = graceDaysText.trim().toIntOrNull() ?: policy.defaultGraceDays
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("حفظ إعدادات التقسيط")
                    }
                }
            }
        }
    }
}
