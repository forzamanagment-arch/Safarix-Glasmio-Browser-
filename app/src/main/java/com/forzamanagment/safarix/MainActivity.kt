package com.forzamanagment.safarix

import android.annotation.SuppressLint
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import io.github.neoruaa.glasmio.core.GlassAppearance
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost
import io.github.neoruaa.glasmio.glass.GlasmioToolbarContactRow
import io.github.neoruaa.glasmio.icons.GlasmioIconProvider
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.scaffold.GlasmioPageBody
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioBottomToolbar
import io.github.neoruaa.glasmio.ui.GlasmioBottomToolbarStyle
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.net.URLEncoder

private const val HOME_URL = "https://www.google.com"

private class BrowserTab(val id: Int) {
    var webView: WebView? by mutableStateOf(null)
    var url by mutableStateOf(HOME_URL)
    var title by mutableStateOf("Google")
    var canGoBack by mutableStateOf(false)
    var canGoForward by mutableStateOf(false)
    var isLoading by mutableStateOf(false)
    var readerMode by mutableStateOf(false)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        window.isNavigationBarContrastEnforced = false
        window.isStatusBarContrastEnforced = false
        setContent { SafarixApp() }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun SafarixApp() {
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val tabs = remember { mutableStateListOf(BrowserTab(0)) }
    var selectedTabId by remember { mutableIntStateOf(0) }
    var nextTabId by remember { mutableIntStateOf(1) }
    var showTabs by remember { mutableStateOf(false) }
    var editingAddress by remember { mutableStateOf(false) }
    var addressValue by remember { mutableStateOf(TextFieldValue(HOME_URL)) }
    val addressFocus = remember { FocusRequester() }

    val activeTab = tabs.firstOrNull { it.id == selectedTabId } ?: tabs.first()

    val toolbarFont = remember(context) {
        runCatching {
            Typeface.createFromAsset(context.assets, "sf_pro.ttf")
        }.getOrNull()?.let(::FontFamily) ?: FontFamily.SansSerif
    }

    fun disposeTab(tab: BrowserTab) {
        tab.webView?.let { view ->
            (view.parent as? ViewGroup)?.removeView(view)
            view.stopLoading()
            view.destroy()
        }
        tab.webView = null
    }

    fun createTab() {
        val tab = BrowserTab(nextTabId++)
        tabs.add(tab)
        selectedTabId = tab.id
        editingAddress = false
        showTabs = false
    }

    fun closeTab(tabId: Int) {
        val index = tabs.indexOfFirst { it.id == tabId }
        if (index < 0) return
        val removed = tabs[index]
        if (tabs.size == 1) {
            removed.webView?.let {
                it.stopLoading()
                it.loadUrl("about:blank")
                it.clearHistory()
            }
            removed.url = HOME_URL
            removed.title = "Google"
            removed.canGoBack = false
            removed.canGoForward = false
            removed.readerMode = false
            removed.isLoading = false
            removed.webView?.loadUrl(HOME_URL)
            showTabs = false
            return
        }
        tabs.removeAt(index)
        if (selectedTabId == tabId) {
            selectedTabId = tabs[(index - 1).coerceAtLeast(0)].id
        }
        scope.launch {
            delay(250)
            disposeTab(removed)
        }
    }

    fun navigate(rawValue: String, tab: BrowserTab = activeTab) {
        val value = rawValue.trim()
        if (value.isEmpty()) return
        val hasScheme = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://").containsMatchIn(value)
        val looksLikeAddress = !value.contains(" ") &&
            (value.contains(".") || value.startsWith("localhost"))
        val destination = when {
            hasScheme -> value
            looksLikeAddress -> "https://$value"
            else -> "https://www.google.com/search?q=" + URLEncoder.encode(value, "UTF-8")
        }
        tab.url = destination
        tab.readerMode = false
        tab.isLoading = true
        tab.webView?.loadUrl(destination)
        editingAddress = false
        keyboard?.hide()
    }

    fun toggleReaderMode(tab: BrowserTab) {
        val view = tab.webView ?: return
        val script = """
            (function() {
              var key = '__safarix_reader_style';
              var old = document.getElementById(key);
              if (old) { old.remove(); return false; }
              var style = document.createElement('style');
              style.id = key;
              style.textContent =
                'html { background: #f7f5ef !important; }' +
                'body { max-width: 760px !important; margin: 0 auto !important; padding: 28px 22px 48px !important; background: #f7f5ef !important; color: #242424 !important; font-family: Georgia, serif !important; font-size: 19px !important; line-height: 1.75 !important; }' +
                'header, nav, footer, aside, [role=navigation], [role=banner], [role=contentinfo], .advert, .advertisement, [class*=cookie], [id*=cookie] { display: none !important; }' +
                'article, main { max-width: 100% !important; margin: 0 auto !important; }' +
                'p, li { font-size: 1em !important; line-height: 1.75 !important; }' +
                'img, video { max-width: 100% !important; height: auto !important; }';
              document.head.appendChild(style);
              return true;
            })();
        """.trimIndent()
        view.evaluateJavascript(script, null)
        tab.readerMode = !tab.readerMode
    }

    LaunchedEffect(editingAddress, activeTab.id) {
        if (editingAddress) {
            addressFocus.requestFocus()
            keyboard?.show()
        }
    }

    BackHandler(enabled = activeTab.canGoBack && !editingAddress && !showTabs) {
        activeTab.webView?.goBack()
    }

    DisposableEffect(Unit) {
        onDispose {
            tabs.forEach { tab ->
                tab.webView?.let { view ->
                    (view.parent as? ViewGroup)?.removeView(view)
                    view.stopLoading()
                    view.destroy()
                }
                tab.webView = null
            }
        }
    }

    GlasmioIconProvider {
        GlasmioTheme(
            appearance = GlassAppearance(adaptiveColorScheme = true),
        ) {
            GlasmioBackdropHost(
                modifier = Modifier.fillMaxSize(),
                sampledContent = { backdrop ->
                    GlasmioPageBody(
                        contentPadding = PaddingValues(),
                        topBarBlurProgress = { 1f },
                        backdrop = backdrop,
                        backgroundColor = Color.Black,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        key(activeTab.id) {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { viewContext ->
                                    WebView(viewContext).apply {
                                        setBackgroundColor(android.graphics.Color.WHITE)
                                        overScrollMode = View.OVER_SCROLL_NEVER
                                        isVerticalScrollBarEnabled = false
                                        settings.apply {
                                            javaScriptEnabled = true
                                            domStorageEnabled = true
                                            loadsImagesAutomatically = true
                                            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                            allowFileAccess = false
                                            allowContentAccess = false
                                            javaScriptCanOpenWindowsAutomatically = false
                                            setSupportMultipleWindows(false)
                                            safeBrowsingEnabled = true
                                        }
                                        webViewClient = object : WebViewClient() {
                                            override fun onPageStarted(
                                                view: WebView,
                                                url: String?,
                                                favicon: android.graphics.Bitmap?,
                                            ) {
                                                url?.let { activeTab.url = it }
                                                activeTab.isLoading = true
                                                activeTab.canGoBack = view.canGoBack()
                                                activeTab.canGoForward = view.canGoForward()
                                            }

                                            override fun onPageFinished(view: WebView, url: String?) {
                                                url?.let { activeTab.url = it }
                                                activeTab.isLoading = false
                                                activeTab.canGoBack = view.canGoBack()
                                                activeTab.canGoForward = view.canGoForward()
                                            }

                                            override fun shouldOverrideUrlLoading(
                                                view: WebView,
                                                request: WebResourceRequest,
                                            ): Boolean = false
                                        }
                                        webChromeClient = object : WebChromeClient() {
                                            override fun onReceivedTitle(view: WebView, title: String?) {
                                                activeTab.title = title?.takeIf { it.isNotBlank() } ?: "New Tab"
                                            }
                                        }
                                        activeTab.webView = this
                                        loadUrl(activeTab.url)
                                    }
                                },
                                update = { view ->
                                    if (activeTab.webView !== view) activeTab.webView = view
                                },
                            )
                        }
                    }
                },
                overlayContent = { backdrop ->
                    Box(Modifier.fillMaxSize()) {
                        GlasmioToolbarContactRow(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp)
                                .navigationBarsPadding()
                                .padding(bottom = 8.dp),
                            backdrop = backdrop,
                        ) {
                            GlasmioIconButton(
                                onClick = { if (activeTab.canGoBack) activeTab.webView?.goBack() },
                                enabled = activeTab.canGoBack,
                                size = 56.dp,
                            ) {
                                SfIcon("chevron.left", "Back", size = 23.dp)
                            }

                            GlasmioBottomToolbar(
                                modifier = Modifier.weight(1f),
                                style = GlasmioBottomToolbarStyle.Symbols,
                                backdrop = backdrop,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clickable { toggleReaderMode(activeTab) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    SfIcon(
                                        if (activeTab.readerMode) "doc.text.fill" else "doc.text",
                                        "Reader mode",
                                        size = 20.dp,
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .then(
                                            if (editingAddress) Modifier
                                            else Modifier.clickable {
                                                addressValue = TextFieldValue(activeTab.url)
                                                editingAddress = true
                                            },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (editingAddress) {
                                        BasicTextField(
                                            value = addressValue,
                                            onValueChange = { addressValue = it },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .focusRequester(addressFocus),
                                            singleLine = true,
                                            textStyle = TextStyle(
                                                color = GlasmioTheme.colors.content,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Medium,
                                                fontFamily = toolbarFont,
                                                textAlign = TextAlign.Center,
                                            ),
                                            cursorBrush = SolidColor(GlasmioTheme.colors.accent),
                                            keyboardOptions = KeyboardOptions(
                                                keyboardType = KeyboardType.Uri,
                                                imeAction = ImeAction.Go,
                                            ),
                                            keyboardActions = KeyboardActions(
                                                onGo = { navigate(addressValue.text) },
                                            ),
                                            decorationBox = { innerTextField ->
                                                Box(contentAlignment = Alignment.Center) {
                                                    if (addressValue.text.isEmpty()) {
                                                        Text(
                                                            "Search or enter website",
                                                            color = GlasmioTheme.colors.secondaryContent,
                                                            fontSize = 14.sp,
                                                            fontFamily = toolbarFont,
                                                        )
                                                    }
                                                    innerTextField()
                                                }
                                            },
                                        )
                                    } else {
                                        Text(
                                            text = shortAddress(activeTab.url),
                                            color = GlasmioTheme.colors.content,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Medium,
                                            fontFamily = toolbarFont,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clickable {
                                            if (activeTab.isLoading) activeTab.webView?.stopLoading()
                                            else activeTab.webView?.reload()
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    SfIcon(
                                        if (activeTab.isLoading) "xmark" else "arrow.clockwise",
                                        if (activeTab.isLoading) "Stop loading" else "Reload",
                                        size = 20.dp,
                                    )
                                }
                            }

                            GlasmioIconButton(
                                onClick = { showTabs = true },
                                size = 56.dp,
                            ) {
                                SfIcon("square.on.square", "Tabs", size = 23.dp)
                            }
                        }

                        GlasmioBottomSheet(
                                onDismissRequest = { showTabs = false },
                                visible = showTabs,
                                title = "Tabs",
                                fitContent = false,
                            ) {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 420.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    items(tabs.toList(), key = { it.id }) { tab ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    selectedTabId = tab.id
                                                    showTabs = false
                                                    editingAddress = false
                                                }
                                                .padding(vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    tab.title,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontFamily = toolbarFont,
                                                )
                                                Spacer(Modifier.size(3.dp))
                                                Text(
                                                    shortAddress(tab.url),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    color = GlasmioTheme.colors.secondaryContent,
                                                    fontSize = 13.sp,
                                                    fontFamily = toolbarFont,
                                                )
                                            }
                                            GlasmioIconButton(
                                                onClick = { closeTab(tab.id) },
                                                size = 40.dp,
                                            ) {
                                                SfIcon("xmark", "Close tab", size = 17.dp)
                                            }
                                        }
                                    }
                                }
                                GlasmioButton(
                                    onClick = { createTab() },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    SfIcon("plus", null, size = 18.dp)
                                    Text("New Tab", fontFamily = toolbarFont)
                                }
                            }
                    }
                },
            )
        }
    }
}

private fun shortAddress(url: String): String {
    val host = runCatching { Uri.parse(url).host }.getOrNull()
        ?.removePrefix("www.")
        ?.takeIf { it.isNotBlank() }
    return host ?: if (url == HOME_URL) "google.com" else url
}
