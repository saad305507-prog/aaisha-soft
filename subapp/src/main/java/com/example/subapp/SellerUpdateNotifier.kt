package com.example.subapp

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File

sealed interface ApkInstallOutcome {
    data object LaunchedInstaller : ApkInstallOutcome
    data class NeedInstallUnknownSourcesPermission(val settingsIntent: Intent) : ApkInstallOutcome
    data class Failed(val reason: String) : ApkInstallOutcome
}

object SellerUpdateNotifier {
    private const val CHANNEL_UPDATES = "aaisha_seller_updates_v1"
    private const val CHANNEL_ALERTS = "aaisha_seller_alerts_v1"

    const val EXTRA_OPEN_NOTIF_OPTIONS = "extra_open_notif_options"
    const val EXTRA_NOTIF_TYPE = "extra_notif_type"
    const val EXTRA_NOTIF_TITLE = "extra_notif_title"
    const val EXTRA_NOTIF_DETAIL = "extra_notif_detail"
    const val EXTRA_VERSION_NAME = "extra_version_name"
    const val EXTRA_SUGGEST_CLOSE_APP = "extra_suggest_close_app"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_UPDATES,
                "تحديثات التطبيق الفرعي",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تنبيهات توفر وتثبيت حزم التحديث وخيارات إغلاق التطبيق بعد التحديث"
            }
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ALERTS,
                "تنبيهات الإدارة والرسائل",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تنبيهات اللاسلكي والرسائل الفورية من التطبيق الرئيسي"
            }
        )
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else true
    }

    fun showUpdateAvailableNotification(
        context: Context,
        versionCode: Int,
        versionName: String,
        notes: String
    ) {
        postInteractiveNotification(
            context = context,
            channelId = CHANNEL_UPDATES,
            notificationId = 5100 + (versionCode % 100),
            type = "update",
            title = "تحديث متاح للتطبيق الفرعي ($versionName)",
            detail = notes.ifBlank { "اضغط لتثبيت حزمة التحديث (.apk) أو عرض خيارات إغلاق التطبيق بعد التثبيت." },
            versionName = versionName,
            suggestCloseApp = false
        )
    }

    fun showPostInstallClosePromptNotification(
        context: Context,
        versionName: String
    ) {
        postInteractiveNotification(
            context = context,
            channelId = CHANNEL_UPDATES,
            notificationId = 5201,
            type = "post_install",
            title = "إتمام التحديث الكامل الصحيح ($versionName)",
            detail = "اضغط هنا لفتح خيارات إغلاق التطبيق بالكامل بعد تثبيت حزمة التحديث.",
            versionName = versionName,
            suggestCloseApp = true
        )
    }

    fun showMasterAlertNotification(
        context: Context,
        message: String
    ) {
        postInteractiveNotification(
            context = context,
            channelId = CHANNEL_ALERTS,
            notificationId = 5300 + (System.currentTimeMillis() % 100).toInt(),
            type = "alert",
            title = "تنبيه فوري من التطبيق الرئيسي",
            detail = message,
            versionName = "",
            suggestCloseApp = false
        )
    }

    private fun postInteractiveNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        type: String,
        title: String,
        detail: String,
        versionName: String,
        suggestCloseApp: Boolean
    ) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_NOTIF_OPTIONS, true)
            putExtra(EXTRA_NOTIF_TYPE, type)
            putExtra(EXTRA_NOTIF_TITLE, title)
            putExtra(EXTRA_NOTIF_DETAIL, detail)
            putExtra(EXTRA_VERSION_NAME, versionName)
            putExtra(EXTRA_SUGGEST_CLOSE_APP, suggestCloseApp)
        }

        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or
            (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
        val pendingIntent = PendingIntent.getActivity(context, notificationId, intent, pendingFlags)

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle(title)
            .setContentText(detail)
            .setStyle(NotificationCompat.BigTextStyle().bigText(detail))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        }
    }

    fun getUpdateCacheFile(context: Context, fileName: String = "aaisha_seller_update.apk"): File {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        return File(dir, fileName)
    }

    fun copyPickedApkToCache(context: Context, sourceUri: Uri): File? {
        return runCatching {
            val dest = getUpdateCacheFile(context, "picked_seller_update.apk")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            if (dest.length() <= 0L) null else dest
        }.getOrNull()
    }

    fun launchApkInstaller(context: Context, apkFile: File): ApkInstallOutcome {
        if (!apkFile.exists() || apkFile.length() <= 0L) {
            return ApkInstallOutcome.Failed("ملف حزمة التحديث غير موجود أو فارغ")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return ApkInstallOutcome.NeedInstallUnknownSourcesPermission(settingsIntent)
        }
        return runCatching {
            val authority = "${context.packageName}.fileprovider"
            val apkUri = FileProvider.getUriForFile(context, authority, apkFile)
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            ApkInstallOutcome.LaunchedInstaller
        }.getOrElse { err ->
            ApkInstallOutcome.Failed(err.localizedMessage ?: "تعذر فتح مثبّت حزم أندرويد")
        }
    }
}
