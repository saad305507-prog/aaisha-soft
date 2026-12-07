package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.SwitchAccount
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.AaishaAdminUser
import com.example.data.model.UiState
import com.example.ui.components.AaishaEmptyState
import com.example.ui.components.AaishaErrorCard
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalBlue

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UserPermissionsTab(
    adminUsersState: UiState<List<AaishaAdminUser>>,
    activeOperator: AaishaAdminUser?,
    onSaveAdminUser: (AaishaAdminUser, Boolean, () -> Unit) -> Unit,
    onDeleteAdminUser: (String) -> Unit,
    onSwitchOperator: (AaishaAdminUser?) -> Unit
) {
    var editingAdmin by remember { mutableStateOf<AaishaAdminUser?>(null) }
    var showEditor by remember { mutableStateOf(false) }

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
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = RoyalBlue)
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text("صلاحيات المستخدمين والمسؤولين", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "الجلسة النشطة: ${activeOperator?.displayName ?: "المدير العام (صلاحيات كاملة)"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldDark,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                editingAdmin = null
                                showEditor = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("add_admin_user_button")
                        ) {
                            Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("إضافة مسؤول جديد")
                        }
                        if (activeOperator != null) {
                            OutlinedButton(
                                onClick = { onSwitchOperator(null) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("switch_owner_session_button")
                            ) {
                                Icon(Icons.Filled.SwitchAccount, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("المدير العام")
                            }
                        }
                    }
                }
            }
        }

        when (adminUsersState) {
            is UiState.Loading -> item { Text("جاري تحميل قائمة المسؤولين...") }
            is UiState.Error -> item { AaishaErrorCard(adminUsersState.message) }
            is UiState.Success -> {
                val admins = adminUsersState.data
                if (admins.isEmpty()) {
                    item {
                        AaishaEmptyState(
                            title = "لا يوجد مسؤولون مضافون بعد",
                            hint = "أضف مسؤولين وحدد صلاحيات الدخول، الإعداد، الموردين، والتحكم الكامل."
                        )
                    }
                } else {
                    items(admins, key = { it.id }) { admin ->
                        val isCurrent = activeOperator?.id == admin.id
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            border = if (isCurrent) BorderStroke(1.5.dp, EmeraldDark) else null,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(admin.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "المستخدم: ${admin.username} • ${if (admin.isActive) "حساب نشط" else "موقوف"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (admin.isActive) EmeraldDark else CrimsonAlert
                                        )
                                    }
                                    Row {
                                        IconButton(
                                            onClick = {
                                                editingAdmin = admin
                                                showEditor = true
                                            },
                                            modifier = Modifier.testTag("edit_admin_${admin.id}")
                                        ) {
                                            Icon(Icons.Filled.Edit, contentDescription = "تعديل", tint = RoyalBlue)
                                        }
                                        IconButton(
                                            onClick = { onDeleteAdminUser(admin.id) },
                                            modifier = Modifier.testTag("delete_admin_${admin.id}")
                                        ) {
                                            Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = CrimsonAlert)
                                        }
                                    }
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    PermPill("صلاحية الدخول", admin.canLogin)
                                    PermPill("صلاحية الإعداد", admin.fullControl || admin.canAccessSettings)
                                    PermPill("صلاحية الموردين", admin.fullControl || admin.canAccessSuppliers)
                                    PermPill("تحكم كامل", admin.fullControl, AmberGold)
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    OutlinedButton(
                                        onClick = { onSwitchOperator(admin) },
                                        enabled = admin.isActive && admin.canLogin && !isCurrent,
                                        modifier = Modifier.testTag("activate_admin_session_${admin.id}")
                                    ) {
                                        if (isCurrent) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldDark, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("نشط الآن")
                                        } else {
                                            Text("تفعيل جلسة المسؤول")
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

    if (showEditor) {
        AdminUserEditorDialog(
            initial = editingAdmin,
            onDismiss = { showEditor = false },
            onSave = { admin ->
                onSaveAdminUser(admin, editingAdmin != null) {
                    showEditor = false
                }
            }
        )
    }
}

@Composable
private fun PermPill(label: String, allowed: Boolean, activeTint: Color = EmeraldDark) {
    Surface(
        color = (if (allowed) activeTint else Color.Gray).copy(alpha = 0.14f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = (if (allowed) "✓ " else "✕ ") + label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (allowed) activeTint else Color.Gray,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun AdminUserEditorDialog(
    initial: AaishaAdminUser?,
    onDismiss: () -> Unit,
    onSave: (AaishaAdminUser) -> Unit
) {
    var displayName by remember { mutableStateOf(initial?.displayName ?: "") }
    var username by remember { mutableStateOf(initial?.username ?: "") }
    var pinOrPass by remember { mutableStateOf(initial?.pinOrPass ?: "") }
    var canLogin by remember { mutableStateOf(initial?.canLogin ?: true) }
    var canAccessSettings by remember { mutableStateOf(initial?.canAccessSettings ?: false) }
    var canAccessSuppliers by remember { mutableStateOf(initial?.canAccessSuppliers ?: true) }
    var fullControl by remember { mutableStateOf(initial?.fullControl ?: false) }
    var isActive by remember { mutableStateOf(initial?.isActive ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) "إضافة مسؤول جديد" else "تعديل صلاحيات المسؤول",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("الاسم الظاهر للمسؤول") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_display_name_input")
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("اسم المستخدم للدخول") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_username_input")
                )
                OutlinedTextField(
                    value = pinOrPass,
                    onValueChange = { pinOrPass = it },
                    label = { Text("كلمة المرور أو رمز PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_password_input")
                )

                PermSwitchRow("صلاحيات الدخول", canLogin) { canLogin = it }
                PermSwitchRow("صلاحيات الإعدادات", fullControl || canAccessSettings) { canAccessSettings = it }
                PermSwitchRow("صلاحيات الموردين", fullControl || canAccessSuppliers) { canAccessSuppliers = it }
                PermSwitchRow("صلاحيات التحكم الكامل", fullControl) { enabled ->
                    fullControl = enabled
                    if (enabled) {
                        canLogin = true
                        canAccessSettings = true
                        canAccessSuppliers = true
                    }
                }
                PermSwitchRow("حساب مفعل ونشط", isActive) { isActive = it }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        AaishaAdminUser(
                            id = initial?.id ?: "",
                            username = username.trim(),
                            displayName = displayName.trim(),
                            pinOrPass = pinOrPass.trim(),
                            canLogin = canLogin,
                            canAccessSettings = fullControl || canAccessSettings,
                            canAccessSuppliers = fullControl || canAccessSuppliers,
                            fullControl = fullControl,
                            isActive = isActive
                        )
                    )
                },
                enabled = displayName.isNotBlank() && username.isNotBlank() && pinOrPass.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                modifier = Modifier.testTag("save_admin_user_button")
            ) {
                Text("حفظ المسؤول")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
private fun PermSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
