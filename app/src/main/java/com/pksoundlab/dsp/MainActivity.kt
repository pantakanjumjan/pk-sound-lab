package com.pksoundlab.dsp

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import org.json.JSONObject

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Request notification permission on Android 13+ for Foreground Service banner
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    100
                )
            }
        }

        // Auto-start Live Global DSP Service
        DspAudioService.start(this)

        webView = WebView(this).apply {
            setBackgroundColor(0xFF050810.toInt())
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.cacheMode = WebSettings.LOAD_DEFAULT
            webViewClient = WebViewClient()
            webChromeClient = WebChromeClient()
            addJavascriptInterface(DspBridge(), "PKAndroidDSP")
            loadUrl("file:///android_asset/index.html")
        }
        setContentView(webView)
    }

    inner class DspBridge {
        @JavascriptInterface
        fun applyState(json: String): Boolean {
            return DspEngine.applyStateJson(json)
        }

        @JavascriptInterface
        fun startService(): Boolean {
            DspAudioService.start(this@MainActivity)
            return DspEngine.attachGlobal()
        }

        @JavascriptInterface
        fun stopService(): Boolean {
            DspAudioService.stop(this@MainActivity)
            return true
        }

        @JavascriptInterface
        fun getStatus(): String {
            return JSONObject().apply {
                put("attached", DspEngine.isAttached)
                put("error", DspEngine.lastError)
                put("sdk", Build.VERSION.SDK_INT)
            }.toString()
        }
    }
}
