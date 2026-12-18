package com.aistudio.synvorix.kxmpzq.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.synvorix.kxmpzq.fiverr.FiverrAutoAgentEngine
import org.json.JSONObject

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun FiverrAutoRunSheet(
    initialUrl: String,
    prefillText: String,
    onDismiss: () -> Unit,
    onNotify: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val agentEngine = remember(context) { FiverrAutoAgentEngine.getInstance(context) }
    val agentState by agentEngine.state.collectAsStateWithLifecycle()

    var currentUrl by remember(initialUrl) { mutableStateOf(initialUrl.ifBlank { "https://www.fiverr.com" }) }
    var isPageLoading by remember { mutableStateOf(true) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val activeDraft = prefillText.ifBlank { agentState.pendingClipboardDraft }

    BackHandler {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            onDismiss()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color(0xFF0C1018),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF121826))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "🤖 Fiverr Auto-Agent WebView",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF00E5FF),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = currentUrl,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF94A3B8),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { webViewRef?.reload() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Reload page", tint = Color.White)
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("fiverr_webview_close_btn")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Fiverr WebView", tint = Color.White)
                    }
                }

                if (isPageLoading) {
                    LinearProgressIndicator(
                        color = Color(0xFF00E5FF),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Manual Login / OTP / CAPTCHA Alert Banner
                agentState.interventionAlert?.let { alert ->
                    Surface(
                        color = Color(0xFF3A1A0B),
                        border = BorderStroke(1.dp, Color(0xFFFF9800)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Filled.WarningAmber,
                                contentDescription = "Manual Verification Needed",
                                tint = Color(0xFFFFB74D)
                            )
                            Text(
                                text = alert.messageHi,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFFE0B2),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Auto-Fill & Proposal Assist Toolbar
                if (activeDraft.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF101622))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val quotedProposal = JSONObject.quote(activeDraft)
                                val quotedQuery = JSONObject.quote(agentState.nicheQuery)
                                val js = """
                                    (function() {
                                      var filled = 0;
                                      var textareas = document.querySelectorAll('textarea');
                                      for (var i = 0; i < textareas.length; i++) {
                                        var ta = textareas[i];
                                        if (ta.offsetParent !== null) {
                                          ta.focus();
                                          ta.value = $quotedProposal;
                                          ta.dispatchEvent(new Event('input', { bubbles: true }));
                                          ta.dispatchEvent(new Event('change', { bubbles: true }));
                                          filled++;
                                        }
                                      }
                                      if (filled === 0) {
                                        var inputs = document.querySelectorAll('input[type="search"], input[type="text"], input[name*="query"]');
                                        for (var j = 0; j < inputs.length; j++) {
                                          var inp = inputs[j];
                                          if (inp.offsetParent !== null && !inp.type.includes('password')) {
                                            inp.focus();
                                            inp.value = $quotedQuery;
                                            inp.dispatchEvent(new Event('input', { bubbles: true }));
                                            inp.dispatchEvent(new Event('change', { bubbles: true }));
                                            filled++;
                                            break;
                                          }
                                        }
                                      }
                                      return filled;
                                    })();
                                """.trimIndent()
                                webViewRef?.evaluateJavascript(js) { res ->
                                    val count = res?.toIntOrNull() ?: 0
                                    if (count > 0) {
                                        onNotify("⚡ फ़ॉर्म फ़ील्ड अपने आप भर दी गई! अब चेक करके सबमिट करें।")
                                    } else {
                                        clipboard.setText(AnnotatedString(activeDraft))
                                        onNotify("📋 पेज पर टेक्स्ट बॉक्स नहीं मिला — प्रस्ताव Clipboard में कॉपी है, सीधे Paste करें।")
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5722)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("fiverr_webview_autofill_btn")
                        ) {
                            Icon(Icons.Filled.AutoFixHigh, contentDescription = "Auto-fill form", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Auto-Fill Field", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(activeDraft))
                                onNotify("📋 प्रस्ताव Clipboard में कॉपी हो गया!")
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("fiverr_webview_copy_btn")
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Proposal", tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy", fontSize = 12.sp, color = Color.White)
                        }
                    }
                }

                // Embedded Browser View
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.loadsImagesAutomatically = true
                                settings.useWideViewPort = true
                                settings.loadWithOverviewMode = true
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean = false

                                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                        isPageLoading = true
                                        if (!url.isNullOrBlank()) {
                                            currentUrl = url
                                            agentEngine.onWebPageObserved(url, view?.title.orEmpty(), "")
                                        }
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        isPageLoading = false
                                        val loadedUrl = url ?: currentUrl
                                        currentUrl = loadedUrl
                                        view?.evaluateJavascript(
                                            "(function(){ return (document.title || '') + ' || ' + ((document.body && document.body.innerText) ? document.body.innerText.slice(0, 600) : ''); })();"
                                        ) { raw ->
                                            val clean = raw.orEmpty().trim('"')
                                            val parts = clean.split(" || ", limit = 2)
                                            agentEngine.onWebPageObserved(
                                                url = loadedUrl,
                                                title = parts.getOrNull(0).orEmpty(),
                                                bodySnippet = parts.getOrNull(1).orEmpty()
                                            )
                                        }
                                    }
                                }
                                loadUrl(currentUrl)
                                webViewRef = this
                            }
                        }
                    )
                }
            }
        }
    }
}
