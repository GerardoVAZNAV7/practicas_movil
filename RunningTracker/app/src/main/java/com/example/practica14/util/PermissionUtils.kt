package com.example.practica14.util

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap

fun Context.hasPermission(permission: String): Boolean =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

fun Context.hasFineLocation(): Boolean = hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)
fun Context.hasCoarseLocation(): Boolean = hasPermission(Manifest.permission.ACCESS_COARSE_LOCATION)

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * RETO Fase 1: OSMdroid exige Bitmap, asi que convertimos un Drawable vectorial a mapa de bits.
 */
fun vectorToBitmap(context: Context, @DrawableRes resId: Int, sizePx: Int): Bitmap {
    val drawable = requireNotNull(ContextCompat.getDrawable(context, resId)) {
        "Drawable $resId no encontrado"
    }
    return drawable.toBitmap(sizePx, sizePx)
}
