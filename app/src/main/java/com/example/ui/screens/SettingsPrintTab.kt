package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CompanyProfileSettings
import com.example.data.local.PrinterConfigSettings
import com.example.data.model.AaishaConstants
import com.example.data.model.AaishaProduct
import com.example.ui.components.AaishaInvoicePreviewDialog
import com.example.ui.components.CompanyPrintHelper
import com.example.ui.components.InvoicePrintData
import com.example.ui.theme.AmberGold
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalBlue
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val DigitalNightBg = Color(0xFF0B1220)
private val DigitalPanelBg = Color(0xFF151F32)
private val DigitalCardBorder = Color(0xFF283548)
private val DigitalCyan = Color(0xFF06B6D4)
private val DigitalCyanSoft = Color(0xFF22D3EE)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsPrintTab(
    printerConfig: PrinterConfigSettings,
    companyProfile: CompanyProfileSettings,
    products: List<AaishaProduct> = emptyList(),
    onSavePrinterConfig: (PrinterConfigSettings) -> Unit,
    onResetPrinterConfig: () -> Unit,
    onNotify: (String, Boolean) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current

    var printType by remember(printerConfig.printType) { mutableStateOf(printerConfig.printType) }
    var connectionMode by remember(printerConfig.connectionMode) { mutableStateOf(printerConfig.connectionMode) }
    var printerDeviceName by remember(printerConfig.printerDeviceName) { mutableStateOf(printerConfig.printerDeviceName) }
    var qualityScale by remember(printerConfig.qualityScale) { mutableFloatStateOf(printerConfig.qualityScale) }
    var printWidthPx by remember(printerConfig.printWidthPx) { mutableIntStateOf(printerConfig.printWidthPx) }
    var fontSizePt by remember(printerConfig.fontSizePt) { mutableIntStateOf(printerConfig.fontSizePt) }
    var copiesCount by remember(printerConfig.copiesCount) { mutableIntStateOf(printerConfig.copiesCount) }
    var templateNumber by remember(printerConfig.templateNumber) { mutableIntStateOf(printerConfig.templateNumber) }
    var aiStyleName by remember(printerConfig.aiStyleName) { mutableStateOf(printerConfig.aiStyleName) }

    var showSamplePreviewDialog by remember { mutableStateOf(false) }

    // Paper barcode label printing state
    var barcodeSearch by remember { mutableStateOf("") }
    var selectedLabelFormat by remember { mutableStateOf(AaishaConstants.PRINT_BARCODE_FORMATS.first()) }
    var labelFormatExpanded by remember { mutableStateOf(false) }
    var selectedProductIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var barcodeCopiesPerItem by remember { mutableIntStateOf(1) }

    fun currentConfig() = PrinterConfigSettings(
        printType = printType,
        connectionMode = connectionMode,
        printerDeviceName = printerDeviceName.trim(),
        qualityScale = qualityScale,
        printWidthPx = printWidthPx,
        fontSizePt = fontSizePt,
        copiesCount = copiesCount,
        templateNumber = templateNumber,
        aiStyleName = aiStyleName
    )

    fun updateAndAutoSave(transform: () -> Unit) {
        transform()
        onSavePrinterConfig(currentConfig())
    }

    val qualityChoices = remember { listOf(1.0f, 1.1f, 1.2f, 1.3f, 1.4f, 2.0f) }
    val templatesMeta = remember {
        listOf(
            Triple(1, "النموذج 1: الحديث الذكي", "تصميم عصري متدرج مع جدول أنيق وملخص مدفوع/متبقي"),
            Triple(2, "النموذج 2: التنفيذي الكلاسيكي", "تخطيط رسمي واضح يناسب الفواتير الضريبية و A4"),
            Triple(3, "النموذج 3: الحراري المضغوط", "مكثف ومضبوط للرول الحراري السريع 58/80mm")
        )
    }
    val aiStyles = remember {
        listOf("العصري الذكي", "أزرق تنفيذي", "زمردي فاخر", "بسيط حراري")
    }

    val filteredBarcodeProducts = remember(products, barcodeSearch) {
        val q = barcodeSearch.trim()
        if (q.isEmpty()) products.take(12)
        else products.filter { it.matchesCodeOrName(q) }.take(20)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Digital Printer Control Studio (Dark Sleek UI with Auto-Save)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = DigitalNightBg),
                border = BorderStroke(1.dp, DigitalCardBorder)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Print, contentDescription = null, tint = DigitalCyanSoft)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "إعدادات الطابعة الذكية (حفظ تلقائي)",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "$printType • $connectionMode",
                                    color = Color(0xFF94A3B8),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        IconButton(
                            onClick = { onResetPrinterConfig() },
                            modifier = Modifier.testTag("printer_top_reset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.RestartAlt,
                                contentDescription = "إعادة ضبط الطابعة",
                                tint = DigitalCyanSoft
                            )
                        }
                    }

                    // Glowing Cyan Summary Pill
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = DigitalCyan.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, DigitalCyan.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "×$qualityScale جودة | $printWidthPx عرض | $fontSizePt خط | $copiesCount نسخ | $templateNumber نموذج",
                            color = DigitalCyanSoft,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }

                    // Quality Pills
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("درجة الوضوح", color = Color(0xFFCBD5E1), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            qualityChoices.forEach { q ->
                                val selected = qualityScale == q
                                DigitalOptionPill(
                                    text = "×$q",
                                    selected = selected,
                                    onClick = { updateAndAutoSave { qualityScale = q } }
                                )
                            }
                        }
                    }

                    // Width Pills
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("عرض الطباعة (px)", color = Color(0xFFCBD5E1), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AaishaConstants.PRINT_WIDTH_OPTIONS.forEach { w ->
                                DigitalOptionPill(
                                    text = "$w",
                                    selected = printWidthPx == w,
                                    onClick = { updateAndAutoSave { printWidthPx = w } }
                                )
                            }
                        }
                    }

                    // Font Size Pills + Live Preview
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("حجم الخط (pt)", color = Color(0xFFCBD5E1), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AaishaConstants.PRINT_FONT_OPTIONS.forEach { f ->
                                DigitalOptionPill(
                                    text = "$f",
                                    selected = fontSizePt == f,
                                    onClick = { updateAndAutoSave { fontSizePt = f } }
                                )
                            }
                        }
                        Surface(
                            color = DigitalPanelBg,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, DigitalCyan.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(10.dp)) {
                                Text(
                                    text = "معاينة: الفاتورة - ١٢٣٤",
                                    fontSize = fontSizePt.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "${companyProfile.companyName.ifBlank { "عائشة سوفت" }} • إجمالي 1,250.00 ج.م",
                                    fontSize = (fontSizePt - 2).coerceAtLeast(9).sp,
                                    color = DigitalCyanSoft
                                )
                            }
                        }
                    }

                    // Copies Count
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("عدد نسخ الطباعة", color = Color(0xFFCBD5E1), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            AaishaConstants.PRINT_COPIES_OPTIONS.forEach { c ->
                                DigitalOptionPill(
                                    text = "$c نسخ",
                                    selected = copiesCount == c,
                                    onClick = { updateAndAutoSave { copiesCount = c } },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Paper Type & Connection
                    HorizontalDivider(color = DigitalCardBorder)
                    Text("نوع الورق وتوصيل الطابعة", color = Color(0xFFCBD5E1), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AaishaConstants.PRINT_TYPES.forEach { pt ->
                            DigitalOptionPill(
                                text = pt,
                                selected = printType == pt,
                                onClick = {
                                    updateAndAutoSave {
                                        printType = pt
                                        if (pt.contains("58")) printWidthPx = 470
                                        else if (pt.contains("80")) printWidthPx = 500
                                        else if (pt.contains("A4")) printWidthPx = 575
                                    }
                                }
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AaishaConstants.PRINT_CONNECTIONS.forEach { conn ->
                            FilterChip(
                                selected = connectionMode == conn,
                                onClick = { updateAndAutoSave { connectionMode = conn } },
                                leadingIcon = {
                                    Icon(Icons.Filled.Bluetooth, contentDescription = null, modifier = Modifier.size(16.dp), tint = DigitalCyanSoft)
                                },
                                label = {
                                    Text(
                                        text = conn,
                                        color = if (connectionMode == conn) Color.White else Color(0xFFCBD5E1)
                                    )
                                },
                                modifier = Modifier.testTag("print_conn_chip_$conn")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = printerDeviceName,
                        onValueChange = {
                            printerDeviceName = it
                            onSavePrinterConfig(currentConfig())
                        },
                        label = { Text("اسم الطابعة / عنوان Bluetooth أو IP", color = Color(0xFF94A3B8)) },
                        placeholder = { Text("مثال: XPrinter-80 / 192.168.1.50") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("printer_device_name_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                onSavePrinterConfig(currentConfig())
                                showSamplePreviewDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DigitalCyan, contentColor = DigitalNightBg),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("test_printer_config_button")
                        ) {
                            Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("معاينة وطباعة", fontWeight = FontWeight.ExtraBold)
                        }
                        OutlinedButton(
                            onClick = { onResetPrinterConfig() },
                            border = BorderStroke(1.dp, DigitalCyan.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("reset_printer_config_button")
                        ) {
                            Icon(Icons.Filled.RestartAlt, contentDescription = null, tint = DigitalCyanSoft, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("استعادة الإعدادات الافتراضية", color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // 3 Modern AI Templates Selection
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = AmberGold)
                        Spacer(Modifier.width(8.dp))
                        Text("نماذج الفواتير الذكية الاحترافية (AI)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    templatesMeta.forEach { (num, title, desc) ->
                        val selected = templateNumber == num
                        Surface(
                            onClick = { updateAndAutoSave { templateNumber = num } },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) RoyalBlue.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) RoyalBlue else Color.Transparent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("print_template_card_$num")
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(title, fontWeight = FontWeight.Bold, color = if (selected) RoyalBlue else MaterialTheme.colorScheme.onSurface)
                                Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    HorizontalDivider()

                    Text("تخصيص النمط الذكي:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        aiStyles.forEachIndexed { idx, styleName ->
                            FilterChip(
                                selected = aiStyleName == styleName,
                                onClick = {
                                    updateAndAutoSave {
                                        aiStyleName = styleName
                                        templateNumber = when (idx) {
                                            1 -> 2
                                            2, 3 -> 3
                                            else -> 1
                                        }
                                    }
                                },
                                label = { Text(styleName) }
                            )
                        }
                    }
                }
            }
        }

        // Paper Barcode Label Printing Section (Modern Automatic Studio)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.35f))
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(listOf(RoyalBlue, Color(0xFF0F766E))),
                                RoundedCornerShape(14.dp)
                            )
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.QrCode2, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "طباعة الباركود الورقية التلقائية",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "توليد باركود Code-128 تلقائي للأصناف وطباعته بـ 4 أشكال احترافية",
                                color = Color.White.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }

                    // Format Dropdown
                    ExposedDropdownMenuBox(
                        expanded = labelFormatExpanded,
                        onExpandedChange = { labelFormatExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = selectedLabelFormat,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("شكل ملصق الباركود الورقي") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = labelFormatExpanded) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                                .testTag("barcode_label_format_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = labelFormatExpanded,
                            onDismissRequest = { labelFormatExpanded = false }
                        ) {
                            AaishaConstants.PRINT_BARCODE_FORMATS.forEach { fmt ->
                                DropdownMenuItem(
                                    text = { Text(fmt, fontWeight = FontWeight.SemiBold) },
                                    onClick = {
                                        selectedLabelFormat = fmt
                                        labelFormatExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Copies per product stepper + Quick Search
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("عدد الملصقات لكل صنف:", fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (barcodeCopiesPerItem > 1) barcodeCopiesPerItem-- },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = "إنقاص الملصقات")
                            }
                            Text(
                                text = "$barcodeCopiesPerItem",
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            IconButton(
                                onClick = { if (barcodeCopiesPerItem < 20) barcodeCopiesPerItem++ },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "زيادة الملصقات")
                            }
                        }
                    }

                    OutlinedTextField(
                        value = barcodeSearch,
                        onValueChange = { barcodeSearch = it },
                        label = { Text("ابحث بالاسم أو الباركود لاختيار الأصناف") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("barcode_product_search_input")
                    )

                    if (filteredBarcodeProducts.isEmpty()) {
                        Text(
                            text = "لا توجد أصناف مطابقة للطباعة حالياً.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            filteredBarcodeProducts.forEach { prod ->
                                val isChecked = prod.id in selectedProductIds
                                Surface(
                                    onClick = {
                                        selectedProductIds = if (isChecked) {
                                            selectedProductIds - prod.id
                                        } else {
                                            selectedProductIds + prod.id
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isChecked) EmeraldDark.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = isChecked,
                                            onCheckedChange = { checked ->
                                                selectedProductIds = if (checked) {
                                                    selectedProductIds + prod.id
                                                } else {
                                                    selectedProductIds - prod.id
                                                }
                                            }
                                        )
                                        Column(Modifier.weight(1f)) {
                                            Text(prod.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                text = "كود: ${prod.allCodes().firstOrNull() ?: prod.sku} • السعر: ${String.format(Locale.US, "%.2f", prod.sellPrice)} ج.م",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                selectedProductIds = if (selectedProductIds.size == filteredBarcodeProducts.size) {
                                    emptySet()
                                } else {
                                    filteredBarcodeProducts.map { it.id }.toSet()
                                }
                            },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (selectedProductIds.size == filteredBarcodeProducts.size && filteredBarcodeProducts.isNotEmpty()) "إلغاء الكل" else "تحديد الظاهر")
                        }
                        Button(
                            onClick = {
                                val target = products.filter { it.id in selectedProductIds }
                                if (target.isEmpty()) {
                                    onNotify("يرجى تحديد صنف واحد على الأقل لطباعة الباركود", true)
                                } else {
                                    CompanyPrintHelper.printBarcodeLabelsHtml(
                                        context = context,
                                        profile = companyProfile,
                                        products = target,
                                        labelFormat = selectedLabelFormat,
                                        copiesPerItem = barcodeCopiesPerItem
                                    )
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                            modifier = Modifier
                                .weight(1.4f)
                                .height(48.dp)
                                .testTag("print_barcode_labels_button")
                        ) {
                            Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("طباعة الباركود (${selectedProductIds.size})", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showSamplePreviewDialog) {
        val nowText = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.forLanguageTag("ar")).format(Date())
        AaishaInvoicePreviewDialog(
            data = InvoicePrintData(
                invoiceTitle = "نموذج معاينة فاتورة المبيعات",
                invoiceNumber = "1001",
                partyLabel = "عميل المعاينة",
                paymentLabel = "كاش (خزنة كاش)",
                itemsSummary = "• صنف تجريبي (1) × 250.00 = 250.00 ج.م\n• صنف إضافي (2) × 50.00 = 100.00 ج.م",
                subtotal = 350.0,
                discount = 0.0,
                deliveryFee = 0.0,
                total = 350.0,
                paidAmount = 300.0,
                remainingAmount = 50.0,
                dateText = nowText,
                extraNotes = "نموذج #$templateNumber • $aiStyleName"
            ),
            companyProfile = companyProfile,
            printerConfig = currentConfig(),
            onDismiss = { showSamplePreviewDialog = false }
        )
    }
}

@Composable
private fun DigitalOptionPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) DigitalCyan else DigitalPanelBg,
        border = BorderStroke(1.dp, if (selected) DigitalCyanSoft else DigitalCardBorder),
        modifier = modifier
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = text,
                color = if (selected) DigitalNightBg else Color.White,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1
            )
        }
    }
}
