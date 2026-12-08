package com.modabberonline.modabber

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.PermissionRequest
import android.webkit.SslErrorHandler
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ProgressBar
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private var webView: WebView? = null
    private var progressBar: ProgressBar? = null
    private var filePathCallback: ValueCallback<Array<Uri>>? = null
    private var pendingPermissionRequest: PermissionRequest? = null
    private var pendingDownload: (() -> Unit)? = null

    companion object {
        private const val WEBSITE_URL = "https://yaranekhomeini.modabberonline.com"
        private const val WEBSITE_HOST = "yaranekhomeini.modabberonline.com"
        private const val FILE_CHOOSER_REQUEST_CODE = 1001
        private const val WEB_PERMISSION_REQUEST_CODE = 2002
        private const val STORAGE_REQUEST_CODE = 2003
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = android.graphics.Color.rgb(11, 18, 32)
        window.navigationBarColor = android.graphics.Color.rgb(11, 18, 32)
        setContentView(R.layout.activity_main)

        webView = findViewById(R.id.webView)
        progressBar = findViewById(R.id.progressBar)

        setupWebView()
        setupBackNavigation()

        if (savedInstanceState == null) {
            webView?.loadUrl(WEBSITE_URL)
        } else {
            val restored = webView?.restoreState(savedInstanceState)
            if (restored == null) webView?.loadUrl(WEBSITE_URL)
        }
    }

    private fun hasPermission(permission: String): Boolean =
        ContextCompat.checkSelfPermission(this, permission) ==
            PackageManager.PERMISSION_GRANTED

    private fun handleScheme(uri: Uri): Boolean {
        return when (uri.scheme?.lowercase()) {
            "http", "https" -> false
            "tel", "mailto", "sms", "geo" -> {
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, uri))
                } catch (_: Exception) {
                    Toast.makeText(this, "باز کردن پیوند ممکن نیست", Toast.LENGTH_SHORT).show()
                }
                true
            }
            else -> true
        }
    }

    private fun isPortalOrigin(uri: Uri?): Boolean {
        val host = uri?.host?.lowercase() ?: return false
        return host == WEBSITE_HOST ||
            host == "modabberonline.com" ||
            host.endsWith(".modabberonline.com")
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        val wv = webView ?: return
        val settings = wv.settings

        settings.javaScriptEnabled = true
        settings.javaScriptCanOpenWindowsAutomatically = false
        settings.domStorageEnabled = true
        settings.databaseEnabled = true
        settings.loadsImagesAutomatically = true
        settings.blockNetworkImage = false
        settings.blockNetworkLoads = false
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true
        settings.textZoom = 100
        settings.cacheMode = WebSettings.LOAD_DEFAULT

        settings.allowFileAccess = false
        settings.allowContentAccess = true
        settings.allowFileAccessFromFileURLs = false
        settings.allowUniversalAccessFromFileURLs = false

        // Align with Yaranamooz's WebView compatibility settings.
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        settings.mediaPlaybackRequiresUserGesture = false
        settings.setSupportMultipleWindows(false)

        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(wv, true)

        wv.setBackgroundColor(android.graphics.Color.WHITE)
        wv.webViewClient = object : WebViewClient() {

            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val uri = request?.url ?: return false
                // Keep all HTTP/HTTPS redirects and identity-provider pages inside WebView.
                return handleScheme(uri)
            }

            @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
            override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                if (url.isNullOrBlank()) return false
                return handleScheme(Uri.parse(url))
            }

            override fun onPageStarted(
                view: WebView?,
                url: String?,
                favicon: android.graphics.Bitmap?
            ) {
                progressBar?.progress = 0
                progressBar?.visibility = android.view.View.VISIBLE
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                progressBar?.progress = 100
                progressBar?.visibility = android.view.View.GONE
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                if (request?.isForMainFrame == true) {
                    val description = error?.description?.toString() ?: "خطای نامشخص"
                    Toast.makeText(
                        this@MainActivity,
                        "خطا در اتصال: $description",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }

            override fun onReceivedHttpError(
                view: WebView?,
                request: WebResourceRequest?,
                errorResponse: WebResourceResponse?
            ) {
                // HTTP error responses are distinct from transport/DNS failures.
            }

            override fun onReceivedSslError(
                view: WebView?,
                handler: SslErrorHandler?,
                error: android.net.http.SslError?
            ) {
                // Do not ignore certificate errors.
                handler?.cancel()
                if (isPortalOrigin(Uri.parse(error?.url ?: ""))) {
                    Toast.makeText(
                        this@MainActivity,
                        "خطای گواهی امنیتی اتصال (SSL)",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }

        wv.webChromeClient = object : WebChromeClient() {

            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                progressBar?.progress = newProgress
                progressBar?.visibility =
                    if (newProgress >= 100) android.view.View.GONE else android.view.View.VISIBLE
            }

            override fun onPermissionRequest(request: PermissionRequest?) {
                request ?: return

                if (!isPortalOrigin(request.origin)) {
                    request.deny()
                    return
                }

                val needed = request.resources.mapNotNull { resource ->
                    when (resource) {
                        PermissionRequest.RESOURCE_VIDEO_CAPTURE -> Manifest.permission.CAMERA
                        PermissionRequest.RESOURCE_AUDIO_CAPTURE -> Manifest.permission.RECORD_AUDIO
                        else -> null
                    }
                }.distinct()

                if (needed.isEmpty()) {
                    request.deny()
                    return
                }

                val missing = needed.filterNot { hasPermission(it) }
                if (missing.isEmpty()) {
                    request.grant(request.resources)
                } else {
                    pendingPermissionRequest?.deny()
                    pendingPermissionRequest = request
                    ActivityCompat.requestPermissions(
                        this@MainActivity,
                        missing.toTypedArray(),
                        WEB_PERMISSION_REQUEST_CODE
                    )
                }
            }

            override fun onPermissionRequestCanceled(request: PermissionRequest?) {
                if (request != null && request == pendingPermissionRequest) {
                    pendingPermissionRequest = null
                }
            }

            override fun onShowFileChooser(
                view: WebView?,
                callback: ValueCallback<Array<Uri>>?,
                params: FileChooserParams?
            ): Boolean {
                filePathCallback?.onReceiveValue(null)
                filePathCallback = callback

                val intent = try {
                    params?.createIntent() ?: Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "*/*"
                    }
                } catch (_: Exception) {
                    Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "*/*"
                    }
                }

                return try {
                    startActivityForResult(
                        Intent.createChooser(intent, "انتخاب فایل"),
                        FILE_CHOOSER_REQUEST_CODE
                    )
                    true
                } catch (_: Exception) {
                    filePathCallback?.onReceiveValue(null)
                    filePathCallback = null
                    false
                }
            }
        }

        wv.setDownloadListener(
            DownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                val uri = Uri.parse(url)
                if (uri.scheme != "https" && uri.scheme != "http") return@DownloadListener

                val start = {
                    startDownload(url, userAgent, contentDisposition, mimeType)
                }

                if (
                    Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
                    !hasPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                ) {
                    pendingDownload = start
                    ActivityCompat.requestPermissions(
                        this,
                        arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE),
                        STORAGE_REQUEST_CODE
                    )
                } else {
                    start()
                }
            }
        )
    }

    private fun startDownload(
        url: String,
        userAgent: String?,
        contentDisposition: String?,
        mimeType: String?
    ) {
        try {
            val cookies = CookieManager.getInstance().getCookie(url)
            val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)

            val request = DownloadManager.Request(Uri.parse(url)).apply {
                setTitle(fileName)
                setDescription("در حال دریافت فایل از مدبر")
                if (!mimeType.isNullOrBlank()) setMimeType(mimeType)
                setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                )
                setAllowedOverRoaming(true)
                setAllowedOverMetered(true)
                if (!userAgent.isNullOrBlank()) addRequestHeader("User-Agent", userAgent)
                if (!cookies.isNullOrBlank()) addRequestHeader("Cookie", cookies)
                addRequestHeader("Referer", WEBSITE_URL)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            }

            val manager = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            manager.enqueue(request)
            Toast.makeText(this, "دریافت فایل آغاز شد: $fileName", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(this, "خطا در دریافت فایل", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    val wv = webView
                    if (wv != null && wv.canGoBack()) {
                        wv.goBack()
                    } else {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                    }
                }
            }
        )
    }

    @Deprecated("Deprecated in Android")
    @Suppress("DEPRECATION")
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        when (requestCode) {
            WEB_PERMISSION_REQUEST_CODE -> {
                val request = pendingPermissionRequest
                pendingPermissionRequest = null
                request ?: return

                val allowed = request.resources.filter { resource ->
                    when (resource) {
                        PermissionRequest.RESOURCE_VIDEO_CAPTURE ->
                            hasPermission(Manifest.permission.CAMERA)
                        PermissionRequest.RESOURCE_AUDIO_CAPTURE ->
                            hasPermission(Manifest.permission.RECORD_AUDIO)
                        else -> false
                    }
                }

                if (allowed.isEmpty()) request.deny()
                else request.grant(allowed.toTypedArray())
            }

            STORAGE_REQUEST_CODE -> {
                val action = pendingDownload
                pendingDownload = null
                if (
                    grantResults.isNotEmpty() &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED
                ) {
                    action?.invoke()
                } else {
                    Toast.makeText(this, "مجوز ذخیره‌سازی داده نشد", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    @Deprecated("Deprecated in Android")
    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != FILE_CHOOSER_REQUEST_CODE) return

        val callback = filePathCallback ?: return
        filePathCallback = null

        if (resultCode != Activity.RESULT_OK) {
            callback.onReceiveValue(null)
            return
        }

        val results: Array<Uri>? = when {
            data?.clipData != null -> {
                val clip = data.clipData!!
                Array(clip.itemCount) { index -> clip.getItemAt(index).uri }
            }
            data?.data != null -> arrayOf(data.data!!)
            else -> null
        }
        callback.onReceiveValue(results)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        webView?.saveState(outState)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        pendingPermissionRequest?.deny()
        pendingPermissionRequest = null
        pendingDownload = null

        filePathCallback?.onReceiveValue(null)
        filePathCallback = null

        webView?.let {
            it.stopLoading()
            it.webChromeClient = null
            it.webViewClient = WebViewClient()
            it.removeAllViews()
            it.destroy()
        }
        webView = null
        super.onDestroy()
    }
}
