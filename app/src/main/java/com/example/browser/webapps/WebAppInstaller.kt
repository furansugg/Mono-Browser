package com.example.browser.webapps

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.browser.storage.WebAppEntity
import java.io.File
import java.io.FileOutputStream

object WebAppInstaller {
    const val EXTRA_WEB_APP_ID = "mono_web_app_id"
    const val EXTRA_WEB_APP_URL = "mono_web_app_url"
    const val EXTRA_WEB_APP_TITLE = "mono_web_app_title"
    const val EXTRA_WEB_APP_PROFILE_ID = "mono_web_app_profile_id"
    const val EXTRA_WEB_APP_MODE = "mono_web_app_mode"

    fun shortcutIdFor(webAppId: String): String = "mono_webapp_$webAppId"

    fun saveIconToStorage(
        context: Context,
        webAppId: String,
        title: String,
        favicon: Bitmap?,
    ): String {
        val dir = File(context.filesDir, "webapps").apply { mkdirs() }
        val file = File(dir, "$webAppId.png")
        val rendered = renderLauncherBitmap(title, favicon)
        FileOutputStream(file).use { out ->
            rendered.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        return file.absolutePath
    }

    fun loadIconBitmap(path: String?, fallbackTitle: String): Bitmap {
        if (!path.isNullOrBlank()) {
            val file = File(path)
            if (file.exists()) {
                BitmapFactory.decodeFile(path)?.let { return it }
            }
        }
        return renderLauncherBitmap(fallbackTitle, null)
    }

    fun pinToHomeScreen(context: Context, webApp: WebAppEntity): Boolean {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            return false
        }
        val iconBitmap = loadIconBitmap(webApp.iconPath, webApp.title)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = Uri.parse(webApp.url)
            putExtra(EXTRA_WEB_APP_MODE, true)
            putExtra(EXTRA_WEB_APP_ID, webApp.id)
            putExtra(EXTRA_WEB_APP_URL, webApp.url)
            putExtra(EXTRA_WEB_APP_TITLE, webApp.title)
            putExtra(EXTRA_WEB_APP_PROFILE_ID, webApp.profileId)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }

        val info = ShortcutInfoCompat.Builder(context, shortcutIdFor(webApp.id))
            .setShortLabel(webApp.title.ifBlank { "Web App" }.take(24))
            .setLongLabel(webApp.title.ifBlank { webApp.url }.take(60))
            .setIcon(IconCompat.createWithBitmap(iconBitmap))
            .setIntent(launchIntent)
            .build()

        return ShortcutManagerCompat.requestPinShortcut(context, info, null)
    }

    fun removeShortcut(context: Context, webApp: WebAppEntity) {
        runCatching {
            ShortcutManagerCompat.disableShortcuts(
                context,
                listOf(shortcutIdFor(webApp.id)),
                "Web App removed from Mono Browser",
            )
        }
        webApp.iconPath?.let { path ->
            runCatching { File(path).delete() }
        }
    }

    private fun renderLauncherBitmap(title: String, favicon: Bitmap?): Bitmap {
        val size = 192
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#181818")
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#383838")
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        val rect = RectF(4f, 4f, size - 4f, size - 4f)
        canvas.drawRoundRect(rect, 44f, 44f, bgPaint)
        canvas.drawRoundRect(rect, 44f, 44f, borderPaint)

        if (favicon != null && favicon.width >= 16 && favicon.height >= 16) {
            val pad = 34f
            val dst = RectF(pad, pad, size - pad, size - pad)
            canvas.drawBitmap(favicon, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
        } else {
            val letter = title.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "W"
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 86f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val y = size / 2f - (textPaint.descent() + textPaint.ascent()) / 2f
            canvas.drawText(letter, size / 2f, y, textPaint)
        }
        return bmp
    }
}
