package com.example.ui.screens

import android.annotation.SuppressLint
import android.text.TextUtils
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.local.DeveloperFirewallConfig
import com.example.data.local.LicenseTrialState
import com.example.data.local.WebRtcVoiceSettings
import com.example.data.model.AaishaConstants
import com.example.ui.components.AishaItemSelectionModalDialog
import com.example.ui.components.ItemSelectionSpec
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalBlue

@Composable
fun DeveloperWebRtcVoiceCard(
    webRtcConfig: WebRtcVoiceSettings,
    onSaveWebRtcConfig: (WebRtcVoiceSettings) -> Unit,
    onToggleLiveAudioStream: (Boolean) -> Unit
) {
    var showPanel by remember { mutableStateOf(false) }
    var liveEnabled by remember(webRtcConfig.liveStreamEnabled) { mutableStateOf(webRtcConfig.liveStreamEnabled) }
    var bargeInEnabled by remember(webRtcConfig.bargeInEnabled) { mutableStateOf(webRtcConfig.bargeInEnabled) }
    var noiseSupEnabled by remember(webRtcConfig.noiseSuppressionEnabled) { mutableStateOf(webRtcConfig.noiseSuppressionEnabled) }
    var streamQuality by remember(webRtcConfig.streamQuality) { mutableStateOf(webRtcConfig.streamQuality) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.35f))
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = { showPanel = !showPanel },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("developer_webrtc_toggle_panel_button")
            ) {
                Icon(Icons.Filled.GraphicEq, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (showPanel) {
                        "محرك الصوت الفوري WebRTC (اضغط لإغلاق الإعداد)"
                    } else {
                        "محرك الصوت الفوري WebRTC (${if (liveEnabled) "بث نشط" else "متوقف"})"
                    },
                    fontWeight = FontWeight.ExtraBold
                )
            }

            if (showPanel) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("تشغيل البث الصوتي الفوري (WebRTC Live)", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Switch(
                        checked = liveEnabled,
                        onCheckedChange = { next ->
                            liveEnabled = next
                            onToggleLiveAudioStream(next)
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("السماح بالمقاطعة الفورية أثناء التحدث (Barge-In)", modifier = Modifier.weight(1f))
                    Switch(checked = bargeInEnabled, onCheckedChange = { bargeInEnabled = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("عزل الضوضاء التلقائي للبث الصوتي", modifier = Modifier.weight(1f))
                    Switch(checked = noiseSupEnabled, onCheckedChange = { noiseSupEnabled = it })
                }

                Text("جودة البث الصوتي وزمن الاستجابة:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AaishaConstants.WEBRTC_QUALITIES.forEach { (code, label) ->
                        FilterChip(
                            selected = streamQuality == code,
                            onClick = { streamQuality = code },
                            label = { Text(label) },
                            modifier = Modifier.testTag("webrtc_quality_$code")
                        )
                    }
                }

                Button(
                    onClick = {
                        onSaveWebRtcConfig(
                            WebRtcVoiceSettings(
                                liveStreamEnabled = liveEnabled,
                                bargeInEnabled = bargeInEnabled,
                                noiseSuppressionEnabled = noiseSupEnabled,
                                streamQuality = streamQuality
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("developer_webrtc_save_button")
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("حفظ إعدادات محرك الصوت WebRTC", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun DeveloperClosedWebTabCard(
    licenseState: LicenseTrialState,
    firewallConfig: DeveloperFirewallConfig,
    webRtcConfig: WebRtcVoiceSettings
) {
    // Starts closed by default per developer workflow requirement
    var isWebTabOpen by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, EmeraldDark.copy(alpha = 0.35f))
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = { isWebTabOpen = !isWebTabOpen },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("developer_web_tab_toggle_button")
            ) {
                Icon(Icons.Filled.Language, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isWebTabOpen) "إغلاق تاب ويب المطور (v12.6)" else "فتح تاب ويب المطور (مغلق افتراضياً)",
                    fontWeight = FontWeight.Bold
                )
            }

            if (isWebTabOpen) {
                val qualityLabel = AaishaConstants.WEBRTC_QUALITIES
                    .firstOrNull { it.first == webRtcConfig.streamQuality }?.second
                    ?: webRtcConfig.streamQuality
                val htmlContent = remember(licenseState, firewallConfig, webRtcConfig) {
                    """
                    <!DOCTYPE html>
                    <html dir="rtl" lang="ar">
                    <head>
                      <meta charset="utf-8" />
                      <style>
                        body { font-family: sans-serif; background: #0f172a; color: #f8fafc; margin: 0; padding: 14px; line-height: 1.6; }
                        .card { background: #1e293b; border: 1px solid #334155; border-radius: 12px; padding: 12px; margin-bottom: 10px; }
                        h3 { margin: 0 0 6px 0; color: #38bdf8; font-size: 15px; }
                        .row { display: flex; justify-content: space-between; font-size: 13px; padding: 3px 0; border-bottom: 1px dashed #334155; }
                        .badge { background: #047857; color: #fff; padding: 2px 8px; border-radius: 8px; font-size: 11px; }
                      </style>
                    </head>
                    <body>
                      <div class="card">
                        <h3>لوحة ويب تشخيص المطور — عائشة سوفت v12.6</h3>
                        <div class="row"><span>حالة الترخيص</span><span>${TextUtils.htmlEncode(licenseState.licenseType)} (${licenseState.licenseDaysRemaining} يوم)</span></div>
                        <div class="row"><span>جدار الحماية السيبراني</span><span class="badge">${firewallConfig.lastScanScore}%</span></div>
                        <div class="row"><span>محرك WebRTC الصوتي</span><span>${if (webRtcConfig.liveStreamEnabled) "مفعّل" else "متوقف"}</span></div>
                        <div class="row"><span>جودة البث</span><span>${TextUtils.htmlEncode(qualityLabel)}</span></div>
                        <div class="row"><span>المقاطعة / عزل الضوضاء</span><span>${if (webRtcConfig.bargeInEnabled) "مفعّلة" else "معطلة"} / ${if (webRtcConfig.noiseSuppressionEnabled) "مفعّل" else "معطل"}</span></div>
                      </div>
                    </body>
                    </html>
                    """.trimIndent()
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                webViewClient = WebViewClient()
                                settings.javaScriptEnabled = false
                                settings.domStorageEnabled = false
                                settings.allowFileAccess = false
                                settings.allowContentAccess = false
                            }
                        },
                        update = { webView ->
                            webView.loadDataWithBaseURL(null, htmlContent, "text/html", "UTF-8", null)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                            .testTag("developer_closed_web_tab_view")
                    )
                }
            }
        }
    }
}

@Composable
fun DeveloperItemSelectionModalCard(
    onNotify: (String, Boolean) -> Unit
) {
    var showSampleModal by remember { mutableStateOf(false) }

    if (showSampleModal) {
        val sampleSpec = remember {
            ItemSelectionSpec(
                itemId = "ITEM_VASELINE_01",
                itemName = "فازلين شفايف اصلي",
                retailPrice = 100.0,
                wholesalePrice = 90.0,
                halfWholesalePrice = 85.0,
                costPrice = 80.0,
                avgCostPrice = 80.0,
                availableQty = 6.0,
                lastSalePrice = 0.0,
                lastSaleDate = "",
                lastInvoiceCode = "",
                debtAmount = 100.0,
                debtLimit = 0.0,
                initialQty = 1.0
            )
        }
        AishaItemSelectionModalDialog(
            spec = sampleSpec,
            onDismiss = { showSampleModal = false },
            onAddedToInvoice = { res ->
                showSampleModal = false
                onNotify("تمت إضافة (${res.itemName}) بإجمالي ${res.netTotal}", false)
            }
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.35f))
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.ShoppingBag, contentDescription = null, tint = RoyalBlue)
                Spacer(Modifier.width(8.dp))
                Text("شاشة اختيار الصنف المطابقة للتصميم (v12.6)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Text(
                text = "فئات الأسعار، الكمية والسعر، المتوفر والمتبقي، المجموع والإجمالي والخصم، التكلفة والربح والتفاصيل الإضافية، وإضافة للفاتورة.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = { showSampleModal = true },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("developer_open_item_selection_modal_button")
            ) {
                Icon(Icons.Filled.ShoppingBag, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("معاينة واختبار شاشة اختيار الصنف", fontWeight = FontWeight.Bold)
            }
        }
    }
}

