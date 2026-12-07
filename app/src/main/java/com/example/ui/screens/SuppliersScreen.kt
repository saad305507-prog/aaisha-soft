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
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.example.data.model.AaishaSupplier
import com.example.data.model.UiState
import com.example.ui.components.AaishaEmptyState
import com.example.ui.components.AaishaErrorCard
import com.example.ui.components.AaishaScreenHeader
import com.example.ui.components.KpiMiniCard
import com.example.ui.components.formatMoney
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.RoyalBlue

@Composable
fun SuppliersScreen(
    suppliersState: UiState<List<AaishaSupplier>>,
    onSaveSupplier: (AaishaSupplier, Boolean) -> Unit,
    onDeleteSupplier: (String) -> Unit,
    onOpenExcelSyncClick: () -> Unit = {},
    onBackClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onLockClick: () -> Unit,
    onExitAppClick: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var showSupplierDialog by remember { mutableStateOf(false) }
    var editingSupplier by remember { mutableStateOf<AaishaSupplier?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        AaishaScreenHeader(
            title = "إدارة الموردين",
            subtitle = "شاشة مستقلة بأكواد تلقائية تبدأ من 1001",
            onBackClick = onBackClick,
            onLockClick = onLockClick,
            onSettingsClick = onSettingsClick,
            onExitAppClick = onExitAppClick,
            actions = {
                IconButton(
                    onClick = onOpenExcelSyncClick,
                    modifier = Modifier.testTag("suppliers_excel_button")
                ) {
                    Icon(Icons.Filled.TableView, contentDescription = "إكسل الموردين", tint = Color.White)
                }
            }
        )

        when (suppliersState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            is UiState.Error -> Box(Modifier.padding(16.dp)) { AaishaErrorCard(suppliersState.message) }
            is UiState.Success -> {
                val allList = suppliersState.data
                val filtered = remember(allList, searchQuery) {
                    val q = searchQuery.trim().lowercase()
                    if (q.isEmpty()) allList else allList.filter {
                        it.name.lowercase().contains(q) || it.phone.contains(q) || it.code.lowercase().contains(q)
                    }
                }
                val totalPayables = allList.sumOf { it.balance }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiMiniCard(
                                label = "عدد الموردين",
                                value = "${allList.size}",
                                accentColor = RoyalBlue,
                                icon = Icons.Filled.LocalShipping,
                                modifier = Modifier.weight(1f)
                            )
                            KpiMiniCard(
                                label = "إجمالي الأرصدة",
                                value = formatMoney(totalPayables),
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
                            placeholder = { Text("بحث باسم المورد أو الكود أو الهاتف...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        Button(
                            onClick = { showSupplierDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("add_supplier_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("إضافة مورد جديد")
                        }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            AaishaEmptyState(
                                title = "لا يوجد موردون مطابقون",
                                hint = "أضف مورداً لتسجيل فواتير المشتريات باسمه.",
                                icon = Icons.Filled.LocalShipping
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { sup ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(sup.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "كود: ${sup.code}" +
                                                (if (sup.phone.isNotBlank()) " • ${sup.phone}" else "") +
                                                (if (sup.address.isNotBlank()) " • ${sup.address}" else ""),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "الرصيد: ${formatMoney(sup.balance)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = RoyalBlue,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = { editingSupplier = sup }) {
                                            Icon(Icons.Filled.Edit, contentDescription = "تعديل", tint = RoyalBlue)
                                        }
                                        IconButton(onClick = { onDeleteSupplier(sup.id) }) {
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

    val currentSuppliers = (suppliersState as? UiState.Success)?.data ?: emptyList()
    val nextAutoCode = remember(currentSuppliers) {
        AaishaCodeSequence.nextSequentialCode(currentSuppliers.map { it.code }, 1001)
    }

    if (showSupplierDialog || editingSupplier != null) {
        StandaloneSupplierEditorDialog(
            initial = editingSupplier,
            nextAutoCode = nextAutoCode,
            onDismiss = {
                showSupplierDialog = false
                editingSupplier = null
            },
            onSave = { sup, isEdit ->
                onSaveSupplier(sup, isEdit)
                showSupplierDialog = false
                editingSupplier = null
            }
        )
    }
}

@Composable
private fun StandaloneSupplierEditorDialog(
    initial: AaishaSupplier?,
    nextAutoCode: String,
    onDismiss: () -> Unit,
    onSave: (AaishaSupplier, Boolean) -> Unit
) {
    val isEdit = initial != null
    val fixedCode = remember(initial?.id, nextAutoCode) { initial?.code?.ifBlank { nextAutoCode } ?: nextAutoCode }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var address by remember { mutableStateOf(initial?.address ?: "") }
    var balanceText by remember { mutableStateOf(initial?.balance?.toString() ?: "0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) "تعديل المورد" else "إضافة مورد", fontWeight = FontWeight.Bold) },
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
                    modifier = Modifier.fillMaxWidth().testTag("supplier_locked_code_input")
                )
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم المورد *") }, singleLine = true)
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("الهاتف") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true
                )
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("العنوان") }, singleLine = true)
                OutlinedTextField(
                    value = balanceText,
                    onValueChange = { balanceText = it },
                    label = { Text("الرصيد (+ له / - عليه)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val sup = (initial ?: AaishaSupplier()).copy(
                        code = fixedCode,
                        name = name.trim(),
                        phone = phone.trim(),
                        address = address.trim(),
                        balance = balanceText.trim().toDoubleOrNull() ?: 0.0
                    )
                    onSave(sup, isEdit)
                },
                enabled = name.trim().isNotEmpty()
            ) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
