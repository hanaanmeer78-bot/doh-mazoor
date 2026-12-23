package com.dohmazoor.app.auth

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.viewinterop.AndroidView
import com.dohmazoor.app.ui.theme.KaushalIqTheme

/**
 * Hosted Phone.Email SMS OTP verification WebView.
 * Uses the official Phone.Email Android JS bridge ("Android" -> sendTokenToApp).
 */
class PhoneEmailAuthActivity : ComponentActivity() {

    private var isPageLoading by mutableStateOf(true)
    private var webViewRef: WebView? = null

    @OptIn(ExperimentalMaterial3Api::class)
    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val clientId = intent.getStringExtra(EXTRA_CLIENT_ID).orEmpty().trim()
        if (clientId.isBlank()) {
            setResult(Activity.RESULT_CANCELED)
            finish()
            return
        }

        val deviceId = Settings.Secure.getString(contentResolver, Settings.Secure.ANDROID_ID).orEmpty()
        val authUrl = Uri.Builder()
            .scheme("https")
            .authority("auth.phone.email")
            .appendPath("log-in")
            .appendQueryParameter("client_id", clientId)
            .appendQueryParameter("auth_type", "1")
            .appendQueryParameter("device", deviceId)
            .build()
            .toString()

        setContent {
            KaushalIqTheme {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { Text("Verify Mobile (SMS OTP)", fontWeight = FontWeight.Bold) },
                            navigationIcon = {
                                IconButton(onClick = {
                                    setResult(Activity.RESULT_CANCELED)
                                    finish()
                                }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                                }
                            }
                        )
                    }
                ) { padding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                    ) {
                        if (isPageLoading) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                        Box(modifier = Modifier.fillMaxSize()) {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { ctx ->
                                    WebView(ctx).apply {
                                        settings.javaScriptEnabled = true
                                        settings.domStorageEnabled = true
                                        settings.allowFileAccess = false
                                        settings.allowContentAccess = false
                                        settings.javaScriptCanOpenWindowsAutomatically = false
                                        addJavascriptInterface(PhoneEmailJsBridge(this@PhoneEmailAuthActivity), "Android")
                                        webViewClient = object : WebViewClient() {
                                            override fun shouldOverrideUrlLoading(
                                                view: WebView,
                                                request: WebResourceRequest
                                            ): Boolean {
                                                val host = request.url.host.orEmpty().lowercase()
                                                return !(request.url.scheme == "https" &&
                                                    (host == "phone.email" || host.endsWith(".phone.email")))
                                            }

                                            override fun onPageFinished(view: WebView, url: String?) {
                                                isPageLoading = false
                                            }
                                        }
                                        loadUrl(authUrl)
                                        webViewRef = this
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        webViewRef?.apply {
            removeJavascriptInterface("Android")
            stopLoading()
            destroy()
        }
        webViewRef = null
        super.onDestroy()
    }

    class PhoneEmailJsBridge(private val activity: Activity) {
        @JavascriptInterface
        fun sendTokenToApp(data: String) {
            val clean = data.trim()
            if (clean.isBlank()) return
            activity.runOnUiThread {
                val result = Intent().putExtra(EXTRA_ACCESS_TOKEN, clean)
                activity.setResult(Activity.RESULT_OK, result)
                activity.finish()
            }
        }
    }

    companion object {
        const val EXTRA_CLIENT_ID = "phone_email_client_id"
        const val EXTRA_ACCESS_TOKEN = "access_token"

        fun createIntent(context: Context, clientId: String): Intent =
            Intent(context, PhoneEmailAuthActivity::class.java)
                .putExtra(EXTRA_CLIENT_ID, clientId)
    }
}
