package com.example.ui.components

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.data.model.AaishaProduct

object AaishaStockAlertNotifier {

    private const val CHANNEL_ID = "aaisha_low_stock_channel"
    private const val CHANNEL_OPS_ID = "aaisha_subapp_ops_channel"
    private const val NOTIFICATION_ID = 4401

    const val EXTRA_NOTIF_ACTION_TYPE = "extra_notif_action_type"
    const val EXTRA_NOTIF_TITLE = "extra_notif_title"
    const val EXTRA_NOTIF_DETAIL = "extra_notif_detail"
    const val EXTRA_NOTIF_REF_ID = "extra_notif_ref_id"
    const val EXTRA_NOTIF_TARGET_SCREEN = "extra_notif_target_screen"

    private var lastAlertSignature: String = ""

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "تنبيهات نقص المخزون",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "إشعارات فورية عند وصول رصيد أي صنف للحد الأدنى أو نفاده"
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
            if (manager.getNotificationChannel(CHANNEL_OPS_ID) == null) {
                val opsChannel = NotificationChannel(
                    CHANNEL_OPS_ID,
                    "إشعارات وعمليات التطبيق الفرعي",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "تنبيهات فورية بالفواتير والمشتريات والرسائل الواردة من البائعين مع فتح الخيارات المطلوبة"
                    enableVibration(true)
                }
                manager.createNotificationChannel(opsChannel)
            }
        }
    }

    fun notifySubAppOperation(
        context: Context,
        actionType: String,
        title: String,
        detail: String,
        refId: String = "",
        targetScreen: String = "sub_app"
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_NOTIF_ACTION_TYPE, actionType)
            putExtra(EXTRA_NOTIF_TITLE, title)
            putExtra(EXTRA_NOTIF_DETAIL, detail)
            putExtra(EXTRA_NOTIF_REF_ID, refId)
            putExtra(EXTRA_NOTIF_TARGET_SCREEN, targetScreen)
        }
        val reqCode = 5500 + ((System.currentTimeMillis() / 100L) % 900L).toInt()
        val pendingIntent = PendingIntent.getActivity(
            context,
            reqCode,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_OPS_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(detail)
            .setStyle(NotificationCompat.BigTextStyle().bigText(detail))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(reqCode, notification)
        }
    }

    fun notifyLowStockProducts(
        context: Context,
        lowStockProducts: List<AaishaProduct>,
        forceNotify: Boolean = false
    ) {
        if (lowStockProducts.isEmpty()) {
            lastAlertSignature = ""
            return
        }
        val signature = lowStockProducts
            .sortedBy { it.id }
            .joinToString("|") { "${it.id}:${it.quantity.toInt()}:${it.minQuantity.toInt()}" }

        if (!forceNotify && signature == lastAlertSignature) return
        if (!hasNotificationPermission(context)) return

        lastAlertSignature = signature
        ensureChannel(context)

        val outOfStockCount = lowStockProducts.count { it.quantity <= 0.0 }
        val title = if (outOfStockCount > 0) {
            "تنبيه مخزون: ${lowStockProducts.size} صنف ($outOfStockCount نفذ)"
        } else {
            "تنبيه نقص مخزون: ${lowStockProducts.size} صنف وصل للحد الأدنى"
        }

        val summaryLines = lowStockProducts.take(6).joinToString("\n") { prod ->
            val statusWord = if (prod.quantity <= 0.0) "نفذ" else "متاح ${formatQty(prod.quantity)} / حد ${formatQty(prod.minQuantity)}"
            "• ${prod.name}: $statusWord"
        } + if (lowStockProducts.size > 6) "\n... والمزيد (${lowStockProducts.size - 6} صنف)" else ""

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_NOTIF_ACTION_TYPE, "low_stock")
            putExtra(EXTRA_NOTIF_TITLE, title)
            putExtra(EXTRA_NOTIF_DETAIL, summaryLines)
            putExtra(EXTRA_NOTIF_TARGET_SCREEN, "inventory")
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            101,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setContentTitle(title)
            .setContentText(lowStockProducts.firstOrNull()?.name ?: "راجع نواقص المخزون")
            .setStyle(NotificationCompat.BigTextStyle().bigText(summaryLines))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }
}
