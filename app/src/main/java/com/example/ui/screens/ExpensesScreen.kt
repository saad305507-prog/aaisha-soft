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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.data.model.AaishaConstants
import com.example.data.model.AaishaExpense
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
fun ExpensesScreen(
    expensesState: UiState<List<AaishaExpense>>,
    onAddExpense: (AaishaExpense, () -> Unit) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onBackClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onLockClick: () -> Unit,
    onExitAppClick: () -> Unit
) {
    var category by remember { mutableStateOf(AaishaConstants.EXPENSE_CATEGORIES.first()) }
    var vault by remember { mutableStateOf(AaishaConstants.VAULT_CASH) }
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var filterCategory by remember { mutableStateOf("الكل") }

    Column(modifier = Modifier.fillMaxSize()) {
        AaishaScreenHeader(
            title = "المصروفات",
            subtitle = "تسجيل المصروفات وربطها التلقائي بالخزينة المختارة",
            onBackClick = onBackClick,
            onLockClick = onLockClick,
            onSettingsClick = onSettingsClick,
            onExitAppClick = onExitAppClick
        )

        when (expensesState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            is UiState.Error -> Box(Modifier.padding(16.dp)) { AaishaErrorCard(expensesState.message) }
            is UiState.Success -> {
                val allExpenses = remember(expensesState.data) {
                    expensesState.data.sortedByDescending { it.expenseDateMillis }
                }
                val filtered = remember(allExpenses, filterCategory) {
                    if (filterCategory == "الكل") allExpenses else allExpenses.filter { it.category == filterCategory }
                }
                val totalAmount = allExpenses.sumOf { it.amount }
                val cashExpenses = allExpenses.filter { it.vault == AaishaConstants.VAULT_CASH }.sumOf { it.amount }
                val instaExpenses = allExpenses.filter { it.vault == AaishaConstants.VAULT_INSTAPAY }.sumOf { it.amount }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiMiniCard(
                                label = "إجمالي المصروفات",
                                value = formatMoney(totalAmount),
                                accentColor = CrimsonAlert,
                                icon = Icons.Filled.MoneyOff,
                                modifier = Modifier.weight(1f)
                            )
                            KpiMiniCard(
                                label = "من خزنة كاش",
                                value = formatMoney(cashExpenses),
                                accentColor = AmberGold,
                                icon = Icons.Filled.AccountBalanceWallet,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (instaExpenses > 0.0) {
                            Spacer(Modifier.height(8.dp))
                            KpiMiniCard(
                                label = "من خزنة انستا باي",
                                value = formatMoney(instaExpenses),
                                accentColor = RoyalBlue,
                                icon = Icons.Filled.Receipt,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    // Add Expense Form
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("تسجيل مصروف جديد", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                                Text("التصنيف:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AaishaConstants.EXPENSE_CATEGORIES.forEach { cat ->
                                        FilterChip(
                                            selected = category == cat,
                                            onClick = { category = cat },
                                            label = { Text(cat) }
                                        )
                                    }
                                }

                                Text("الخصم من الخزينة:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AaishaConstants.VAULT_TYPES.forEach { v ->
                                        FilterChip(
                                            selected = vault == v,
                                            onClick = { vault = v },
                                            label = { Text(v) }
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = title,
                                    onValueChange = { title = it },
                                    label = { Text("بيان المصروف *") },
                                    placeholder = { Text("مثال: فاتورة كهرباء، إيجار المحل...") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("expense_title_input")
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = amountText,
                                        onValueChange = { amountText = it },
                                        label = { Text("المبلغ (ج.م) *") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f).testTag("expense_amount_input")
                                    )
                                    OutlinedTextField(
                                        value = notes,
                                        onValueChange = { notes = it },
                                        label = { Text("ملاحظات") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                val amount = amountText.trim().toDoubleOrNull() ?: 0.0
                                Button(
                                    onClick = {
                                        onAddExpense(
                                            AaishaExpense(
                                                category = category,
                                                title = title.trim(),
                                                amount = amount,
                                                vault = vault,
                                                notes = notes.trim()
                                            )
                                        ) {
                                            title = ""
                                            amountText = ""
                                            notes = ""
                                        }
                                    },
                                    enabled = title.trim().isNotEmpty() && amount > 0.0,
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_expense_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("تسجيل المصروف وخصمه من $vault", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Filter chips
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            (listOf("الكل") + AaishaConstants.EXPENSE_CATEGORIES).forEach { cat ->
                                FilterChip(
                                    selected = filterCategory == cat,
                                    onClick = { filterCategory = cat },
                                    label = { Text(cat) }
                                )
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            AaishaEmptyState(
                                title = "لا توجد مصروفات مسجلة",
                                hint = "سجل المصروفات اليومية ليتم خصمها تلقائياً من الخزينة المختارة."
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { exp ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Surface(
                                                color = CrimsonAlert.copy(alpha = 0.14f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = exp.category,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = CrimsonAlert,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Surface(
                                                color = RoyalBlue.copy(alpha = 0.12f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = exp.vault,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = RoyalBlue,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(exp.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        if (exp.notes.isNotBlank()) {
                                            Text(exp.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(
                                            text = formatDateTime(exp.expenseDateMillis),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "-${formatMoney(exp.amount)}",
                                        color = CrimsonAlert,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    IconButton(onClick = { onDeleteExpense(exp.id) }) {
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
