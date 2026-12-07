package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.unit.dp
import com.example.data.model.AaishaCodeSequence
import com.example.data.model.AaishaConstants
import com.example.data.model.AaishaEmployee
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
fun EmployeesScreen(
    employeesState: UiState<List<AaishaEmployee>>,
    onSaveEmployee: (AaishaEmployee, Boolean, () -> Unit) -> Unit,
    onPayoutSalary: (AaishaEmployee, String) -> Unit,
    onDeleteEmployee: (String) -> Unit,
    onNotify: (String, Boolean) -> Unit,
    onBackClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onLockClick: () -> Unit,
    onExitAppClick: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("الكل") }
    var showEditor by remember { mutableStateOf(false) }
    var editingEmployee by remember { mutableStateOf<AaishaEmployee?>(null) }
    var viewingProfile by remember { mutableStateOf<AaishaEmployee?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        AaishaScreenHeader(
            title = "الموظفون وملفات التعيين",
            subtitle = "إدارة كاملة • حفظ مسوغات التعيين (5 مستندات) • تقييمات ذكية",
            onBackClick = onBackClick,
            onLockClick = onLockClick,
            onSettingsClick = onSettingsClick,
            onExitAppClick = onExitAppClick
        )

        when (employeesState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            is UiState.Error -> Box(Modifier.padding(16.dp)) { AaishaErrorCard(employeesState.message) }
            is UiState.Success -> {
                val allList = employeesState.data
                val filtered = remember(allList, searchQuery, statusFilter) {
                    val q = searchQuery.trim().lowercase()
                    allList.filter { emp ->
                        val matchesStatus = statusFilter == "الكل" || emp.status == statusFilter
                        val matchesSearch = q.isEmpty() ||
                            emp.name.lowercase().contains(q) ||
                            emp.jobTitle.lowercase().contains(q) ||
                            emp.code.lowercase().contains(q)
                        matchesStatus && matchesSearch
                    }
                }

                val monthlyPayroll = allList.filter { it.status == "نشط" }.sumOf { it.netSalary }
                val completeFilesCount = allList.count { it.uploadedDocsCount == 5 }
                val topPerformer = allList.maxByOrNull { it.performanceRating * 100 + it.attendanceScore }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiMiniCard(
                                label = "عدد الموظفين",
                                value = "${allList.size} ($completeFilesCount مكتمل)",
                                accentColor = RoyalBlue,
                                icon = Icons.Filled.Badge,
                                modifier = Modifier.weight(1f)
                            )
                            KpiMiniCard(
                                label = "مسير الرواتب",
                                value = formatMoney(monthlyPayroll),
                                accentColor = EmeraldDark,
                                icon = Icons.Filled.Payments,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (topPerformer != null) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = AmberGold.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewingProfile = topPerformer }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = AmberGold)
                                    Spacer(Modifier.width(8.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = "الموظف المتميز ذكياً: ${topPerformer.name}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = "${topPerformer.smartDistinctionBadge} • انضباط ${topPerformer.attendanceScore}%",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("ابحث باسم الموظف أو الوظيفة أو الكود...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            (listOf("الكل") + AaishaConstants.EMPLOYEE_STATUSES).forEach { st ->
                                FilterChip(selected = statusFilter == st, onClick = { statusFilter = st }, label = { Text(st) })
                            }
                        }
                    }

                    item {
                        Button(
                            onClick = { showEditor = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("add_employee_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("إضافة موظف وملف تعيين جديد")
                        }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            AaishaEmptyState(
                                title = "لا يوجد موظفون مطابقون",
                                hint = "أضف موظفاً وارفع صوَر مسوغات التعيين الخمسة باسمه في ملف خاص.",
                                icon = Icons.Filled.FolderShared
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { emp ->
                            Card(
                                onClick = { viewingProfile = emp },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("employee_card_${emp.id}"),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(
                                                    text = emp.name,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = RoyalBlue
                                                )
                                                Surface(
                                                    color = if (emp.roleType == "بائع") RoyalBlue.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        text = if (emp.roleType == "بائع") "بائع • فرعي" else "موظف",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (emp.roleType == "بائع") RoyalBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "كود: ${emp.code.ifBlank { "—" }} • ${emp.jobTitle.ifBlank { emp.roleType }} • ${emp.department.ifBlank { "عام" }} • ${emp.status}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Surface(
                                            color = EmeraldDark.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = formatMoney(emp.netSalary),
                                                color = EmeraldDark,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = "${emp.smartDistinctionBadge} • أيام العمل ${emp.workingDays}/${emp.monthDays} • ${emp.payoutStatus}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AmberGold,
                                        fontWeight = FontWeight.Bold
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("الملفات (${emp.uploadedDocsCount}/5)", style = MaterialTheme.typography.labelSmall)
                                        LinearProgressIndicator(
                                            progress = { (emp.uploadedDocsCount / 5f).coerceIn(0f, 1f) },
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = { editingEmployee = emp }, modifier = Modifier.size(36.dp)) {
                                            Icon(Icons.Filled.Edit, contentDescription = "تعديل", tint = RoyalBlue)
                                        }
                                        IconButton(onClick = { onDeleteEmployee(emp.id) }, modifier = Modifier.size(36.dp)) {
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

    if (viewingProfile != null) {
        val emp = viewingProfile!!
        EmployeeFullProfileDialog(
            employee = emp,
            onPayoutSalary = { target ->
                onPayoutSalary(target, AaishaConstants.VAULT_CASH)
                viewingProfile = null
            },
            onNotify = onNotify,
            onDismiss = { viewingProfile = null },
            onEdit = {
                viewingProfile = null
                editingEmployee = emp
            },
            onDelete = {
                viewingProfile = null
                onDeleteEmployee(emp.id)
            }
        )
    }

    val currentEmployees = (employeesState as? UiState.Success)?.data ?: emptyList()
    val nextAutoCode = remember(currentEmployees) {
        AaishaCodeSequence.nextSequentialCode(currentEmployees.map { it.code }, 1001)
    }

    if (showEditor || editingEmployee != null) {
        EmployeeEditorDialog(
            initial = editingEmployee,
            nextAutoCode = nextAutoCode,
            onNotify = onNotify,
            onDismiss = {
                showEditor = false
                editingEmployee = null
            },
            onSave = { emp, isEdit ->
                onSaveEmployee(emp, isEdit) {
                    showEditor = false
                    editingEmployee = null
                }
            }
        )
    }
}
