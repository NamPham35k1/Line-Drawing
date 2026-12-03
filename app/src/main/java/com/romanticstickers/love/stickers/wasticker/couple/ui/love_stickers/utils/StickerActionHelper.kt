package com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.utils

import android.app.Activity
import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.bumptech.glide.Glide
import com.romanticstickers.love.stickers.wasticker.couple.ads.AdsHelper
import com.romanticstickers.love.stickers.wasticker.couple.base.BaseActivity
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.model.StickerItem
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.model.StickerPack
import com.romanticstickers.love.stickers.wasticker.couple.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object StickerActionHelper {

    fun drawableToBitmap(context: Context, imageRes: Int): Bitmap? {
        val drawable = ContextCompat.getDrawable(context, imageRes) ?: return null
        if (drawable is BitmapDrawable) {
            return drawable.bitmap
        }
        val bitmap = Bitmap.createBitmap(
            drawable.intrinsicWidth.coerceAtLeast(1),
            drawable.intrinsicHeight.coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    private suspend fun getStickerBitmap(context: Context, imageUrl: String?, imageRes: Int): Bitmap? {
        val appContext = context.applicationContext
        return withContext(Dispatchers.IO) {
            if (!imageUrl.isNullOrEmpty()) {
                try {
                    return@withContext Glide.with(appContext)
                        .asBitmap()
                        .load(imageUrl)
                        .submit()
                        .get()
                } catch (e: Exception) {
                    e.printStackTrace()
                    return@withContext null
                }
            }
            drawableToBitmap(appContext, imageRes)
        }
    }

    private suspend fun saveStickerToCache(
        context: Context,
        imageUrl: String?,
        imageRes: Int,
        fileName: String = "sticker_${System.currentTimeMillis()}.png"
    ): File? {
        val bitmap = getStickerBitmap(context, imageUrl, imageRes) ?: return null
        val appContext = context.applicationContext
        return withContext(Dispatchers.IO) {
            val cacheDir = File(appContext.cacheDir, "stickers").apply { if (!exists()) mkdirs() }
            val cacheFile = File(cacheDir, fileName)
            try {
                FileOutputStream(cacheFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                cacheFile
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
    }

    private fun buildShareClipData(uris: List<Uri>): ClipData? {
        val first = uris.firstOrNull() ?: return null
        val clipData = ClipData.newRawUri("stickers", first)
        for (i in 1 until uris.size) {
            clipData.addItem(ClipData.Item(uris[i]))
        }
        return clipData
    }

    private fun showLoadingIfPossible(context: Context) {
        val activity = context as? BaseActivity<*, *> ?: return
        if (!activity.isFinishing && !activity.isDestroyed) {
            activity.showLoading()
        }
    }

    private fun hideLoadingIfPossible(context: Context) {
        val activity = context as? BaseActivity<*, *> ?: return
        if (!activity.isFinishing && !activity.isDestroyed) {
            activity.hideLoading()
        }
    }

    private fun dismissAppOpenIfPossible(context: Context) {
        (context as? Activity)?.let { AdsHelper.dismissAppOpen(it) }
    }

    fun shareSticker(context: Context, sticker: StickerItem) {
        val appContext = context.applicationContext
        showLoadingIfPossible(context)
        CoroutineScope(Dispatchers.Main).launch {
            val file = saveStickerToCache(appContext, sticker.imageUrl, sticker.imageRes)
            hideLoadingIfPossible(context)
            if (file == null) {
                Toast.makeText(appContext, R.string.sticker_save_failed, Toast.LENGTH_SHORT).show()
                return@launch
            }
            val uri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = buildShareClipData(listOf(uri))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            dismissAppOpenIfPossible(context)
            val chooser = Intent.createChooser(intent, appContext.getString(R.string.share_sticker)).apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
        }
    }

    fun shareStickerPack(context: Context, pack: StickerPack) {
        val appContext = context.applicationContext
        showLoadingIfPossible(context)
        CoroutineScope(Dispatchers.Main).launch {
            val uris = withContext(Dispatchers.IO) {
                val list = ArrayList<Uri>()
                pack.stickers.take(5).forEachIndexed { idx, item ->
                    val file = saveStickerToCache(appContext, item.imageUrl, item.imageRes, "pack_${pack.id}_$idx.png")
                    file?.let {
                        val uri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", it)
                        list.add(uri)
                    }
                }
                list
            }
            hideLoadingIfPossible(context)
            if (uris.isEmpty()) {
                Toast.makeText(appContext, R.string.sticker_save_failed, Toast.LENGTH_SHORT).show()
                return@launch
            }
            val intent = if (uris.size == 1) {
                Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uris[0])
                }
            } else {
                Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = "image/png"
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                }
            }
            intent.clipData = buildShareClipData(uris)
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            intent.putExtra(Intent.EXTRA_TEXT, "Check out ${pack.title} stickers from Love Stickers!")
            dismissAppOpenIfPossible(context)
            val chooser = Intent.createChooser(intent, appContext.getString(R.string.share)).apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
        }
    }

    fun downloadSticker(context: Context, sticker: StickerItem) {
        val appContext = context.applicationContext
        showLoadingIfPossible(context)
        CoroutineScope(Dispatchers.Main).launch {
            val success = withContext(Dispatchers.IO) {
                val bitmap = getStickerBitmap(appContext, sticker.imageUrl, sticker.imageRes) ?: return@withContext false
                val fileName = "love_sticker_${System.currentTimeMillis()}.png"
                saveBitmapToGallery(appContext, bitmap, fileName)
            }
            hideLoadingIfPossible(context)
            if (success) {
                Toast.makeText(appContext, R.string.sticker_saved, Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(appContext, R.string.sticker_save_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun downloadStickerPack(context: Context, pack: StickerPack) {
        val appContext = context.applicationContext
        showLoadingIfPossible(context)
        CoroutineScope(Dispatchers.Main).launch {
            val successCount = withContext(Dispatchers.IO) {
                var count = 0
                pack.stickers.forEachIndexed { idx, item ->
                    val bitmap = getStickerBitmap(appContext, item.imageUrl, item.imageRes) ?: return@forEachIndexed
                    val fileName = "love_${pack.id}_${idx + 1}_${System.currentTimeMillis()}.png"
                    if (saveBitmapToGallery(appContext, bitmap, fileName)) {
                        count++
                    }
                }
                count
            }
            hideLoadingIfPossible(context)
            if (successCount > 0) {
                Toast.makeText(appContext, R.string.stickers_saved, Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(appContext, R.string.sticker_save_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private suspend fun saveBitmapToGallery(context: Context, bitmap: Bitmap, fileName: String): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                        put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/LoveStickers")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        ?: return@withContext false
                    try {
                        val written = resolver.openOutputStream(uri)?.use { os ->
                            bitmap.compress(Bitmap.CompressFormat.PNG, 100, os)
                        } ?: false
                        if (!written) {
                            resolver.delete(uri, null, null)
                            return@withContext false
                        }
                        values.clear()
                        values.put(MediaStore.Images.Media.IS_PENDING, 0)
                        resolver.update(uri, values, null, null)
                        true
                    } catch (e: Exception) {
                        resolver.delete(uri, null, null)
                        throw e
                    }
                } else {
                    @Suppress("DEPRECATION")
                    val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                    val loveDir = File(picturesDir, "LoveStickers").apply { if (!exists()) mkdirs() }
                    val file = File(loveDir, fileName)
                    FileOutputStream(file).use { os ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, os)
                    }
                    MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf("image/png"), null)
                    true
                }
            } catch (e: Exception) {
                e.printStackTrace()
                false
            }
        }
    }

    fun addToWhatsApp(context: Context, sticker: StickerItem?, pack: StickerPack?) {
        val pm = context.packageManager
        val targetPackage = when {
            isPackageInstalled("com.whatsapp", pm) -> "com.whatsapp"
            isPackageInstalled("com.whatsapp.w4b", pm) -> "com.whatsapp.w4b"
            else -> null
        }

        if (targetPackage == null) {
            Toast.makeText(context.applicationContext, context.getString(R.string.whatsapp_not_installed), Toast.LENGTH_SHORT).show()
            openPlayStore(context, "com.whatsapp")
            return
        }

        sendStickersToPackage(
            context = context,
            targetPackage = targetPackage,
            sticker = sticker,
            pack = pack,
            prefix = "whatsapp",
            fallbackErrorRes = R.string.whatsapp_not_installed
        )
    }

    fun addToTelegram(context: Context, sticker: StickerItem?, pack: StickerPack?) {
        val pm = context.packageManager
        val telegramPackages = listOf("org.telegram.messenger", "org.telegram.messenger.web", "org.telegram.plus")
        val targetPackage = telegramPackages.firstOrNull { isPackageInstalled(it, pm) }

        if (targetPackage == null) {
            Toast.makeText(context.applicationContext, context.getString(R.string.telegram_not_installed), Toast.LENGTH_SHORT).show()
            openPlayStore(context, "org.telegram.messenger")
            return
        }

        sendStickersToPackage(
            context = context,
            targetPackage = targetPackage,
            sticker = sticker,
            pack = pack,
            prefix = "telegram",
            fallbackErrorRes = R.string.telegram_not_installed
        )
    }

    private fun sendStickersToPackage(
        context: Context,
        targetPackage: String,
        sticker: StickerItem?,
        pack: StickerPack?,
        prefix: String,
        fallbackErrorRes: Int
    ) {
        val appContext = context.applicationContext
        showLoadingIfPossible(context)
        CoroutineScope(Dispatchers.Main).launch {
            val uris = withContext(Dispatchers.IO) {
                val itemsToSend = if (sticker != null) {
                    listOf(sticker)
                } else {
                    pack?.stickers?.take(10).orEmpty()
                }
                val result = ArrayList<Uri>()
                itemsToSend.forEachIndexed { idx, item ->
                    val file = saveStickerToCache(
                        appContext,
                        item.imageUrl,
                        item.imageRes,
                        "${prefix}_sticker_${System.currentTimeMillis()}_$idx.png"
                    )
                    file?.let {
                        val uri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", it)
                        result.add(uri)
                    }
                }
                result
            }
            hideLoadingIfPossible(context)

            if (uris.isEmpty()) {
                Toast.makeText(appContext, R.string.sticker_save_failed, Toast.LENGTH_SHORT).show()
                return@launch
            }

            val intent = if (uris.size == 1) {
                Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uris[0])
                }
            } else {
                Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = "image/png"
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                }
            }
            intent.setPackage(targetPackage)
            intent.clipData = buildShareClipData(uris)
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

            try {
                dismissAppOpenIfPossible(context)
                context.startActivity(intent)
            } catch (_: Exception) {
                Toast.makeText(appContext, appContext.getString(fallbackErrorRes), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun isPackageInstalled(packageName: String, packageManager: PackageManager): Boolean {
        return try {
            packageManager.getPackageInfo(packageName, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    private fun openPlayStore(context: Context, packageName: String) {
        dismissAppOpenIfPossible(context)
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$packageName")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
