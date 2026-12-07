package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.EmployeeDocumentStorage
import com.example.data.model.AaishaConstants
import com.example.data.model.AaishaEmployee
import com.example.ui.components.formatMoney
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalBlue
import kotlin.math.roundToInt

private data class HiringDocSlot(
    val key: String,
    val label: String,
    val path: String
)

private fun buildLeaveRequestDocumentText(employee: AaishaEmployee): String = """
    نموذج طلب إجازة موظف — عائشة سوفت
    =======================================
    اسم الموظف: ${employee.name}
    الكود الوظيفي: ${employee.code.ifBlank { "-" }}
    المسمى الوظيفي: ${employee.jobTitle.ifBlank { "-" }}
    القسم: ${employee.department.ifBlank { "-" }}
    مدة الإجازة المطلوبة: ${employee.leaveDuration} ${employee.leaveUnit}
    أيام العمل الفعلية بالشهر: ${employee.workingDays} من ${employee.monthDays} يوم
    ملاحظات الإجازة: ${employee.leaveNotes.ifBlank { "لا توجد ملاحظات إضافية" }}
    توقيع الموظف: ..............................
    اعتماد المدير: ..............................
""".trimIndent()

@Composable
fun EmployeeFullProfileDialog(
    employee: AaishaEmployee,
    onPayoutSalary: (AaishaEmployee) -> Unit,
    onNotify: (String, Boolean) -> Unit,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    var previewPhoto by remember { mutableStateOf<Pair<String, Bitmap>?>(null) }

    val downloadLeaveDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { destUri ->
        if (destUri != null) {
            val ok = if (employee.leaveRequestDocPath.isNotBlank()) {
                EmployeeDocumentStorage.copyFileToDestinationUri(context, employee.leaveRequestDocPath, destUri)
            } else {
                EmployeeDocumentStorage.writeTextToUri(context, buildLeaveRequestDocumentText(employee), destUri)
            }
            onNotify(if (ok) "تم تحميل نموذج طلب الإجازة بنجاح" else "تعذر حفظ طلب الإجازة", !ok)
        }
    }

    val docSlots = remember(employee) {
        listOf(
            HiringDocSlot("id_front", "البطاقة (وجه)", employee.docIdFrontPath),
            HiringDocSlot("id_back", "البطاقة (ظهر)", employee.docIdBackPath),
            HiringDocSlot("criminal", "فيش جنائي", employee.docCriminalPath),
            HiringDocSlot("birth", "شهادة الميلاد", employee.docBirthPath),
            HiringDocSlot("education", "شهادة تعليم", employee.docEducationPath)
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
                .widthIn(max = 560.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Badge, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(employee.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                            Text(
                                text = "${employee.jobTitle.ifBlank { "موظف" }} • ${employee.department.ifBlank { "عام" }} • كود ${employee.code}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "إغلاق")
                    }
                }

                // Smart Distinction Card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AmberGold.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = AmberGold)
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(employee.smartDistinctionBadge, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                text = "التقييم: ${employee.performanceRating}/5 • الالتزام: ${employee.attendanceScore}% • ملف التعيين: ${employee.uploadedDocsCount}/5",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                // Personal, HR Payroll, Penalties, Advances, Leave Info
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ProfileInfoRow("الحالة الوظيفية", employee.status)
                        ProfileInfoRow("رقم الهاتف", employee.phone.ifBlank { "-" })
                        ProfileInfoRow("الرقم القومي", employee.nationalId.ifBlank { "-" })
                        ProfileInfoRow("تاريخ التعيين", employee.hireDate.ifBlank { "-" })
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        ProfileInfoRow("أيام العمل / الشهر", "${employee.workingDays} من ${employee.monthDays} يوم")
                        ProfileInfoRow("الراتب الأساسي الشهري", formatMoney(employee.baseSalary))
                        ProfileInfoRow("المستحق تلقائياً عن أيام العمل", formatMoney(employee.earnedBaseSalary))
                        ProfileInfoRow("الحوافز والمكافآت", formatMoney(employee.bonus))
                        ProfileInfoRow("نسبة الربح (${employee.profitSharePercent}%)", formatMoney(employee.profitShareAmount))
                        ProfileInfoRow("الجزاءات", formatMoney(employee.penalties))
                        ProfileInfoRow("الخصومات", formatMoney(employee.deductions))
                        ProfileInfoRow("السلف", formatMoney(employee.advances))
                        ProfileInfoRow("مصروفات الموظف", formatMoney(employee.employeeExpense))
                        ProfileInfoRow("حالة القبض", employee.payoutStatus, highlight = employee.payoutStatus == "تم القبض")
                        ProfileInfoRow("صافي الراتب المستحق", formatMoney(employee.netSalary), highlight = true)
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        ProfileInfoRow("الإجازة المسجلة", if (employee.leaveDuration > 0) "${employee.leaveDuration} ${employee.leaveUnit}" else "لا توجد إجازة")
                        if (employee.leaveNotes.isNotBlank()) {
                            Text("تفاصيل الإجازة: ${employee.leaveNotes}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (employee.notes.isNotBlank()) {
                            Text("ملاحظات: ${employee.notes}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                // Quick Salary Payout + Download Leave Request
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (employee.payoutStatus != "تم القبض" && employee.netSalary > 0.0) {
                        Button(
                            onClick = { onPayoutSalary(employee) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("payout_employee_salary_button")
                        ) {
                            Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("صرف الراتب")
                        }
                    }
                    OutlinedButton(
                        onClick = { downloadLeaveDocLauncher.launch("leave_request_${employee.name.ifBlank { "emp" }}.txt") },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("download_leave_request_button")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("تحميل طلب إجازة")
                    }
                }

                // 5 Hiring Document Photos
                Text("مسوغات التعيين المحفوظة بمجلد الموظف (${employee.uploadedDocsCount}/5)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                docSlots.forEach { slot ->
                    val bmp = remember(slot.path) { EmployeeDocumentStorage.loadScaledBitmap(slot.path, 600) }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (bmp != null) EmeraldDark.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, if (bmp != null) EmeraldDark.copy(alpha = 0.3f) else Color.Gray.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = bmp != null) {
                                if (bmp != null) previewPhoto = slot.label to bmp
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(slot.label, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = if (bmp != null) "مرفوعة ومحفوظة — اضغط للتكبير" else "لم تُرفع بعد",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (bmp != null) EmeraldDark else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = slot.label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            } else {
                                Icon(Icons.Filled.PhotoCamera, contentDescription = null, tint = Color.Gray)
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onEdit,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("تعديل البيانات")
                    }
                    OutlinedButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonAlert),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("حذف الملف")
                    }
                }
            }
        }
    }

    if (previewPhoto != null) {
        val (title, bmp) = previewPhoto!!
        AlertDialog(
            onDismissRequest = { previewPhoto = null },
            title = { Text(title, fontWeight = FontWeight.Bold) },
            text = {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            },
            confirmButton = {
                TextButton(onClick = { previewPhoto = null }) { Text("إغلاق") }
            }
        )
    }
}

@Composable
private fun ProfileInfoRow(label: String, value: String, highlight: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (highlight) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = if (highlight) EmeraldDark else MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmployeeEditorDialog(
    initial: AaishaEmployee?,
    nextAutoCode: String = "1001",
    onNotify: (String, Boolean) -> Unit,
    onDismiss: () -> Unit,
    onSave: (AaishaEmployee, Boolean) -> Unit
) {
    val context = LocalContext.current
    val isEdit = initial != null

    var name by remember { mutableStateOf(initial?.name ?: "") }
    val fixedCode = remember(initial?.id, nextAutoCode) {
        initial?.code?.trim()?.takeIf { it.isNotBlank() } ?: nextAutoCode
    }
    var jobTitle by remember { mutableStateOf(initial?.jobTitle ?: "") }
    var department by remember { mutableStateOf(initial?.department ?: "المبيعات") }
    var roleType by remember { mutableStateOf(initial?.roleType?.takeIf { it in AaishaConstants.EMPLOYEE_ROLE_TYPES } ?: AaishaConstants.EMPLOYEE_ROLE_TYPES.first()) }
    var roleExpanded by remember { mutableStateOf(false) }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var nationalId by remember { mutableStateOf(initial?.nationalId ?: "") }
    var hireDate by remember { mutableStateOf(initial?.hireDate ?: "") }

    var baseSalaryText by remember { mutableStateOf(initial?.baseSalary?.toString() ?: "") }
    var workingDaysText by remember { mutableStateOf((initial?.workingDays ?: 30).toString()) }
    var monthDaysText by remember { mutableStateOf((initial?.monthDays ?: 30).toString()) }
    var bonusText by remember { mutableStateOf((initial?.bonus ?: 0.0).toString()) }
    var profitSharePercentText by remember { mutableStateOf((initial?.profitSharePercent ?: 0.0).toString()) }
    var profitShareAmountText by remember { mutableStateOf((initial?.profitShareAmount ?: 0.0).toString()) }
    var penaltiesText by remember { mutableStateOf((initial?.penalties ?: 0.0).toString()) }
    var deductionsText by remember { mutableStateOf((initial?.deductions ?: 0.0).toString()) }
    var advancesText by remember { mutableStateOf((initial?.advances ?: 0.0).toString()) }
    var employeeExpenseText by remember { mutableStateOf((initial?.employeeExpense ?: 0.0).toString()) }
    var payoutStatus by remember { mutableStateOf(initial?.payoutStatus ?: AaishaConstants.PAYOUT_STATUSES.first()) }

    var leaveUnit by remember { mutableStateOf(initial?.leaveUnit ?: AaishaConstants.LEAVE_UNITS.first()) }
    var leaveDurationText by remember { mutableStateOf((initial?.leaveDuration ?: 0).toString()) }
    var leaveNotes by remember { mutableStateOf(initial?.leaveNotes ?: "") }
    var leaveDocPath by remember { mutableStateOf(initial?.leaveRequestDocPath ?: "") }

    var attendanceScore by remember { mutableIntStateOf(initial?.attendanceScore ?: 100) }
    var performanceRating by remember { mutableIntStateOf(initial?.performanceRating ?: 5) }
    var status by remember { mutableStateOf(initial?.status ?: AaishaConstants.EMPLOYEE_STATUSES.first()) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    var docIdFront by remember { mutableStateOf(initial?.docIdFrontPath ?: "") }
    var docIdBack by remember { mutableStateOf(initial?.docIdBackPath ?: "") }
    var docCriminal by remember { mutableStateOf(initial?.docCriminalPath ?: "") }
    var docBirth by remember { mutableStateOf(initial?.docBirthPath ?: "") }
    var docEducation by remember { mutableStateOf(initial?.docEducationPath ?: "") }
    var activePickSlot by remember { mutableStateOf<String?>(null) }

    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val slot = activePickSlot
        activePickSlot = null
        if (uri != null && slot != null) {
            val folderKey = name.trim().ifBlank { fixedCode.ifBlank { "employee_${System.currentTimeMillis()}" } }
            val savedPath = runCatching {
                EmployeeDocumentStorage.savePickedDocument(context, folderKey, slot, uri)
            }.getOrNull() ?: ""
            if (savedPath.isNotBlank()) {
                when (slot) {
                    "id_front" -> docIdFront = savedPath
                    "id_back" -> docIdBack = savedPath
                    "criminal" -> docCriminal = savedPath
                    "birth" -> docBirth = savedPath
                    "education" -> docEducation = savedPath
                }
            }
        }
    }

    val uploadLeaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val folderKey = name.trim().ifBlank { fixedCode.ifBlank { "employee_${System.currentTimeMillis()}" } }
            runCatching {
                EmployeeDocumentStorage.savePickedDocument(context, folderKey, "leave_request", uri)
            }.onSuccess { savedPath ->
                leaveDocPath = savedPath
                onNotify("تم رفع ملف طلب الإجازة وحفظه بملف الموظف", false)
            }.onFailure {
                onNotify("تعذر حفظ طلب الإجازة", true)
            }
        }
    }

    val downloadLeaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { destUri ->
        if (destUri != null) {
            val previewEmp = AaishaEmployee(
                name = name.trim(),
                code = fixedCode,
                jobTitle = jobTitle.trim(),
                department = department.trim(),
                workingDays = workingDaysText.trim().toIntOrNull() ?: 30,
                monthDays = monthDaysText.trim().toIntOrNull() ?: 30,
                leaveUnit = leaveUnit,
                leaveDuration = leaveDurationText.trim().toIntOrNull() ?: 0,
                leaveNotes = leaveNotes.trim()
            )
            val ok = if (leaveDocPath.isNotBlank()) {
                EmployeeDocumentStorage.copyFileToDestinationUri(context, leaveDocPath, destUri)
            } else {
                EmployeeDocumentStorage.writeTextToUri(context, buildLeaveRequestDocumentText(previewEmp), destUri)
            }
            onNotify(if (ok) "تم تحميل نموذج طلب الإجازة بنجاح" else "تعذر حفظ الملف", !ok)
        }
    }

    // Live Salary & Working-Days Preview
    val baseVal = baseSalaryText.trim().toDoubleOrNull() ?: 0.0
    val workDaysVal = (workingDaysText.trim().toIntOrNull() ?: 30).coerceAtLeast(0)
    val monthDaysVal = (monthDaysText.trim().toIntOrNull() ?: 30).coerceAtLeast(1)
    val bonusVal = bonusText.trim().toDoubleOrNull() ?: 0.0
    val profitPctVal = profitSharePercentText.trim().toDoubleOrNull() ?: 0.0
    val profitAmtVal = profitShareAmountText.trim().toDoubleOrNull() ?: 0.0
    val penaltiesVal = penaltiesText.trim().toDoubleOrNull() ?: 0.0
    val deductionsVal = deductionsText.trim().toDoubleOrNull() ?: 0.0
    val advancesVal = advancesText.trim().toDoubleOrNull() ?: 0.0
    val expenseVal = employeeExpenseText.trim().toDoubleOrNull() ?: 0.0
    val previewEarnedBase = (baseVal / monthDaysVal.toDouble()) * workDaysVal.coerceIn(0, monthDaysVal).toDouble()
    val previewNetSalary = (previewEarnedBase + bonusVal + profitAmtVal - penaltiesVal - deductionsVal - advancesVal - expenseVal)
        .coerceAtLeast(0.0)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
                .widthIn(max = 580.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEdit) "تعديل ملف الموظف والمستحقات" else "إضافة موظف وملف تعيين جديد",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "إغلاق") }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم الموظف الكامل (يُسمى به ملف الحفظ) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("employee_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fixedCode,
                        onValueChange = {},
                        readOnly = true,
                        enabled = false,
                        label = { Text("الكود التلقائي (ثابت)") },
                        trailingIcon = { Icon(Icons.Filled.Lock, contentDescription = "الكود مغلق للتعديل") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("employee_locked_code_input")
                    )
                    OutlinedTextField(value = jobTitle, onValueChange = { jobTitle = it }, label = { Text("المسمى الوظيفي") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = department, onValueChange = { department = it }, label = { Text("القسم") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("الهاتف") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                ExposedDropdownMenuBox(
                    expanded = roleExpanded,
                    onExpandedChange = { roleExpanded = it }
                ) {
                    OutlinedTextField(
                        value = roleType,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("الصفة في النظام (بائع / موظف) *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = roleExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                            .testTag("employee_role_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = roleExpanded,
                        onDismissRequest = { roleExpanded = false }
                    ) {
                        AaishaConstants.EMPLOYEE_ROLE_TYPES.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (option == "بائع") "بائع (يُربط تلقائياً بالتطبيق الفرعي)" else "موظف (إدارة وحضور ورواتب)"
                                    )
                                },
                                onClick = {
                                    roleType = option
                                    roleExpanded = false
                                }
                            )
                        }
                    }
                }
                if (roleType == "بائع") {
                    Surface(
                        color = RoyalBlue.copy(alpha = 0.09f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "سيتم ربط هذا البائع تلقائياً في صفحة التطبيق الفرعي بكامل تفاصيله (الكود، الهاتف، المسمى الوظيفي، والراتب).",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoyalBlue,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nationalId,
                        onValueChange = { nationalId = it },
                        label = { Text("الرقم القومي") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(value = hireDate, onValueChange = { hireDate = it }, label = { Text("تاريخ التعيين") }, singleLine = true, modifier = Modifier.weight(1f))
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                Text("الرواتب وأيام العمل والجزاءات والسلف:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = RoyalBlue)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = baseSalaryText,
                        onValueChange = { baseSalaryText = it },
                        label = { Text("الراتب الشهري") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = workingDaysText,
                        onValueChange = { workingDaysText = it },
                        label = { Text("أيام العمل") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.8f).testTag("employee_working_days_input")
                    )
                    OutlinedTextField(
                        value = monthDaysText,
                        onValueChange = { monthDaysText = it },
                        label = { Text("أيام الشهر") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bonusText,
                        onValueChange = { bonusText = it },
                        label = { Text("حوافز") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = profitSharePercentText,
                        onValueChange = {
                            profitSharePercentText = it
                            val pct = it.toDoubleOrNull() ?: 0.0
                            if (pct > 0.0 && baseVal > 0.0) {
                                profitShareAmountText = ((baseVal * pct) / 100.0).toString()
                            }
                        },
                        label = { Text("نسبة الربح %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = profitShareAmountText,
                        onValueChange = { profitShareAmountText = it },
                        label = { Text("قيمة الربح") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = penaltiesText,
                        onValueChange = { penaltiesText = it },
                        label = { Text("الجزاءات") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("employee_penalties_input")
                    )
                    OutlinedTextField(
                        value = deductionsText,
                        onValueChange = { deductionsText = it },
                        label = { Text("الخصومات") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = advancesText,
                        onValueChange = { advancesText = it },
                        label = { Text("السلف") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("employee_advances_input")
                    )
                    OutlinedTextField(
                        value = employeeExpenseText,
                        onValueChange = { employeeExpenseText = it },
                        label = { Text("مصروف الموظف") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Surface(
                    color = EmeraldDark.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(10.dp)) {
                        Text(
                            text = "حساب أيام العمل التلقائي: ${formatMoney(previewEarnedBase)} ($workDaysVal/$monthDaysVal يوم)",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            text = "صافي الراتب بعد الخصم والسلف: ${formatMoney(previewNetSalary)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = EmeraldDark
                        )
                    }
                }

                Text("حالة القبض:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AaishaConstants.PAYOUT_STATUSES.forEach { ps ->
                        FilterChip(
                            selected = payoutStatus == ps,
                            onClick = { payoutStatus = ps },
                            label = { Text(ps) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Leaves & Leave Request Upload/Download
                HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                Text("الإجازات وطلب الإجازة (بالأيام أو الشهور):", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = RoyalBlue)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = leaveDurationText,
                        onValueChange = { leaveDurationText = it },
                        label = { Text("مدة الإجازة") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    AaishaConstants.LEAVE_UNITS.forEach { u ->
                        FilterChip(
                            selected = leaveUnit == u,
                            onClick = { leaveUnit = u },
                            label = { Text(u) }
                        )
                    }
                }
                OutlinedTextField(
                    value = leaveNotes,
                    onValueChange = { leaveNotes = it },
                    label = { Text("ملاحظات / سبب الإجازة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { uploadLeaveLauncher.launch(arrayOf("application/pdf", "image/*", "*/*")) },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("upload_leave_request_button")
                    ) {
                        Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (leaveDocPath.isNotBlank()) "تحديث طلب الإجازة" else "رفع طلب إجازة")
                    }
                    OutlinedButton(
                        onClick = { downloadLeaveLauncher.launch("leave_request_${name.ifBlank { "emp" }}.txt") },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("editor_download_leave_button")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تحميل طلب إجازة")
                    }
                }

                // Smart Rating & Attendance Controls
                Text("الالتزام والانضباط: $attendanceScore%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Slider(
                    value = attendanceScore.toFloat(),
                    onValueChange = { attendanceScore = it.roundToInt().coerceIn(0, 100) },
                    valueRange = 0f..100f
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("التقييم الذكي:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    (1..5).forEach { star ->
                        IconButton(onClick = { performanceRating = star }, modifier = Modifier.size(36.dp)) {
                            Icon(
                                Icons.Filled.Star,
                                contentDescription = "$star نجوم",
                                tint = if (star <= performanceRating) AmberGold else Color.Gray.copy(alpha = 0.4f)
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AaishaConstants.EMPLOYEE_STATUSES.forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                    }
                }

                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("ملاحظات ومهارات الموظف") }, modifier = Modifier.fillMaxWidth())

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("رفع صور ملف التعيين (5 مستندات باسم الموظف):", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                val slots = listOf(
                    Triple("id_front", "1. صورة البطاقة (وجه)", docIdFront),
                    Triple("id_back", "2. صورة البطاقة (ظهر)", docIdBack),
                    Triple("criminal", "3. فيش جنائي", docCriminal),
                    Triple("birth", "4. شهادة الميلاد", docBirth),
                    Triple("education", "5. شهادة تعليم", docEducation)
                )

                slots.forEach { (slotKey, label, path) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            if (path.isNotBlank()) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldDark, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(
                                onClick = {
                                    activePickSlot = slotKey
                                    pickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.testTag("pick_doc_$slotKey")
                            ) {
                                Text(if (path.isNotBlank()) "تغيير" else "رفع صورة", style = MaterialTheme.typography.labelSmall)
                            }
                            if (path.isNotBlank()) {
                                IconButton(onClick = {
                                    EmployeeDocumentStorage.deleteDocumentFile(path)
                                    when (slotKey) {
                                        "id_front" -> docIdFront = ""
                                        "id_back" -> docIdBack = ""
                                        "criminal" -> docCriminal = ""
                                        "birth" -> docBirth = ""
                                        "education" -> docEducation = ""
                                    }
                                }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "حذف الصورة", tint = CrimsonAlert)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = {
                        val emp = (initial ?: AaishaEmployee()).copy(
                            code = fixedCode,
                            name = name.trim(),
                            jobTitle = jobTitle.trim(),
                            department = department.trim(),
                            roleType = roleType,
                            phone = phone.trim(),
                            nationalId = nationalId.trim(),
                            hireDate = hireDate.trim(),
                            baseSalary = baseVal,
                            bonus = bonusVal,
                            deductions = deductionsVal,
                            penalties = penaltiesVal,
                            advances = advancesVal,
                            profitSharePercent = profitPctVal,
                            profitShareAmount = profitAmtVal,
                            employeeExpense = expenseVal,
                            workingDays = workDaysVal,
                            monthDays = monthDaysVal,
                            leaveUnit = leaveUnit,
                            leaveDuration = leaveDurationText.trim().toIntOrNull() ?: 0,
                            leaveNotes = leaveNotes.trim(),
                            leaveRequestDocPath = leaveDocPath,
                            payoutStatus = payoutStatus,
                            attendanceScore = attendanceScore,
                            performanceRating = performanceRating,
                            status = status,
                            notes = notes.trim(),
                            docIdFrontPath = docIdFront,
                            docIdBackPath = docIdBack,
                            docCriminalPath = docCriminal,
                            docBirthPath = docBirth,
                            docEducationPath = docEducation
                        )
                        onSave(emp, isEdit)
                    },
                    enabled = name.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_employee_button")
                ) {
                    Text(if (isEdit) "تحديث ملف الموظف" else "حفظ الموظف وملف التعيين", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
