package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.print.PrintAttributes
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.util.Base64
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.local.CompanyEmblemStyles
import com.example.data.local.CompanyProfileSettings
import com.example.data.local.EmployeeDocumentStorage
import com.example.data.local.PrinterConfigSettings
import com.example.data.model.AaishaConstants
import com.example.data.model.AaishaProduct
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class InvoicePrintData(
    val invoiceTitle: String,
    val invoiceNumber: String,
    val partyLabel: String,
    val paymentLabel: String,
    val itemsSummary: String,
    val subtotal: Double,
    val discount: Double = 0.0,
    val deliveryFee: Double = 0.0,
    val total: Double,
    val paidAmount: Double = total,
    val remainingAmount: Double = 0.0,
    val dateText: String = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.forLanguageTag("ar")).format(Date()),
    val extraNotes: String = "",
    val partyPhone: String = ""
)

object CompanyPrintHelper {

    private var activeWebView: WebView? = null

    private fun encodeImageAsDataUri(path: String): String? {
        if (path.isBlank()) return null
        val bmp = EmployeeDocumentStorage.loadScaledBitmap(path, maxDim = 480) ?: return null
        val stream = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 85, stream)
        val b64 = Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
        return "data:image/jpeg;base64,$b64"
    }

    private fun escapeHtml(raw: String): String = TextUtils.htmlEncode(raw)

    private fun emblemCss(style: String): String = when (style) {
        CompanyEmblemStyles.CIRCLE_SMALL -> "width:48px;height:48px;border-radius:50%;object-fit:cover;"
        CompanyEmblemStyles.CIRCLE_LARGE -> "width:84px;height:84px;border-radius:50%;object-fit:cover;"
        CompanyEmblemStyles.SQUARE_SHARP -> "width:64px;height:64px;border-radius:0px;object-fit:cover;"
        CompanyEmblemStyles.SQUARE_ROUNDED -> "width:72px;height:72px;border-radius:14px;object-fit:cover;"
        CompanyEmblemStyles.WIDE_RECT -> "width:140px;height:56px;border-radius:10px;object-fit:cover;"
        else -> "width:48px;height:48px;border-radius:50%;object-fit:cover;"
    }

    fun printCompanyTestReceipt(
        context: Context,
        profile: CompanyProfileSettings,
        printerConfig: PrinterConfigSettings = PrinterConfigSettings()
    ) {
        val nowText = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.forLanguageTag("ar")).format(Date())
        printCompanyInvoiceHtml(
            context = context,
            profile = profile,
            printerConfig = printerConfig,
            data = InvoicePrintData(
                invoiceTitle = "نموذج معاينة فاتورة الشركة",
                invoiceNumber = "1001",
                partyLabel = "عميل المعاينة",
                paymentLabel = "كاش (خزنة كاش)",
                itemsSummary = "• صنف تجريبي (1) × 250.00 = 250.00 ج.م\n• خدمة توصيل × 50.00 = 50.00 ج.م",
                subtotal = 300.0,
                discount = 0.0,
                deliveryFee = 0.0,
                total = 300.0,
                paidAmount = 300.0,
                remainingAmount = 0.0,
                dateText = nowText,
                extraNotes = "معاينة حية: ${printerConfig.printType} • ${printerConfig.connectionMode}"
            )
        )
    }

    fun printCompanyInvoiceHtml(
        context: Context,
        profile: CompanyProfileSettings,
        invoiceTitle: String,
        invoiceNumber: String,
        partyLabel: String,
        paymentLabel: String,
        itemsSummary: String,
        subtotal: Double,
        discount: Double,
        deliveryFee: Double,
        total: Double,
        dateText: String = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.forLanguageTag("ar")).format(Date()),
        extraNotes: String = ""
    ) {
        printCompanyInvoiceHtml(
            context = context,
            profile = profile,
            printerConfig = PrinterConfigSettings(),
            data = InvoicePrintData(
                invoiceTitle = invoiceTitle,
                invoiceNumber = invoiceNumber,
                partyLabel = partyLabel,
                paymentLabel = paymentLabel,
                itemsSummary = itemsSummary,
                subtotal = subtotal,
                discount = discount,
                deliveryFee = deliveryFee,
                total = total,
                paidAmount = total,
                remainingAmount = 0.0,
                dateText = dateText,
                extraNotes = extraNotes
            )
        )
    }

    fun printCompanyInvoiceHtml(
        context: Context,
        profile: CompanyProfileSettings,
        printerConfig: PrinterConfigSettings,
        data: InvoicePrintData
    ) {
        val logoUri = if (profile.showLogoInPrint) encodeImageAsDataUri(profile.logoPath) else null
        val emblemUri = if (profile.showEmblemInPrint) encodeImageAsDataUri(profile.emblemPath) else null

        val accentHex = when (printerConfig.templateNumber) {
            2 -> "#1E293B"
            3 -> "#047857"
            else -> "#1D4ED8"
        }
        val bgGradient = when (printerConfig.templateNumber) {
            1 -> "background: linear-gradient(135deg, #EFF6FF 0%, #ECFDF5 100%);"
            2 -> "background: #F8FAFC;"
            else -> "background: #FFFFFF;"
        }
        val baseFontPt = printerConfig.fontSizePt.coerceIn(10, 16)
        val containerMaxWidth = if (printerConfig.printType.contains("A4")) {
            "100%"
        } else {
            "${printerConfig.printWidthPx.coerceIn(320, 620)}px"
        }

        val headerRows = buildString {
            if (profile.showCompanyNameInPrint && profile.companyName.isNotBlank()) {
                append("<h1 style='margin:0;font-size:${baseFontPt + 7}px;color:#0F172A;'>${escapeHtml(profile.companyName)}</h1>")
            }
            if (profile.showActivityInPrint && profile.activity.isNotBlank()) {
                append("<div style='font-size:${baseFontPt}px;color:$accentHex;font-weight:bold;margin-top:2px;'>${escapeHtml(profile.activity)}</div>")
            }
            if (profile.showAddressInPrint && profile.address.isNotBlank()) {
                append("<div style='font-size:${baseFontPt - 2}px;color:#475569;margin-top:3px;'>العنوان: ${escapeHtml(profile.address)}</div>")
            }
            val phones = buildList {
                if (profile.showPhone1InPrint && profile.phone1.isNotBlank()) add(escapeHtml(profile.phone1))
                if (profile.showPhone2InPrint && profile.phone2.isNotBlank()) add(escapeHtml(profile.phone2))
            }
            if (phones.isNotEmpty()) {
                append("<div style='font-size:${baseFontPt - 2}px;color:#334155;margin-top:2px;'>هاتف: ${phones.joinToString(" | ")}</div>")
            }
            if (profile.showEmailInPrint && profile.email.isNotBlank()) {
                append("<div style='font-size:${baseFontPt - 2}px;color:#334155;margin-top:2px;'>البريد: ${escapeHtml(profile.email)}</div>")
            }
            val regParts = buildList {
                if (profile.showCommercialRegisterInPrint && profile.commercialRegister.isNotBlank()) {
                    add("س.ت: ${escapeHtml(profile.commercialRegister)}")
                }
                if (profile.showTaxCardInPrint && profile.taxCard.isNotBlank()) {
                    add("ب.ض: ${escapeHtml(profile.taxCard)}")
                }
            }
            if (regParts.isNotEmpty()) {
                append("<div style='font-size:${baseFontPt - 3}px;color:#64748B;margin-top:3px;'>${regParts.joinToString(" • ")}</div>")
            }
        }

        val itemLinesHtml = data.itemsSummary
            .split("\n", " | ")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .joinToString("") { line ->
                "<tr><td style='padding:6px 8px;border-bottom:1px solid #E2E8F0;font-size:${baseFontPt - 1}px;'>${escapeHtml(line)}</td></tr>"
            }

        val footerHtml = if (profile.showFooterNotesInPrint && profile.invoiceFooterNotes.isNotBlank()) {
            "<div style='margin-top:14px;padding:10px;border-top:2px dashed #CBD5E1;text-align:center;font-size:${baseFontPt - 2}px;color:#334155;'>${escapeHtml(profile.invoiceFooterNotes)}</div>"
        } else {
            ""
        }

        val singleCopyHtml = """
            <div class="sheet" style="max-width:$containerMaxWidth;margin:0 auto 24px auto;">
              <div class="top-bar">
                ${if (logoUri != null) "<img src='$logoUri' style='width:60px;height:60px;object-fit:contain;border-radius:8px;'/>" else "<div></div>"}
                <div class="brand-info">$headerRows</div>
                ${if (emblemUri != null) "<img src='$emblemUri' style='${emblemCss(profile.emblemShapeStyle)}border:1px solid #CBD5E1;'/>" else "<div></div>"}
              </div>
              <div class="meta-box">
                <div><strong>${escapeHtml(data.invoiceTitle)}</strong> — رقم: <strong>${escapeHtml(data.invoiceNumber)}</strong></div>
                <div>الطرف: ${escapeHtml(data.partyLabel)} | الدفع: ${escapeHtml(data.paymentLabel)}</div>
                <div>التاريخ: ${escapeHtml(data.dateText)}</div>
                ${if (data.extraNotes.isNotBlank()) "<div>ملاحظة: ${escapeHtml(data.extraNotes)}</div>" else ""}
              </div>
              <table>
                <thead><tr><th>تفاصيل البنود والأصناف</th></tr></thead>
                <tbody>$itemLinesHtml</tbody>
              </table>
              <div class="totals">
                <div>المجموع قبل الخصم: ${String.format(Locale.US, "%.2f", data.subtotal)} ج.م</div>
                ${if (data.discount > 0.0) "<div>الخصم: -${String.format(Locale.US, "%.2f", data.discount)} ج.م</div>" else ""}
                ${if (data.deliveryFee > 0.0) "<div>رسوم التوصيل: +${String.format(Locale.US, "%.2f", data.deliveryFee)} ج.م</div>" else ""}
                <div style="font-size:${baseFontPt + 2}px;font-weight:bold;color:#047857;margin-top:4px;">الإجمالي النهائي: ${String.format(Locale.US, "%.2f", data.total)} ج.م</div>
                <div style="font-size:${baseFontPt}px;font-weight:bold;color:#1D4ED8;margin-top:2px;">المدفوع: ${String.format(Locale.US, "%.2f", data.paidAmount)} ج.م • المتبقي: ${String.format(Locale.US, "%.2f", data.remainingAmount)} ج.م</div>
              </div>
              $footerHtml
            </div>
        """.trimIndent()

        val copiesBlock = (1..printerConfig.copiesCount.coerceIn(1, 4))
            .joinToString("<div style='page-break-after: always;'></div>") { singleCopyHtml }

        val html = """
            <!DOCTYPE html>
            <html dir="rtl" lang="ar">
            <head>
              <meta charset="utf-8" />
              <style>
                body { font-family: sans-serif; color: #0F172A; margin: 14px; line-height: 1.5; font-size: ${baseFontPt}px; }
                .top-bar { display: flex; justify-content: space-between; align-items: center; border-bottom: 2px solid $accentHex; padding-bottom: 10px; gap: 10px; }
                .brand-info { flex: 1; text-align: center; }
                .meta-box { margin-top: 10px; $bgGradient border: 1px solid #CBD5E1; border-radius: 10px; padding: 10px; font-size: ${baseFontPt - 1}px; }
                table { width: 100%; border-collapse: collapse; margin-top: 10px; }
                th { background: $accentHex; color: #FFFFFF; padding: 8px; text-align: right; font-size: ${baseFontPt}px; }
                .totals { margin-top: 12px; $bgGradient border: 1px solid #BFDBFE; border-radius: 10px; padding: 10px; font-size: ${baseFontPt}px; }
              </style>
            </head>
            <body>
              $copiesBlock
            </body>
            </html>
        """.trimIndent()

        val webView = WebView(context)
        activeWebView = webView
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
                val jobName = "${profile.companyName.ifBlank { "aaisha-soft" }} - ${data.invoiceNumber}"
                val adapter = view?.createPrintDocumentAdapter(jobName) ?: return
                val attrsBuilder = PrintAttributes.Builder()
                if (printerConfig.printType.contains("58")) {
                    attrsBuilder.setMediaSize(PrintAttributes.MediaSize.ISO_A7)
                } else if (printerConfig.printType.contains("80")) {
                    attrsBuilder.setMediaSize(PrintAttributes.MediaSize.ISO_A6)
                } else {
                    attrsBuilder.setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                }
                printManager.print(jobName, adapter, attrsBuilder.build())
                activeWebView = null
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/HTML", "UTF-8", null)
    }

    fun generateInvoicePdfFile(
        context: Context,
        profile: CompanyProfileSettings,
        printerConfig: PrinterConfigSettings,
        data: InvoicePrintData
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeNum = data.invoiceNumber.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "invoice" }
        val pdfFile = File(exportDir, "invoice_${safeNum}_${System.currentTimeMillis()}.pdf")

        val isThermal58 = printerConfig.printType.contains("58")
        val pageWidth = when {
            isThermal58 -> 340
            printerConfig.printType.contains("80") -> 460
            else -> 595
        }
        val pageHeight = 842

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas: Canvas = page.canvas
        canvas.drawColor(Color.WHITE)

        val margin = 24f
        val contentWidth = (pageWidth - margin * 2).toInt().coerceAtLeast(180)
        var cursorY = 28f

        fun drawArabicBlock(text: String, sizeSp: Float, bold: Boolean, color: Int, align: Layout.Alignment = Layout.Alignment.ALIGN_CENTER) {
            if (text.isBlank()) return
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = sizeSp
                this.color = color
                typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
            }
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, contentWidth)
                .setAlignment(align)
                .setLineSpacing(2f, 1.15f)
                .build()
            canvas.save()
            canvas.translate(margin, cursorY)
            layout.draw(canvas)
            canvas.restore()
            cursorY += layout.height + 6f
        }

        val accentColor = when (printerConfig.templateNumber) {
            2 -> Color.rgb(30, 41, 59)
            3 -> Color.rgb(4, 120, 87)
            else -> Color.rgb(29, 78, 216)
        }
        val linePaint = Paint().apply {
            color = accentColor
            strokeWidth = 2f
        }

        if (profile.showCompanyNameInPrint && profile.companyName.isNotBlank()) {
            drawArabicBlock(profile.companyName, 17f, true, Color.rgb(15, 23, 42))
        }
        if (profile.showActivityInPrint && profile.activity.isNotBlank()) {
            drawArabicBlock(profile.activity, 12f, true, accentColor)
        }
        val phoneStr = buildList {
            if (profile.showPhone1InPrint && profile.phone1.isNotBlank()) add(profile.phone1)
            if (profile.showPhone2InPrint && profile.phone2.isNotBlank()) add(profile.phone2)
        }.joinToString(" | ")
        if (phoneStr.isNotBlank()) {
            drawArabicBlock("هاتف: $phoneStr", 10.5f, false, Color.rgb(71, 85, 105))
        }
        if (profile.showAddressInPrint && profile.address.isNotBlank()) {
            drawArabicBlock(profile.address, 10.5f, false, Color.rgb(71, 85, 105))
        }

        canvas.drawLine(margin, cursorY, pageWidth - margin, cursorY, linePaint)
        cursorY += 12f

        drawArabicBlock("${data.invoiceTitle} — رقم ${data.invoiceNumber}", 13.5f, true, accentColor, Layout.Alignment.ALIGN_NORMAL)
        drawArabicBlock("الطرف: ${data.partyLabel} | الدفع: ${data.paymentLabel}", 11f, false, Color.rgb(30, 41, 59), Layout.Alignment.ALIGN_NORMAL)
        drawArabicBlock("التاريخ: ${data.dateText}", 11f, false, Color.rgb(71, 85, 105), Layout.Alignment.ALIGN_NORMAL)
        if (data.extraNotes.isNotBlank()) {
            drawArabicBlock("ملاحظة: ${data.extraNotes}", 10.5f, false, Color.rgb(71, 85, 105), Layout.Alignment.ALIGN_NORMAL)
        }

        cursorY += 4f
        val subtleLine = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 1f
        }
        canvas.drawLine(margin, cursorY, pageWidth - margin, cursorY, subtleLine)
        cursorY += 10f

        drawArabicBlock("تفاصيل البنود والأصناف:", 12f, true, Color.rgb(15, 23, 42), Layout.Alignment.ALIGN_NORMAL)
        data.itemsSummary
            .split("\n", " | ")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .forEach { row ->
                drawArabicBlock("• $row", 11f, false, Color.rgb(30, 41, 59), Layout.Alignment.ALIGN_NORMAL)
            }

        cursorY += 6f
        canvas.drawLine(margin, cursorY, pageWidth - margin, cursorY, linePaint)
        cursorY += 12f

        drawArabicBlock("المجموع: ${String.format(Locale.US, "%.2f", data.subtotal)} ج.م", 11.5f, false, Color.rgb(30, 41, 59), Layout.Alignment.ALIGN_NORMAL)
        if (data.discount > 0.0) {
            drawArabicBlock("الخصم: -${String.format(Locale.US, "%.2f", data.discount)} ج.م", 11.5f, false, Color.rgb(185, 28, 28), Layout.Alignment.ALIGN_NORMAL)
        }
        if (data.deliveryFee > 0.0) {
            drawArabicBlock("التوصيل: +${String.format(Locale.US, "%.2f", data.deliveryFee)} ج.م", 11.5f, false, Color.rgb(30, 41, 59), Layout.Alignment.ALIGN_NORMAL)
        }
        drawArabicBlock("الإجمالي النهائي: ${String.format(Locale.US, "%.2f", data.total)} ج.م", 14.5f, true, Color.rgb(4, 120, 87), Layout.Alignment.ALIGN_NORMAL)
        drawArabicBlock(
            "المدفوع: ${String.format(Locale.US, "%.2f", data.paidAmount)} ج.م   |   المتبقي: ${String.format(Locale.US, "%.2f", data.remainingAmount)} ج.م",
            12f,
            true,
            Color.rgb(29, 78, 216),
            Layout.Alignment.ALIGN_NORMAL
        )

        if (profile.showFooterNotesInPrint && profile.invoiceFooterNotes.isNotBlank()) {
            cursorY += 12f
            drawArabicBlock(profile.invoiceFooterNotes, 10.5f, false, Color.rgb(100, 116, 139), Layout.Alignment.ALIGN_CENTER)
        }

        doc.finishPage(page)
        FileOutputStream(pdfFile).use { out ->
            doc.writeTo(out)
        }
        doc.close()
        return pdfFile
    }

    fun shareInvoicePdf(context: Context, pdfFile: File, invoiceNumber: String) {
        runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "فاتورة رقم $invoiceNumber")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "مشاركة / حفظ فاتورة PDF"))
        }.onFailure {
            Toast.makeText(context, "تعذرت مشاركة ملف PDF", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareInvoiceWhatsApp(
        context: Context,
        profile: CompanyProfileSettings,
        printerConfig: PrinterConfigSettings,
        data: InvoicePrintData
    ) {
        val message = buildString {
            if (profile.companyName.isNotBlank()) appendLine("*${profile.companyName}*")
            appendLine("${data.invoiceTitle} رقم: ${data.invoiceNumber}")
            appendLine("العميل/الطرف: ${data.partyLabel}")
            appendLine("التاريخ: ${data.dateText}")
            appendLine("------------------")
            data.itemsSummary.split("\n", " | ").map { it.trim() }.filter { it.isNotBlank() }.forEach {
                appendLine("• $it")
            }
            appendLine("------------------")
            appendLine("الإجمالي: ${String.format(Locale.US, "%.2f", data.total)} ج.م")
            appendLine("المدفوع: ${String.format(Locale.US, "%.2f", data.paidAmount)} ج.م")
            if (data.remainingAmount > 0.001) {
                appendLine("المتبقي: ${String.format(Locale.US, "%.2f", data.remainingAmount)} ج.م")
            }
        }.trim()

        val pdfFile = runCatching { generateInvoicePdfFile(context, profile, printerConfig, data) }.getOrNull()
        val pm = context.packageManager
        val waPackage = listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull { pkg ->
            runCatching { pm.getPackageInfo(pkg, 0) }.isSuccess
        }

        if (pdfFile != null && waPackage != null) {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
            val intent = Intent(Intent.ACTION_SEND).apply {
                setPackage(waPackage)
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, message)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            runCatching { context.startActivity(intent) }.onSuccess { return }
        }

        val cleanPhone = data.partyPhone.filter { it.isDigit() }
        if (cleanPhone.length >= 10) {
            val intl = if (cleanPhone.startsWith("0")) "20${cleanPhone.drop(1)}" else cleanPhone
            val url = "https://wa.me/$intl?text=${URLEncoder.encode(message, "UTF-8")}"
            val viewIntent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url))
            if (runCatching { context.startActivity(viewIntent) }.isSuccess) return
        }

        val fallback = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        context.startActivity(Intent.createChooser(fallback, "إرسال الفاتورة عبر واتساب"))
    }

    private fun buildDeterministicBarcodeSvg(code: String, heightPx: Int = 38): String {
        val clean = code.trim().ifBlank { "1001" }
        val bars = StringBuilder()
        var x = 2
        // Start guard bars
        bars.append("<rect x='$x' y='0' width='2' height='$heightPx' fill='#0F172A'/>"); x += 3
        bars.append("<rect x='$x' y='0' width='1' height='$heightPx' fill='#0F172A'/>"); x += 3
        clean.forEachIndexed { idx, ch ->
            val v = (ch.code + idx * 7) % 16
            val w1 = if ((v and 1) == 0) 2 else 1
            val s1 = if ((v and 2) == 0) 1 else 2
            val w2 = if ((v and 4) == 0) 3 else 1
            val s2 = if ((v and 8) == 0) 2 else 1
            bars.append("<rect x='$x' y='0' width='$w1' height='$heightPx' fill='#0F172A'/>")
            x += w1 + s1
            bars.append("<rect x='$x' y='0' width='$w2' height='$heightPx' fill='#0F172A'/>")
            x += w2 + s2
        }
        // End guard bars
        bars.append("<rect x='$x' y='0' width='1' height='$heightPx' fill='#0F172A'/>"); x += 2
        bars.append("<rect x='$x' y='0' width='2' height='$heightPx' fill='#0F172A'/>"); x += 4
        return "<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 $x $heightPx' style='width:100%;max-width:190px;height:${heightPx}px;display:block;margin:2px auto;'>$bars</svg>"
    }

    fun printBarcodeLabelsHtml(
        context: Context,
        profile: CompanyProfileSettings,
        products: List<AaishaProduct>,
        labelFormat: String = AaishaConstants.PRINT_BARCODE_FORMATS.first(),
        copiesPerItem: Int = 1
    ) {
        if (products.isEmpty()) {
            Toast.makeText(context, "يرجى اختيار صنف واحد على الأقل لطباعة الباركود", Toast.LENGTH_SHORT).show()
            return
        }
        val safeCopies = copiesPerItem.coerceIn(1, 30)
        val expanded = products.flatMap { p -> List(safeCopies) { p } }
        val companyTitle = escapeHtml(profile.companyName.ifBlank { "عائشة سوفت" })

        val labelsHtml = expanded.joinToString("") { p ->
            val code = p.allCodes().firstOrNull()?.ifBlank { p.id.takeLast(6) } ?: "1001"
            val safeName = escapeHtml(p.name)
            val safeCode = escapeHtml(code)
            val priceStr = "${String.format(Locale.US, "%.2f", p.sellPrice)} ج.م"
            when (labelFormat) {
                "ملصق استاند" -> """
                    <div class="label-stand">
                      <div class="co">$companyTitle</div>
                      <div class="nm">$safeName</div>
                      <div class="stand-row">
                        <span class="pr">$priceStr</span>
                        <span class="sku">$safeCode</span>
                      </div>
                      ${buildDeterministicBarcodeSvg(code, 42)}
                    </div>
                """.trimIndent()
                "ملصق مقسوم" -> """
                    <div class="label-split">
                      <div class="half">
                        <div class="co-xs">$companyTitle</div>
                        <div class="nm-sm">$safeName</div>
                        ${buildDeterministicBarcodeSvg(code, 28)}
                        <div class="bt"><span>$safeCode</span><strong>$priceStr</strong></div>
                      </div>
                      <div class="cut"></div>
                      <div class="half">
                        <div class="co-xs">$companyTitle</div>
                        <div class="nm-sm">$safeName</div>
                        ${buildDeterministicBarcodeSvg(code, 28)}
                        <div class="bt"><span>$safeCode</span><strong>$priceStr</strong></div>
                      </div>
                    </div>
                """.trimIndent()
                "نموذج حديث مصغر" -> """
                    <div class="label-mini">
                      <div class="nm-xs">$safeName</div>
                      ${buildDeterministicBarcodeSvg(code, 24)}
                      <div class="bt-xs"><span>$safeCode</span><strong>$priceStr</strong></div>
                    </div>
                """.trimIndent()
                else -> """
                    <div class="label-modern">
                      <div class="hdr"><span class="co">$companyTitle</span><span class="pr-pill">$priceStr</span></div>
                      <div class="nm">$safeName</div>
                      ${buildDeterministicBarcodeSvg(code, 36)}
                      <div class="sku-center">$safeCode</div>
                    </div>
                """.trimIndent()
            }
        }

        val html = """
            <!DOCTYPE html>
            <html dir="rtl" lang="ar">
            <head>
              <meta charset="utf-8" />
              <style>
                body { font-family: sans-serif; margin: 10px; color: #0F172A; }
                .grid { display: flex; flex-wrap: wrap; gap: 10px; justify-content: flex-start; }
                .label-modern { width: 215px; border: 1.5px solid #1E293B; border-radius: 10px; padding: 8px; box-sizing: border-box; page-break-inside: avoid; }
                .label-modern .hdr { display: flex; justify-content: space-between; align-items: center; margin-bottom: 4px; }
                .label-modern .co { font-size: 10px; font-weight: bold; color: #334155; }
                .label-modern .pr-pill { background: #047857; color: #FFF; font-size: 12px; font-weight: bold; padding: 2px 7px; border-radius: 999px; }
                .label-modern .nm { font-size: 12px; font-weight: bold; text-align: center; margin-bottom: 4px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
                .label-modern .sku-center { font-size: 10px; text-align: center; letter-spacing: 1px; color: #334155; font-family: monospace; }

                .label-stand { width: 250px; border: 2px solid #0F172A; border-radius: 8px; padding: 10px; box-sizing: border-box; text-align: center; page-break-inside: avoid; }
                .label-stand .co { font-size: 10px; color: #475569; font-weight: bold; }
                .label-stand .nm { font-size: 13px; font-weight: 800; margin: 3px 0; }
                .label-stand .stand-row { display: flex; justify-content: space-between; align-items: center; background: #F1F5F9; padding: 3px 8px; border-radius: 6px; margin-bottom: 4px; }
                .label-stand .pr { font-size: 14px; font-weight: 900; color: #047857; }
                .label-stand .sku { font-size: 10px; font-family: monospace; }

                .label-split { width: 250px; display: flex; border: 1.5px dashed #475569; border-radius: 6px; padding: 4px; gap: 4px; box-sizing: border-box; page-break-inside: avoid; }
                .label-split .half { flex: 1; text-align: center; overflow: hidden; }
                .label-split .cut { width: 1px; border-left: 1px dashed #94A3B8; }
                .label-split .co-xs { font-size: 8px; color: #475569; }
                .label-split .nm-sm { font-size: 9.5px; font-weight: bold; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
                .label-split .bt { display: flex; justify-content: space-between; font-size: 8.5px; margin-top: 2px; }

                .label-mini { width: 148px; border: 1px solid #334155; border-radius: 6px; padding: 5px; box-sizing: border-box; text-align: center; page-break-inside: avoid; }
                .label-mini .nm-xs { font-size: 9.5px; font-weight: bold; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; margin-bottom: 2px; }
                .label-mini .bt-xs { display: flex; justify-content: space-between; font-size: 9px; margin-top: 2px; }
              </style>
            </head>
            <body>
              <div class="grid">$labelsHtml</div>
            </body>
            </html>
        """.trimIndent()

        val webView = WebView(context)
        activeWebView = webView
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
                val jobName = "barcode-labels-${System.currentTimeMillis()}"
                val adapter = view?.createPrintDocumentAdapter(jobName) ?: return
                val attrs = PrintAttributes.Builder()
                    .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                    .build()
                printManager.print(jobName, adapter, attrs)
                activeWebView = null
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/HTML", "UTF-8", null)
    }
}
