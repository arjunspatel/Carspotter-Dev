package com.example.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.model.CarSpot
import java.io.File
import java.net.URLEncoder

object SocialShareUtil {

    private const val TAG = "SocialShareUtil"

    fun createShareMessage(car: CarSpot): String {
        return "I just spotted a ${car.make} ${car.model} with Auto Spotter! #AutoSpotter #CarSpotting"
    }

    fun createDetailedShareMessage(car: CarSpot): String {
        return """
            I just spotted a ${car.year} ${car.make} ${car.model} (${car.trim}) with Auto Spotter!
            Rarity: ${car.rarityTier.label} (${car.rarityScore}/100)
            Est. Specs: ${car.horsepower} HP • 0-60 in ${car.zeroToSixtyMph}s • Top Speed ${car.topSpeedMph} MPH
            Spotted: ${car.locationName}
            #AutoSpotter #CarSpotting #${car.make.replace(" ", "")}
        """.trimIndent()
    }

    /**
     * Resolves a local photo path to a FileProvider content:// URI so other apps can read it safely
     * on Android 7.0+ without FileUriExposedException.
     */
    private fun resolveShareablePhotoUri(context: Context, photoUri: String?): Uri? {
        if (photoUri.isNullOrBlank() || photoUri.startsWith("res:")) return null
        return try {
            when {
                photoUri.startsWith("content://") -> Uri.parse(photoUri)
                else -> {
                    val filePath = if (photoUri.startsWith("file://")) {
                        Uri.parse(photoUri).path
                    } else {
                        photoUri
                    } ?: return null
                    val file = File(filePath).canonicalFile
                    val internalRoot = context.filesDir.canonicalFile
                    if (!file.exists() || !file.path.startsWith(internalRoot.path + File.separator)) {
                        Log.w(TAG, "Refusing to share missing or non-internal photo file")
                        return null
                    }
                    FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file
                    )
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed resolving shareable photo URI: ${e.message}")
            null
        }
    }

    /**
     * Share directly to X (formerly Twitter) with pre-populated message and hashtags.
     */
    fun shareToTwitter(context: Context, car: CarSpot) {
        val message = createShareMessage(car)
        val tweetUrl = "https://x.com/intent/tweet?text=" + URLEncoder.encode(message, "UTF-8")
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(tweetUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            shareGeneric(context, car)
        }
    }

    /**
     * Share to Facebook.
     */
    fun shareToFacebook(context: Context, car: CarSpot) {
        val message = createShareMessage(car)
        val fbUrl = "https://www.facebook.com/sharer/sharer.php?quote=" + URLEncoder.encode(message, "UTF-8")
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(fbUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            shareGeneric(context, car)
        }
    }

    /**
     * Share to Instagram: attaches the captured JPEG via FileProvider when available
     * (Instagram's share sheet ignores text-only intents on many versions). Falls back to
     * the system share chooser if Instagram is not installed.
     */
    fun shareToInstagram(context: Context, car: CarSpot) {
        val contentUri = resolveShareablePhotoUri(context, car.photoUri)
        val instagramIntent = Intent(Intent.ACTION_SEND).apply {
            setPackage("com.instagram.android")
            if (contentUri != null) {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                clipData = ClipData.newRawUri("Auto Spotter photo", contentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } else {
                type = "text/plain"
            }
            putExtra(Intent.EXTRA_TEXT, createShareMessage(car))
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(instagramIntent)
        } catch (_: Exception) {
            Toast.makeText(context, "Instagram app not found, opening share options", Toast.LENGTH_SHORT).show()
            shareGeneric(context, car)
        }
    }

    /**
     * System chooser (supports Messages, WhatsApp, Telegram, etc.) with FileProvider image sharing.
     */
    fun shareGeneric(context: Context, car: CarSpot) {
        val detailedText = createDetailedShareMessage(car)
        val contentUri = resolveShareablePhotoUri(context, car.photoUri)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = if (contentUri != null) "image/jpeg" else "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Auto Spotter: Spotted a ${car.make} ${car.model}!")
            putExtra(Intent.EXTRA_TEXT, detailedText)
            if (contentUri != null) {
                putExtra(Intent.EXTRA_STREAM, contentUri)
                clipData = ClipData.newRawUri("Auto Spotter photo", contentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        val chooser = Intent.createChooser(shareIntent, "Share Auto Spotter find via")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}
