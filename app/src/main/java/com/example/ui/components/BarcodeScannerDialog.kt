package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.AmberGold
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalBlue
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import java.util.concurrent.atomic.AtomicBoolean

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AaishaBarcodeScannerDialog(
    title: String = "قارئ الباركود السريع",
    hint: String = "وجّه الكاميرا نحو الباركود أو أدخله يدوياً...",
    sampleCodes: List<String> = emptyList(),
    namedSampleCodes: List<Pair<String, String>> = emptyList(),
    onDismiss: () -> Unit,
    onScanned: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionRequested by remember { mutableStateOf(false) }
    var torchEnabled by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var codeText by remember { mutableStateOf("") }
    val scanConsumed = remember { AtomicBoolean(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission && !permissionRequested) {
            permissionRequested = true
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val mergedNamedSamples = remember(sampleCodes, namedSampleCodes, codeText) {
        val allNamed = buildList {
            namedSampleCodes.forEach { (code, name) ->
                val cleanCode = code.trim()
                if (cleanCode.isNotEmpty()) add(cleanCode to name.trim())
            }
            sampleCodes.forEach { code ->
                val cleanCode = code.trim()
                if (cleanCode.isNotEmpty() && none { it.first == cleanCode }) {
                    add(cleanCode to "")
                }
            }
        }.distinctBy { it.first }

        val q = codeText.trim().lowercase()
        val filtered = if (q.isEmpty()) {
            allNamed
        } else {
            allNamed.filter { (code, name) ->
                code.lowercase().contains(q) || name.lowercase().contains(q)
            }
        }
        filtered.take(10)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 520.dp)
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Filled.QrCodeScanner,
                            contentDescription = null,
                            tint = RoyalBlue,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "إغلاق")
                    }
                }

                // Live CameraX Preview Area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF0A1022))
                        .border(1.5.dp, RoyalBlue.copy(alpha = 0.6f), RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (hasCameraPermission && cameraError == null) {
                        val cameraController = remember(context) {
                            LifecycleCameraController(context).apply {
                                cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                                setEnabledUseCases(CameraController.IMAGE_ANALYSIS)
                            }
                        }

                        val barcodeScanner = remember {
                            val options = BarcodeScannerOptions.Builder()
                                .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
                                .build()
                            BarcodeScanning.getClient(options)
                        }

                        DisposableEffect(lifecycleOwner, cameraController, barcodeScanner) {
                            val mainExecutor = ContextCompat.getMainExecutor(context)
                            try {
                                cameraController.bindToLifecycle(lifecycleOwner)
                                cameraController.setImageAnalysisAnalyzer(
                                    mainExecutor,
                                    MlKitAnalyzer(
                                        listOf(barcodeScanner),
                                        ImageAnalysis.COORDINATE_SYSTEM_VIEW_REFERENCED,
                                        mainExecutor
                                    ) { result: MlKitAnalyzer.Result? ->
                                        val detected = result?.getValue(barcodeScanner)
                                        val raw = detected
                                            ?.firstOrNull { !it.rawValue.isNullOrBlank() }
                                            ?.rawValue
                                            ?.trim()
                                        if (!raw.isNullOrBlank() && scanConsumed.compareAndSet(false, true)) {
                                            onScanned(raw)
                                        }
                                    }
                                )
                            } catch (e: Exception) {
                                Log.w("AaishaBarcodeScanner", "Camera bind failed", e)
                                cameraError = e.localizedMessage ?: "تعذر تشغيل الكاميرا على هذا الجهاز"
                            }

                            onDispose {
                                try {
                                    cameraController.enableTorch(false)
                                    cameraController.clearImageAnalysisAnalyzer()
                                    cameraController.unbind()
                                    barcodeScanner.close()
                                } catch (_: Exception) {
                                }
                            }
                        }

                        AndroidView(
                            factory = { ctx ->
                                PreviewView(ctx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                    scaleType = PreviewView.ScaleType.FILL_CENTER
                                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                                    controller = cameraController
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        // Scanning Reticle Frame
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(100.dp)
                                .border(2.dp, AmberGold, RoundedCornerShape(12.dp))
                        )

                        // Torch Toggle Button
                        IconButton(
                            onClick = {
                                val next = !torchEnabled
                                torchEnabled = next
                                try {
                                    cameraController.enableTorch(next)
                                } catch (_: Exception) {
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                        ) {
                            Icon(
                                imageVector = if (torchEnabled) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                                contentDescription = "تشغيل الفلاش",
                                tint = if (torchEnabled) AmberGold else Color.White
                            )
                        }

                        Surface(
                            color = Color.Black.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 8.dp)
                        ) {
                            Text(
                                text = "وجّه الكاميرا نحو الباركود للقراءة التلقائية",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    } else if (!hasCameraPermission) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = null,
                                tint = AmberGold,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "مطلوب إذن الكاميرا لمسح الباركود مباشرة",
                                color = Color.White,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                                modifier = Modifier.testTag("grant_camera_permission_button")
                            ) {
                                Text("السماح بالكاميرا")
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = null,
                                tint = AmberGold,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = cameraError ?: "الكاميرا غير متاحة — استخدم الإدخال اليدوي أدناه",
                                color = Color.White,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Manual Fallback Input
                OutlinedTextField(
                    value = codeText,
                    onValueChange = { codeText = it },
                    placeholder = { Text(hint) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("barcode_scanner_input")
                )

                Text(
                    text = "اختيار سريع لباركودات الأصناف المسجلة:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    mergedNamedSamples.forEach { (code, productName) ->
                        AssistChip(
                            onClick = { onScanned(code) },
                            label = {
                                Text(
                                    text = if (productName.isNotBlank()) "$productName • $code" else code
                                )
                            },
                            border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.25f))
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("إلغاء")
                    }
                    Button(
                        onClick = {
                            val clean = codeText.trim()
                            if (clean.isNotEmpty()) onScanned(clean)
                        },
                        enabled = codeText.trim().isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("barcode_scanner_confirm_button")
                    ) {
                        Text("تأكيد الإدخال")
                    }
                }
            }
        }
    }
}
