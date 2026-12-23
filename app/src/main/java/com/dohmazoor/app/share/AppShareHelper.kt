package com.dohmazoor.app.share

import android.content.Context
import android.content.Intent

/**
 * Builds viral invite copy and dispatches one-tap WhatsApp (or system share sheet)
 * intents so users can share DOH MAZOOR and worker Digital ID cards effortlessly.
 */
object AppShareHelper {

    const val APP_NAME = "DOH MAZOOR"
    const val APP_DOWNLOAD_URL = "https://hanaanmeer78-bot.github.io/doh-mazoor/"
    private const val WHATSAPP_PACKAGE = "com.whatsapp"
    private const val WHATSAPP_BUSINESS_PACKAGE = "com.whatsapp.w4b"

    fun buildInviteMessage(hindi: Boolean = false, workerCount: Int = 0): String {
        val countLineEn = if (workerCount > 0) {
            "Already listing $workerCount local skilled workers."
        } else {
            "Find or list masons, electricians, plumbers, barbers, carpenters, painters, tailors & mechanics."
        }
        val countLineHi = if (workerCount > 0) {
            "अभी $workerCount स्थानीय कारीगर जुड़े हुए हैं।"
        } else {
            "राजमिस्त्री, बिजली मिस्त्री, प्लंबर, नाई, बढ़ई, पेंटर, दर्जी और मैकेनिक सीधे खोजें या जोड़ें।"
        }
        return if (hindi) {
            buildString {
                appendLine("$APP_NAME — कश्मीर और अपने शहर के भरोसेमंद कारीगर खोजें")
                appendLine(countLineHi)
                appendLine()
                appendLine("• सीधे कॉल करें या बुक करें")
                appendLine("• कश्मीर कारीगर, डॉक्टर, इंजीनियर और नज़दीकी जगहें")
                appendLine("• बिना स्मार्टफोन वाले कारीगर की प्रोफ़ाइल 30 सेकंड में बनाएँ")
                appendLine()
                append("मुफ़्त Android ऐप डाउनलोड करें: $APP_DOWNLOAD_URL")
            }
        } else {
            buildString {
                appendLine("$APP_NAME — Trusted Local Skilled Workers & Kashmir Directory")
                appendLine(countLineEn)
                appendLine()
                appendLine("• One-tap call & booking requests")
                appendLine("• Srinagar artisans, doctors, engineers & best-rated nearby places")
                appendLine("• Build a Digital ID card for any worker without a smartphone in 30s")
                appendLine()
                append("Download free for Android: $APP_DOWNLOAD_URL")
            }
        }
    }

    /**
     * Tries WhatsApp, then WhatsApp Business, and gracefully falls back to the Android
     * system share chooser if neither app is installed.
     */
    fun shareOnWhatsApp(
        context: Context,
        message: String,
        fallbackChooserTitle: String = "Share $APP_NAME"
    ): Boolean {
        val targets = listOf(WHATSAPP_PACKAGE, WHATSAPP_BUSINESS_PACKAGE)
        for (pkg in targets) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                setPackage(pkg)
                putExtra(Intent.EXTRA_TEXT, message)
            }
            if (runCatching { context.startActivity(intent) }.isSuccess) {
                return true
            }
        }
        return shareViaChooser(context, message, fallbackChooserTitle)
    }

    fun shareViaChooser(
        context: Context,
        message: String,
        chooserTitle: String = "Share $APP_NAME"
    ): Boolean {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        val chooser = Intent.createChooser(shareIntent, chooserTitle)
        return runCatching { context.startActivity(chooser) }.isSuccess
    }
}
