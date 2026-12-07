package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhonelinkRing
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
import com.example.data.model.AaishaConstants
import com.example.data.model.AaishaCustomer
import com.example.data.model.AaishaFinanceEntry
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

@Composable
fun FinanceTreasuryScreen(
    financeState: UiState<List<AaishaFinanceEntry>>,
    onRecordPayment: (AaishaCustomer?, Double, String, String, String) -> Unit,
    onAddFinanceEntry: (kind: String, title: String, amount: Double, partyName: String, notes: String, vault: String) -> Unit,
    onTransferBetweenVaults: (fromVault: String, toVault: String, amount: Double, notes: String) -> Unit,
    onDeleteFinanceEntry: (String) -> Unit,
    onBackClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onLockClick: () -> Unit,
    onExitAppClick: () -> Unit
) {
    var showFinanceDialog by remember { mutableStateOf(false) }
    var showCashPaymentDialog by remember { mutableStateOf(false) }
    var showTransferDialog by remember { mutableStateOf(false) }
    var selectedVaultFilter by remember { mutableStateOf("الكل") }

    Column(modifier = Modifier.fillMaxSize()) {
        AaishaScreenHeader(
            title = "المالية والخزينة",
            subtitle = "الخزينة الرئيسية • خزنة كاش • خزنة انستا باي",
            onBackClick = onBackClick,
            onLockClick = onLockClick,
            onSettingsClick = onSettingsClick,
            onExitAppClick = onExitAppClick
        )

        when (financeState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            is UiState.Error -> Box(Modifier.padding(16.dp)) { AaishaErrorCard(financeState.message) }
            is UiState.Success -> {
                val entries = remember(financeState.data) {
                    financeState.data.sortedByDescending { it.entryDateMillis }
                }
                val filteredEntries = remember(entries, selectedVaultFilter) {
                    if (selectedVaultFilter == "الكل") entries else entries.filter { it.vault == selectedVaultFilter }
                }
                val totalIncome = entries.filter { it.kind == "income" }.sumOf { it.amount }
                val totalOut = entries.filter { it.kind != "income" }.sumOf { it.amount }
                val totalMainNet = totalIncome - totalOut

                val mainVaultBalance = entries.filter { it.vault == AaishaConstants.VAULT_MAIN_AUTO }
                    .sumOf { if (it.kind == "income") it.amount else -it.amount }
                val cashVaultBalance = entries.filter { it.vault == AaishaConstants.VAULT_CASH }
                    .sumOf { if (it.kind == "income") it.amount else -it.amount }
                val instapayVaultBalance = entries.filter { it.vault == AaishaConstants.VAULT_INSTAPAY }
                    .sumOf { if (it.kind == "income") it.amount else -it.amount }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Master Auto Treasury + Income / Expense summary
                    item {
                        KpiMiniCard(
                            label = "الخزينة التلقائية الرئيسية (الإجمالي المجمع)",
                            value = formatMoney(totalMainNet),
                            accentColor = RoyalBlue,
                            icon = Icons.Filled.AccountBalance,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiMiniCard(
                                label = "خزنة كاش",
                                value = formatMoney(cashVaultBalance),
                                accentColor = EmeraldDark,
                                icon = Icons.Filled.Payments,
                                modifier = Modifier.weight(1f)
                            )
                            KpiMiniCard(
                                label = "خزنة انستا باي",
                                value = formatMoney(instapayVaultBalance),
                                accentColor = AmberGold,
                                icon = Icons.Filled.PhonelinkRing,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiMiniCard(
                                label = "رصيد الرئيسية المباشر",
                                value = formatMoney(mainVaultBalance),
                                accentColor = RoyalBlue,
                                icon = Icons.Filled.AccountBalanceWallet,
                                modifier = Modifier.weight(1f)
                            )
                            KpiMiniCard(
                                label = "الوارد / المنصرف",
                                value = "${formatMoney(totalIncome)} / ${formatMoney(totalOut)}",
                                accentColor = CrimsonAlert,
                                icon = Icons.Filled.ArrowUpward,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Actions
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { showFinanceDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("add_finance_entry_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("حركة مالية")
                            }
                            OutlinedButton(
                                onClick = { showCashPaymentDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("cash_payment_dialog_button")
                            ) {
                                Icon(Icons.Filled.Payment, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("إيداع بالخزنة")
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { showTransferDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = androidx.compose.ui.graphics.Color(0xFF0A0F1E)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("transfer_between_vaults_button")
                        ) {
                            Icon(Icons.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تحويل رصيد بين الخزن (الرئيسية / كاش / انستا باي)", fontWeight = FontWeight.Bold)
                        }
                    }

                    // Vault Filter Chips
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            (listOf("الكل") + AaishaConstants.VAULT_TYPES).forEach { v ->
                                FilterChip(
                                    selected = selectedVaultFilter == v,
                                    onClick = { selectedVaultFilter = v },
                                    label = { Text(v) }
                                )
                            }
                        }
                    }

                    if (filteredEntries.isEmpty()) {
                        item { AaishaEmptyState("سجل الخزينة المختارة فارغ", "ستظهر هنا حركات البيع والمشتريات والمصروفات وسدادات العملاء.") }
                    } else {
                        items(filteredEntries, key = { it.id }) { entry ->
                            val isIncome = entry.kind == "income"
                            val kindLabel = when (entry.kind) {
                                "income" -> "إيراد"
                                "expense" -> "مصروف"
                                "purchase" -> "مشتريات"
                                else -> "مرتجع"
                            }
                            val color = if (isIncome) EmeraldDark else CrimsonAlert

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Surface(
                                                color = RoyalBlue.copy(alpha = 0.12f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = entry.vault,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = RoyalBlue,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Text(kindLabel, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold)
                                        }
                                        Text(entry.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        if (entry.notes.isNotBlank()) {
                                            Text(entry.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(
                                            text = formatDateTime(entry.entryDateMillis),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "${if (isIncome) "+" else "-"}${formatMoney(entry.amount)}",
                                        color = color,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(onClick = { onDeleteFinanceEntry(entry.id) }) {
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

    if (showFinanceDialog) {
        StandaloneFinanceEntryDialog(
            onDismiss = { showFinanceDialog = false },
            onSave = { kind, title, amount, party, notes, vault ->
                onAddFinanceEntry(kind, title, amount, party, notes, vault)
                showFinanceDialog = false
            }
        )
    }

    if (showCashPaymentDialog) {
        var amountText by remember { mutableStateOf("") }
        var method by remember { mutableStateOf(AaishaConstants.PAYMENT_METHODS.first()) }
        var vault by remember { mutableStateOf(AaishaConstants.VAULT_CASH) }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCashPaymentDialog = false },
            title = { Text("إيداع / سداد في الخزينة", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("المبلغ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    Text("الخزينة المستقبلة:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    AaishaConstants.VAULT_TYPES.forEach { v ->
                        FilterChip(
                            selected = vault == v,
                            onClick = { vault = v },
                            label = { Text(v) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    AaishaConstants.PAYMENT_METHODS.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            pair.forEach { m ->
                                FilterChip(
                                    selected = method == m,
                                    onClick = {
                                        method = m
                                        if (m == "انستا باي") vault = AaishaConstants.VAULT_INSTAPAY
                                    },
                                    label = { Text(m) }
                                )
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
                        if (amt > 0.0) {
                            onRecordPayment(null, amt, method, notes, vault)
                            showCashPaymentDialog = false
                        }
                    },
                    enabled = (amountText.trim().toDoubleOrNull() ?: 0.0) > 0.0
                ) { Text("تسجيل") }
            },
            dismissButton = { TextButton(onClick = { showCashPaymentDialog = false }) { Text("إلغاء") } }
        )
    }

    if (showTransferDialog) {
        var fromVault by remember { mutableStateOf(AaishaConstants.VAULT_CASH) }
        var toVault by remember { mutableStateOf(AaishaConstants.VAULT_MAIN_AUTO) }
        var amountText by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showTransferDialog = false },
            title = { Text("تحويل رصيد بين الخزن", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("من خزنة:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    AaishaConstants.VAULT_TYPES.forEach { v ->
                        FilterChip(selected = fromVault == v, onClick = { fromVault = v }, label = { Text(v) }, modifier = Modifier.fillMaxWidth())
                    }
                    Text("إلى خزنة:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    AaishaConstants.VAULT_TYPES.forEach { v ->
                        FilterChip(selected = toVault == v, onClick = { toVault = v }, label = { Text(v) }, modifier = Modifier.fillMaxWidth())
                    }
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("المبلغ المحول") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("ملاحظات") }, singleLine = true)
                }
            },
            confirmButton = {
                val amt = amountText.trim().toDoubleOrNull() ?: 0.0
                Button(
                    onClick = {
                        onTransferBetweenVaults(fromVault, toVault, amt, notes)
                        showTransferDialog = false
                    },
                    enabled = fromVault != toVault && amt > 0.0
                ) { Text("تنفيذ التحويل") }
            },
            dismissButton = { TextButton(onClick = { showTransferDialog = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun StandaloneFinanceEntryDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, Double, String, String, String) -> Unit
) {
    var kind by remember { mutableStateOf("expense") }
    var vault by remember { mutableStateOf(AaishaConstants.VAULT_CASH) }
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var party by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تسجيل حركة مالية", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = kind == "income", onClick = { kind = "income" }, label = { Text("إيراد") })
                    FilterChip(selected = kind == "expense", onClick = { kind = "expense" }, label = { Text("مصروف") })
                }
                Text("الخزينة:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                AaishaConstants.VAULT_TYPES.forEach { v ->
                    FilterChip(selected = vault == v, onClick = { vault = v }, label = { Text(v) }, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("البيان / العنوان") }, singleLine = true)
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("المبلغ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                OutlinedTextField(value = party, onValueChange = { party = it }, label = { Text("الجهة (اختياري)") }, singleLine = true)
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("ملاحظات") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.trim().toDoubleOrNull() ?: 0.0
                    if (title.trim().isNotEmpty() && amt >= 0.0) {
                        onSave(kind, title, amt, party, notes, vault)
                    }
                },
                enabled = title.trim().isNotEmpty() && (amountText.trim().toDoubleOrNull() ?: -1.0) >= 0.0
            ) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
