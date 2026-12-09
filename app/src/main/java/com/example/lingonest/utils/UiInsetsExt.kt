package com.example.lingonest.utils

import android.app.Activity
import android.graphics.Color
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlin.math.roundToInt

fun View.applyTopSystemBarPadding(extraTopDp: Int = 0) {
    val initialTop = paddingTop
    val extraTopPx = (extraTopDp * resources.displayMetrics.density).roundToInt()

    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val topInset = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        ).top
        view.setPadding(
            view.paddingLeft,
            initialTop + topInset + extraTopPx,
            view.paddingRight,
            view.paddingBottom
        )
        insets
    }
    requestApplyInsetsWhenAttached()
}

fun View.applyBottomSystemBarPadding(extraBottomDp: Int = 0) {
    val initialBottom = paddingBottom
    val extraBottomPx = (extraBottomDp * resources.displayMetrics.density).roundToInt()

    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val bottomInset = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
        view.setPadding(
            view.paddingLeft,
            view.paddingTop,
            view.paddingRight,
            initialBottom + bottomInset + extraBottomPx
        )
        insets
    }
    requestApplyInsetsWhenAttached()
}

fun View.applyBottomImeAndNavBarPadding(extraBottomDp: Int = 0) {
    val initialBottom = paddingBottom
    val extraBottomPx = (extraBottomDp * resources.displayMetrics.density).roundToInt()

    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val bottomInset = insets.getInsets(
            WindowInsetsCompat.Type.navigationBars() or WindowInsetsCompat.Type.ime()
        ).bottom
        view.setPadding(
            view.paddingLeft,
            view.paddingTop,
            view.paddingRight,
            initialBottom + bottomInset + extraBottomPx
        )
        insets
    }
    requestApplyInsetsWhenAttached()
}

fun Activity.setStatusBarIconStyle(isLightBackground: Boolean) {
    @Suppress("DEPRECATION")
    window.statusBarColor = Color.TRANSPARENT
    WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars =
        isLightBackground
}

private fun View.requestApplyInsetsWhenAttached() {
    if (isAttachedToWindow) {
        ViewCompat.requestApplyInsets(this)
    } else {
        addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                v.removeOnAttachStateChangeListener(this)
                ViewCompat.requestApplyInsets(v)
            }

            override fun onViewDetachedFromWindow(v: View) = Unit
        })
    }
}
