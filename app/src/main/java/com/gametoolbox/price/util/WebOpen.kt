package com.gametoolbox.price.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent

private const val CHROME_PACKAGE = "com.android.chrome"

/**
 * 在应用内用 Chrome 打开网页：优先 Chrome Custom Tabs（页面内呈现，保留应用栈，
 * 不会跳出去切到 Chrome App），Chrome 缺失时退回系统默认浏览器或任意 Custom Tabs 实现。
 */
fun openInAppBrowser(context: Context, url: String) {
    val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return

    val chromeInstalled = runCatching {
        context.packageManager.getPackageInfo(CHROME_PACKAGE, 0)
    }.isSuccess

    val customTabIntent = runCatching {
        CustomTabsIntent.Builder()
            .setShowTitle(true)
            .setUrlBarHidingEnabled(false)
            .build()
    }.getOrNull()

    if (customTabIntent != null) {
        customTabIntent.intent.data = uri
        customTabIntent.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (chromeInstalled) {
            customTabIntent.intent.setPackage(CHROME_PACKAGE)
        }
        if (runCatching { context.startActivity(customTabIntent.intent) }.isSuccess) return
    }

    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
