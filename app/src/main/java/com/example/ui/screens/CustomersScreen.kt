package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import com.example.data.model.AaishaCodeSequence
import com.example.data.model.AaishaConstants
import com.example.data.model.AaishaCustomer
import com.example.data.model.UiState
import com.example.ui.components.AaishaEmptyState
import com.example.ui.components.AaishaErrorCard
import com.example.ui.components.AaishaScreenHeader
import com.example.ui.components.KpiMiniCard
import com.example.ui.components.formatMoney
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalBlue

@Composable
fun CustomersScreen(
    customersState: UiState<List<AaishaCustomer>>,
    onSaveCustomer: (AaishaCustomer, Boolean) -> Unit,
    onDeleteCustomer: (String) -> Unit,
    onRecordPayment: (AaishaCustomer?, Double, String, String) -> Unit,
    onOpenExcelSyncClick: () -> Unit = {},
    onBackClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onLockClick: () -> Unit,
    onExitAppClick: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var showCustomerDialog by remember { mutableStateOf(false) }
    var editingCustomer by remember { mutableStateOf<AaishaCustomer?>(null) }
    var paymentTargetCustomer by remember { mutableStateOf<AaishaCustomer?>(null) }
    var showGenericPaymentDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        AaishaScreenHeader(
            title = "إدارة العملاء",
            subtitle = "شاشة مستقلة بأكواد تلقائية تبدأ من 1001",
            onBackClick = onBackClick,
            onLockClick = onLockClick,
            onSettingsClick = onSettingsClick,
            onExitAppClick = onExitAppClick,
            actions = {
                IconButton(
                    onClick = onOpenExcelSyncClick,
                    modifier = Modifier.testTag("customers_excel_button")
                ) {
                    Icon(Icons.Filled.TableView, contentDescription = "إكسل العملاء", tint = Color.White)
                }
            }
        )

        when (customersState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            is UiState.Error -> Box(Modifier.padding(16.dp)) { AaishaErrorCard(customersState.message) }
            is UiState.Success -> {
                val allList = customersState.data
                val filtered = remember(allList, searchQuery) {
                    val q = searchQuery.trim().lowercase()
                    if (q.isEmpty()) allList else allList.filter {
                        it.name.lowercase().contains(q) || it.phone.contains(q) || it.code.lowercase().contains(q)
                    }
                }
                val totalReceivables = allList.sumOf { it.openingBalance }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiMiniCard(
                                label = "عدد العملاء",
                                value = "${allList.size}",
                                accentColor = RoyalBlue,
                                icon = Icons.Filled.People,
                                modifier = Modifier.weight(1f)
                            )
                            KpiMiniCard(
                                label = "إجمالي المديونيات",
                                value = formatMoney(totalReceivables),
                                accentColor = AmberGold,
                                icon = Icons.Filled.AccountBalanceWallet,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("بحث باسم العميل أو الهاتف أو الكود...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { showCustomerDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("add_customer_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("إضافة عميل")
                            }
                            OutlinedButton(
                                onClick = { showGenericPaymentDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Filled.Payment, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("تحصيل عام")
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        item { AaishaEmptyState("لا يوجد عملاء مطابقون", "أضف عميلاً جديداً لمتابعة فواتيره وأرصدته.") }
                    } else {
                        items(filtered, key = { it.id }) { cust ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(cust.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = "كود: ${cust.code} • ${cust.pricingType}" + if (cust.phone.isNotBlank()) " • ${cust.phone}" else "",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Surface(
                                            color = (if (cust.openingBalance > 0) AmberGold else EmeraldDark).copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text(
                                                text = formatMoney(cust.openingBalance),
                                                color = if (cust.openingBalance > 0) AmberGold else EmeraldDark,
                                                style = MaterialTheme.typography.labelLarge,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Button(
                                            onClick = { paymentTargetCustomer = cust },
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                                            modifier = Modifier.height(44.dp)
                                        ) {
                                            Icon(Icons.Filled.Payment, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("سداد دفعة")
                                        }
                                        Row {
                                            IconButton(onClick = { editingCustomer = cust }) {
                                                Icon(Icons.Filled.Edit, contentDescription = "تعديل", tint = RoyalBlue)
                                            }
                                            IconButton(onClick = { onDeleteCustomer(cust.id) }) {
                                                Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = CrimsonAlert)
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
    }

    val currentCustomers = (customersState as? UiState.Success)?.data ?: emptyList()
    val nextAutoCode = remember(currentCustomers) {
        AaishaCodeSequence.nextSequentialCode(currentCustomers.map { it.code }, 1001)
    }

    if (showCustomerDialog || editingCustomer != null) {
        StandaloneCustomerEditorDialog(
            initial = editingCustomer,
            nextAutoCode = nextAutoCode,
            onDismiss = {
                showCustomerDialog = false
                editingCustomer = null
            },
            onSave = { cust, isEdit ->
                onSaveCustomer(cust, isEdit)
                showCustomerDialog = false
                editingCustomer = null
            }
        )
    }

    if (paymentTargetCustomer != null || showGenericPaymentDialog) {
        StandaloneCustomerPaymentDialog(
            customer = paymentTargetCustomer,
            onDismiss = {
                paymentTargetCustomer = null
                showGenericPaymentDialog = false
            },
            onConfirm = { amount, method, notes ->
                onRecordPayment(paymentTargetCustomer, amount, method, notes)
                paymentTargetCustomer = null
                showGenericPaymentDialog = false
            }
        )
    }
}

@Composable
private fun StandaloneCustomerEditorDialog(
    initial: AaishaCustomer?,
    nextAutoCode: String,
    onDismiss: () -> Unit,
    onSave: (AaishaCustomer, Boolean) -> Unit
) {
    val isEdit = initial != null
    val fixedCode = remember(initial?.id, nextAutoCode) { initial?.code?.ifBlank { nextAutoCode } ?: nextAutoCode }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var pricingType by remember { mutableStateOf(initial?.pricingType ?: "قطاعي") }
    var balanceText by remember { mutableStateOf(initial?.openingBalance?.toString() ?: "0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) "تعديل العميل" else "إضافة عميل", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = fixedCode,
                    onValueChange = {},
                    readOnly = true,
                    enabled = false,
                    label = { Text("الكود التلقائي (ثابت)") },
                    trailingIcon = { Icon(Icons.Filled.Lock, contentDescription = "مغلق للتعديل") },
                    supportingText = { Text("يبدأ من 1001 ويتغير تلقائياً ولا يقبل الحذف أو التعديل") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("customer_locked_code_input")
                )
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم العميل *") }, singleLine = true)
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الهاتف") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true
                )
                OutlinedTextField(
                    value = balanceText,
                    onValueChange = { balanceText = it },
                    label = { Text("الرصيد المستحق") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AaishaConstants.PRICING_TYPES.forEach { pt ->
                        FilterChip(selected = pricingType == pt, onClick = { pricingType = pt }, label = { Text(pt) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cust = (initial ?: AaishaCustomer()).copy(
                        code = fixedCode,
                        name = name.trim(),
                        phone = phone.trim(),
                        pricingType = pricingType,
                        openingBalance = balanceText.trim().toDoubleOrNull() ?: 0.0
                    )
                    onSave(cust, isEdit)
                },
                enabled = name.trim().isNotEmpty()
            ) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun StandaloneCustomerPaymentDialog(
    customer: AaishaCustomer?,
    onDismiss: () -> Unit,
    onConfirm: (Double, String, String) -> Unit
) {
    var amountText by remember { mutableStateOf(customer?.openingBalance?.takeIf { it > 0 }?.toString() ?: "") }
    var method by remember { mutableStateOf(AaishaConstants.PAYMENT_METHODS.first()) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("سداد دفعة${customer?.let { " - ${it.name}" } ?: " نقدي"}", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("المبلغ المدفوع") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                Text("طريقة الدفع:", style = MaterialTheme.typography.labelMedium)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AaishaConstants.PAYMENT_METHODS.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            pair.forEach { m ->
                                FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) })
                            }
                        }
                    }
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("ملاحظات") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.trim().toDoubleOrNull() ?: 0.0
                    if (amt > 0.0) onConfirm(amt, method, notes)
                },
                enabled = (amountText.trim().toDoubleOrNull() ?: 0.0) > 0.0
            ) { Text("تسجيل السداد") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
