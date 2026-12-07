package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.CompanyEmblemStyles
import com.example.data.local.CompanyProfileSettings
import com.example.data.local.EmployeeDocumentStorage
import com.example.ui.components.CompanyPrintHelper
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalBlue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompanySettingsTab(
    companyProfile: CompanyProfileSettings,
    onSaveCompanyProfile: (CompanyProfileSettings) -> Unit,
    onNotify: (String, Boolean) -> Unit
) {
    val context = LocalContext.current

    var companyName by remember(companyProfile.companyName) { mutableStateOf(companyProfile.companyName) }
    var address by remember(companyProfile.address) { mutableStateOf(companyProfile.address) }
    var phone1 by remember(companyProfile.phone1) { mutableStateOf(companyProfile.phone1) }
    var phone2 by remember(companyProfile.phone2) { mutableStateOf(companyProfile.phone2) }
    var email by remember(companyProfile.email) { mutableStateOf(companyProfile.email) }
    var invoiceFooterNotes by remember(companyProfile.invoiceFooterNotes) { mutableStateOf(companyProfile.invoiceFooterNotes) }
    var activity by remember(companyProfile.activity) { mutableStateOf(companyProfile.activity) }
    var commercialRegister by remember(companyProfile.commercialRegister) { mutableStateOf(companyProfile.commercialRegister) }
    var taxCard by remember(companyProfile.taxCard) { mutableStateOf(companyProfile.taxCard) }
    var logoPath by remember(companyProfile.logoPath) { mutableStateOf(companyProfile.logoPath) }
    var emblemPath by remember(companyProfile.emblemPath) { mutableStateOf(companyProfile.emblemPath) }
    var emblemShapeStyle by remember(companyProfile.emblemShapeStyle) { mutableStateOf(companyProfile.emblemShapeStyle) }

    var showNameInPrint by remember(companyProfile.showCompanyNameInPrint) { mutableStateOf(companyProfile.showCompanyNameInPrint) }
    var showAddressInPrint by remember(companyProfile.showAddressInPrint) { mutableStateOf(companyProfile.showAddressInPrint) }
    var showPhone1InPrint by remember(companyProfile.showPhone1InPrint) { mutableStateOf(companyProfile.showPhone1InPrint) }
    var showPhone2InPrint by remember(companyProfile.showPhone2InPrint) { mutableStateOf(companyProfile.showPhone2InPrint) }
    var showEmailInPrint by remember(companyProfile.showEmailInPrint) { mutableStateOf(companyProfile.showEmailInPrint) }
    var showFooterInPrint by remember(companyProfile.showFooterNotesInPrint) { mutableStateOf(companyProfile.showFooterNotesInPrint) }
    var showActivityInPrint by remember(companyProfile.showActivityInPrint) { mutableStateOf(companyProfile.showActivityInPrint) }
    var showCommRegInPrint by remember(companyProfile.showCommercialRegisterInPrint) { mutableStateOf(companyProfile.showCommercialRegisterInPrint) }
    var showTaxCardInPrint by remember(companyProfile.showTaxCardInPrint) { mutableStateOf(companyProfile.showTaxCardInPrint) }
    var showLogoInPrint by remember(companyProfile.showLogoInPrint) { mutableStateOf(companyProfile.showLogoInPrint) }
    var showEmblemInPrint by remember(companyProfile.showEmblemInPrint) { mutableStateOf(companyProfile.showEmblemInPrint) }

    var emblemDropdownExpanded by remember { mutableStateOf(false) }

    fun buildCurrentProfile() = CompanyProfileSettings(
        companyName = companyName.trim(),
        address = address.trim(),
        phone1 = phone1.trim(),
        phone2 = phone2.trim(),
        email = email.trim(),
        invoiceFooterNotes = invoiceFooterNotes.trim(),
        activity = activity.trim(),
        commercialRegister = commercialRegister.trim(),
        taxCard = taxCard.trim(),
        logoPath = logoPath,
        emblemPath = emblemPath,
        emblemShapeStyle = emblemShapeStyle,
        showCompanyNameInPrint = showNameInPrint,
        showAddressInPrint = showAddressInPrint,
        showPhone1InPrint = showPhone1InPrint,
        showPhone2InPrint = showPhone2InPrint,
        showEmailInPrint = showEmailInPrint,
        showFooterNotesInPrint = showFooterInPrint,
        showActivityInPrint = showActivityInPrint,
        showCommercialRegisterInPrint = showCommRegInPrint,
        showTaxCardInPrint = showTaxCardInPrint,
        showLogoInPrint = showLogoInPrint,
        showEmblemInPrint = showEmblemInPrint
    )

    val pickLogoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                EmployeeDocumentStorage.savePickedDocument(context, "company_branding", "logo", uri)
            }.onSuccess { saved ->
                logoPath = saved
                onNotify("تم رفع صورة اللوجو بنجاح", false)
            }.onFailure {
                onNotify("تعذر حفظ صورة اللوجو", true)
            }
        }
    }

    val downloadLogoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/jpeg")
    ) { destUri ->
        if (destUri != null) {
            val ok = EmployeeDocumentStorage.copyFileToDestinationUri(context, logoPath, destUri)
            onNotify(if (ok) "تم تحميل صورة اللوجو بنجاح" else "لم يتم رفع لوجو بعد", !ok)
        }
    }

    val pickEmblemLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                EmployeeDocumentStorage.savePickedDocument(context, "company_branding", "emblem", uri)
            }.onSuccess { saved ->
                emblemPath = saved
                onNotify("تم رفع شعار الشركة بنجاح", false)
            }.onFailure {
                onNotify("تعذر حفظ شعار الشركة", true)
            }
        }
    }

    val downloadEmblemLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/jpeg")
    ) { destUri ->
        if (destUri != null) {
            val ok = EmployeeDocumentStorage.copyFileToDestinationUri(context, emblemPath, destUri)
            onNotify(if (ok) "تم تحميل شعار الشركة بنجاح" else "لم يتم رفع شعار بعد", !ok)
        }
    }

    val logoBitmap = remember(logoPath) { EmployeeDocumentStorage.loadScaledBitmap(logoPath, 320) }
    val emblemBitmap = remember(emblemPath) { EmployeeDocumentStorage.loadScaledBitmap(emblemPath, 320) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. FIRST BUTTON AT THE TOP OF SETTINGS
        item {
            Button(
                onClick = { onSaveCompanyProfile(buildCurrentProfile()) },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("company_save_top_button")
            ) {
                Icon(Icons.Filled.Save, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("حفظ بيانات الشركة", fontWeight = FontWeight.ExtraBold)
            }
        }

        // 2. Company Details Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Business, contentDescription = null, tint = RoyalBlue)
                        Spacer(Modifier.width(8.dp))
                        Text("إعدادات وبيانات الشركة الأساسية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    OutlinedTextField(
                        value = companyName,
                        onValueChange = { companyName = it },
                        label = { Text("اسم الشركة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("company_name_input")
                    )

                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("العنوان") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("company_address_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = phone1,
                            onValueChange = { phone1 = it },
                            label = { Text("هاتف 1") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("company_phone1_input")
                        )
                        OutlinedTextField(
                            value = phone2,
                            onValueChange = { phone2 = it },
                            label = { Text("هاتف 2") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("company_phone2_input")
                        )
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("الإيميل") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("company_email_input")
                    )

                    OutlinedTextField(
                        value = activity,
                        onValueChange = { activity = it },
                        label = { Text("نشاط الشركة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("company_activity_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = commercialRegister,
                            onValueChange = { commercialRegister = it },
                            label = { Text("السجل التجاري") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("company_commercial_register_input")
                        )
                        OutlinedTextField(
                            value = taxCard,
                            onValueChange = { taxCard = it },
                            label = { Text("بطاقة ضريبية") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("company_tax_card_input")
                        )
                    }

                    OutlinedTextField(
                        value = invoiceFooterNotes,
                        onValueChange = { invoiceFooterNotes = it },
                        label = { Text("ملحوظات تكتب أسفل الفاتورة") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("company_footer_notes_input")
                    )
                }
            }
        }

        // 3. Logo & Company Emblem Upload/Download + Shape/Size Dropdown
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Image, contentDescription = null, tint = RoyalBlue)
                        Spacer(Modifier.width(8.dp))
                        Text("اللوجو وشعار الشركة (رفع وتحميل ومقاسات)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    // Logo section
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(1.dp, RoyalBlue.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (logoBitmap != null) {
                                Image(
                                    bitmap = logoBitmap.asImageBitmap(),
                                    contentDescription = "صورة اللوجو",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text("لوجو", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("صورة اللوجو", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = {
                                        pickLogoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("company_upload_logo_button")
                                ) {
                                    Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("رفع")
                                }
                                OutlinedButton(
                                    onClick = { downloadLogoLauncher.launch("company_logo.jpg") },
                                    enabled = logoPath.isNotBlank(),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("company_download_logo_button")
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("تحميل")
                                }
                            }
                        }
                    }

                    HorizontalDivider()

                    // Emblem shape/size dropdown
                    ExposedDropdownMenuBox(
                        expanded = emblemDropdownExpanded,
                        onExpandedChange = { emblemDropdownExpanded = !emblemDropdownExpanded }
                    ) {
                        OutlinedTextField(
                            value = emblemShapeStyle,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("مقاس وشكل شعار الشركة") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = emblemDropdownExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("company_emblem_style_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = emblemDropdownExpanded,
                            onDismissRequest = { emblemDropdownExpanded = false }
                        ) {
                            CompanyEmblemStyles.ALL.forEach { style ->
                                DropdownMenuItem(
                                    text = { Text(style) },
                                    onClick = {
                                        emblemShapeStyle = style
                                        emblemDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Emblem upload/download + live styled preview
                    val emblemModifier = when (emblemShapeStyle) {
                        CompanyEmblemStyles.CIRCLE_SMALL -> Modifier.size(48.dp).clip(CircleShape)
                        CompanyEmblemStyles.CIRCLE_LARGE -> Modifier.size(84.dp).clip(CircleShape)
                        CompanyEmblemStyles.SQUARE_SHARP -> Modifier.size(64.dp).clip(RectangleShape)
                        CompanyEmblemStyles.SQUARE_ROUNDED -> Modifier.size(72.dp).clip(RoundedCornerShape(14.dp))
                        CompanyEmblemStyles.WIDE_RECT -> Modifier.width(140.dp).height(56.dp).clip(RoundedCornerShape(10.dp))
                        else -> Modifier.size(56.dp).clip(CircleShape)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = emblemModifier
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(1.dp, EmeraldDark.copy(alpha = 0.4f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (emblemBitmap != null) {
                                Image(
                                    bitmap = emblemBitmap.asImageBitmap(),
                                    contentDescription = "شعار الشركة",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text("شعار", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("شعار الشركة", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = {
                                        pickEmblemLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("company_upload_emblem_button")
                                ) {
                                    Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("رفع")
                                }
                                OutlinedButton(
                                    onClick = { downloadEmblemLauncher.launch("company_emblem.jpg") },
                                    enabled = emblemPath.isNotBlank(),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("company_download_emblem_button")
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("تحميل")
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Print Visibility Options + Live Preview & Print Action
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Print, contentDescription = null, tint = EmeraldDark)
                        Spacer(Modifier.width(8.dp))
                        Text("خيارات ما يظهر بالطباعة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    PrintToggleRow("إظهار اسم الشركة", showNameInPrint) { showNameInPrint = it }
                    PrintToggleRow("إظهار نشاط الشركة", showActivityInPrint) { showActivityInPrint = it }
                    PrintToggleRow("إظهار العنوان", showAddressInPrint) { showAddressInPrint = it }
                    PrintToggleRow("إظهار هاتف 1", showPhone1InPrint) { showPhone1InPrint = it }
                    PrintToggleRow("إظهار هاتف 2", showPhone2InPrint) { showPhone2InPrint = it }
                    PrintToggleRow("إظهار الإيميل", showEmailInPrint) { showEmailInPrint = it }
                    PrintToggleRow("إظهار السجل التجاري", showCommRegInPrint) { showCommRegInPrint = it }
                    PrintToggleRow("إظهار البطاقة الضريبية", showTaxCardInPrint) { showTaxCardInPrint = it }
                    PrintToggleRow("إظهار صورة اللوجو", showLogoInPrint) { showLogoInPrint = it }
                    PrintToggleRow("إظهار شعار الشركة", showEmblemInPrint) { showEmblemInPrint = it }
                    PrintToggleRow("إظهار ملحوظات أسفل الفاتورة", showFooterInPrint) { showFooterInPrint = it }

                    Spacer(Modifier.height(6.dp))

                    // Live invoice preview box
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("معاينة ما سيظهر بالطباعة:", style = MaterialTheme.typography.labelMedium, color = RoyalBlue, fontWeight = FontWeight.Bold)
                            if (showNameInPrint && companyName.isNotBlank()) Text(companyName, fontWeight = FontWeight.ExtraBold)
                            if (showActivityInPrint && activity.isNotBlank()) Text(activity, style = MaterialTheme.typography.bodySmall)
                            if (showAddressInPrint && address.isNotBlank()) Text("العنوان: $address", style = MaterialTheme.typography.bodySmall)
                            val phonesPreview = buildList {
                                if (showPhone1InPrint && phone1.isNotBlank()) add(phone1)
                                if (showPhone2InPrint && phone2.isNotBlank()) add(phone2)
                            }.joinToString(" | ")
                            if (phonesPreview.isNotBlank()) Text("هاتف: $phonesPreview", style = MaterialTheme.typography.bodySmall)
                            if (showEmailInPrint && email.isNotBlank()) Text("الإيميل: $email", style = MaterialTheme.typography.bodySmall)
                            val regPreview = buildList {
                                if (showCommRegInPrint && commercialRegister.isNotBlank()) add("س.ت: $commercialRegister")
                                if (showTaxCardInPrint && taxCard.isNotBlank()) add("ب.ض: $taxCard")
                            }.joinToString(" • ")
                            if (regPreview.isNotBlank()) Text(regPreview, style = MaterialTheme.typography.labelSmall)
                            if (showFooterInPrint && invoiceFooterNotes.isNotBlank()) {
                                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                                Text(invoiceFooterNotes, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val current = buildCurrentProfile()
                                onSaveCompanyProfile(current)
                                CompanyPrintHelper.printCompanyTestReceipt(context, current)
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("company_print_preview_button")
                        ) {
                            Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("طباعة تجريبية")
                        }
                        Button(
                            onClick = { onSaveCompanyProfile(buildCurrentProfile()) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("company_save_bottom_button")
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("حفظ")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrintToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
