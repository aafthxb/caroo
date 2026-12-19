package com.caroo.vehiclestudio.ui.screens.customizer

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.util.Base64
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import com.caroo.vehiclestudio.BuildConfig
import com.caroo.vehiclestudio.ui.theme.AccentPrimary
import com.caroo.vehiclestudio.ui.theme.BorderSubtle
import com.caroo.vehiclestudio.ui.theme.CanvasBg
import com.caroo.vehiclestudio.ui.theme.JetBrainsMonoFamily
import com.caroo.vehiclestudio.ui.theme.OnAccent
import com.caroo.vehiclestudio.ui.theme.StatusError
import com.caroo.vehiclestudio.ui.theme.SurfaceCard
import com.caroo.vehiclestudio.ui.theme.TextMuted
import com.caroo.vehiclestudio.ui.theme.TextPrimary
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CustomizerWebViewScreen(
    baseUrl: String,
    vehicleId: String,
    sourceType: String,
    buildId: String?,
    authToken: String,
    userId: String,
    onBuildSaved: (String) -> Unit,
    onAuthExpired: () -> Unit,
    onCheckForUpdates: () -> Unit = {},
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val safeTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding().value.toInt()
    val safeBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding().value.toInt()

    val targetUrl = remember(baseUrl, vehicleId, sourceType, buildId) {
        buildString {
            append(baseUrl.trimEnd('/'))
            append("/customizer/")
            append(vehicleId)
            append("?source=")
            append(sourceType)
            if (!buildId.isNullOrBlank()) {
                append("&buildId=")
                append(buildId)
            }
        }
    }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isViewerReady by remember { mutableStateOf(false) }
    var isDirty by remember { mutableStateOf(false) }
    var showUnsavedDialog by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }

    val initPayloadJs = remember(authToken, userId, vehicleId, buildId, sourceType, safeTopDp, safeBottomDp) {
        val obj = JSONObject().apply {
            put("authToken", authToken)
            put("userId", userId)
            put("vehicleId", vehicleId)
            if (buildId.isNullOrBlank()) {
                put("buildId", JSONObject.NULL)
            } else {
                put("buildId", buildId)
            }
            put("sourceType", sourceType)
            put("safeAreaTop", safeTopDp)
            put("safeAreaBottom", safeBottomDp)
            put("appVersion", BuildConfig.VERSION_NAME)
        }
        "window.__VEHICLE_STUDIO_INIT__ = $obj;"
    }

    // Silent auth token refresh -> push to window.VehicleStudioBridge.updateAuthToken(...)
    LaunchedEffect(authToken, isViewerReady) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (isViewerReady && loadError == null) {
            val escapedToken = JSONObject.quote(authToken)
            wv.evaluateJavascript(
                "window.VehicleStudioBridge && window.VehicleStudioBridge.updateAuthToken($escapedToken);",
                null
            )
        }
    }

    // Hardware Back -> delegate first to window.VehicleStudioBridge.handleNativeBackPress()
    BackHandler(enabled = true) {
        val wv = webViewRef
        if (wv != null && isViewerReady && loadError == null) {
            wv.evaluateJavascript(
                "if (window.VehicleStudioBridge && window.VehicleStudioBridge.handleNativeBackPress) { window.VehicleStudioBridge.handleNativeBackPress(); } else { window.AndroidBridge && window.AndroidBridge.onBackHandled(false); }",
                null
            )
        } else {
            onExit()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                removeJavascriptInterface("AndroidBridge")
                destroy()
            }
            webViewRef = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBg)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(CanvasBg.toArgb())

                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        databaseEnabled = true
                        mediaPlaybackRequiresUserGesture = false
                        cacheMode = WebSettings.LOAD_DEFAULT
                        useWideViewPort = true
                        loadWithOverviewMode = true
                        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    }

                    // Exact docs/BRIDGE_CONTRACT.md JS Interface
                    val bridge = object {
                        @JavascriptInterface
                        fun onViewerReady() {
                            scope.launch {
                                isViewerReady = true
                                loadError = null
                            }
                        }

                        @JavascriptInterface
                        fun onDirtyStateChange(dirty: Boolean) {
                            scope.launch {
                                isDirty = dirty
                            }
                        }

                        @JavascriptInterface
                        fun onBackHandled(handled: Boolean) {
                            scope.launch {
                                if (!handled) {
                                    if (isDirty) {
                                        showUnsavedDialog = true
                                    } else {
                                        onExit()
                                    }
                                }
                            }
                        }

                        @JavascriptInterface
                        fun onBuildSaved(buildJson: String) {
                            scope.launch {
                                isDirty = false
                                onBuildSaved(buildJson)
                                Toast.makeText(ctx, "Build saved to My Garage", Toast.LENGTH_SHORT).show()
                            }
                        }

                        @JavascriptInterface
                        fun onRequestExport(type: String, dataUrlOrJson: String) {
                            scope.launch {
                                shareExportPayload(ctx, vehicleId, type, dataUrlOrJson)
                            }
                        }

                        @JavascriptInterface
                        fun onAuthExpired() {
                            scope.launch {
                                onAuthExpired()
                            }
                        }

                        @JavascriptInterface
                        fun checkForUpdates() {
                            scope.launch {
                                onCheckForUpdates()
                            }
                        }
                    }

                    addJavascriptInterface(bridge, "AndroidBridge")
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            super.onPageStarted(view, url, favicon)
                            view?.evaluateJavascript(initPayloadJs, null)
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?
                        ) {
                            super.onReceivedError(view, request, error)
                            if (request?.isForMainFrame == true) {
                                scope.launch {
                                    loadError = error?.description?.toString()
                                        ?: "Could not reach Next.js customizer server."
                                    isViewerReady = true
                                }
                            }
                        }
                    }

                    loadUrl(targetUrl)
                    webViewRef = this
                }
            }
        )

        // Zero-Flash #0B0D10 Native Skeleton Overlay — cross-fades out over 200ms on onViewerReady()
        AnimatedVisibility(
            visible = !isViewerReady,
            exit = fadeOut(animationSpec = tween(durationMillis = 200))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CanvasBg),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 32.dp)
                ) {
                    CircularProgressIndicator(
                        color = AccentPrimary,
                        trackColor = BorderSubtle,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Loading 3D Studio",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${sourceType.uppercase()} • ${vehicleId.uppercase()}",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        color = TextMuted
                    )
                }

                // Bottom Dock Skeleton Preview
                Surface(
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                    color = SurfaceCard,
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(220.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .size(width = 40.dp, height = 4.dp)
                                .clip(CircleShape)
                                .background(BorderSubtle)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(CanvasBg)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            repeat(4) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(CanvasBg)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Clean Connection Error Fallback if Next.js server is unreachable
        if (loadError != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CanvasBg)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceCard,
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Rounded.WifiOff,
                            contentDescription = null,
                            tint = StatusError,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Customizer Server Unreachable",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = loadError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CanvasBg,
                            border = BorderStroke(1.dp, BorderSubtle)
                        ) {
                            Text(
                                text = targetUrl,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = AccentPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = onExit,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Back", color = TextPrimary)
                            }
                            Button(
                                onClick = {
                                    loadError = null
                                    isViewerReady = false
                                    webViewRef?.loadUrl(targetUrl)
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AccentPrimary,
                                    contentColor = OnAccent
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = OnAccent, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Retry", color = OnAccent)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showUnsavedDialog) {
        AlertDialog(
            onDismissRequest = { showUnsavedDialog = false },
            containerColor = SurfaceCard,
            shape = RoundedCornerShape(16.dp),
            title = {
                Text("Unsaved Changes", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            },
            text = {
                Text(
                    "You have unsaved paint or part customizations. Exit without saving?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showUnsavedDialog = false
                        onExit()
                    }
                ) {
                    Text("Discard & Exit", color = StatusError)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUnsavedDialog = false }) {
                    Text("Keep Editing", color = AccentPrimary)
                }
            }
        )
    }
}

private fun shareExportPayload(
    context: Context,
    vehicleId: String,
    type: String,
    dataUrlOrJson: String
) {
    runCatching {
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val shareIntent = if (type.equals("png", ignoreCase = true) && dataUrlOrJson.contains(",")) {
            val base64Data = dataUrlOrJson.substringAfter(",")
            val bytes = Base64.decode(base64Data, Base64.DEFAULT)
            val file = File(exportsDir, "${vehicleId}-spec-card.png")
            file.writeBytes(bytes)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            Intent(Intent.ACTION_SEND).apply {
                this.type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            val file = File(exportsDir, "${vehicleId}-build.json")
            file.writeText(dataUrlOrJson)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            Intent(Intent.ACTION_SEND).apply {
                this.type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, dataUrlOrJson)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Vehicle Build"))
    }.onFailure {
        Toast.makeText(context, "Export failed: ${it.message}", Toast.LENGTH_SHORT).show()
    }
}
