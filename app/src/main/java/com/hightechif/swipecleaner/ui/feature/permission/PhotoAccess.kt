package com.hightechif.swipecleaner.ui.feature.permission

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

/** Requesting these again while access is limited lets the user pick more photos. */
val photoPermissions: Array<String> = when {
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
        Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
    )
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
    else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
}

fun hasPhotoAccess(context: Context): Boolean = photoPermissions.any { isGranted(context, it) }

/** True on Android 14+ when the user shared only selected photos. */
fun hasLimitedPhotoAccess(context: Context): Boolean =
    hasPhotoAccess(context) && !isGranted(context, photoPermissions.first())

private fun isGranted(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
