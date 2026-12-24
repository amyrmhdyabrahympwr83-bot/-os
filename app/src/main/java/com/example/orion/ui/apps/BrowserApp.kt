package com.example.orion.ui.apps

import android.annotation.SuppressLint
import android.webkit.DownloadListener
import android.webkit.URLUtil
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.orion.state.OrionOsViewModel
import com.example.ui.theme.LocalOrionVisuals
import kotlinx.coroutines.launch
import java.net.URLEncoder
import java.util.UUID

private data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String
)

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun OrionBrowserApp(vm: OrionOsViewModel, initialUrl: String?) {
    val visuals = LocalOrionVisuals.current
    val scope = rememberCoroutineScope()
    val bookmarks by vm.bookmarks.collectAsState()
    val history by vm.history.collectAsState()
    val downloads by vm.downloads.collectAsState()

    val tabs = remember {
        mutableStateListOf(
            BrowserTab(
                title = "Wikipedia",
                url = initialUrl?.takeIf { it.startsWith("https://") || it.startsWith("http://") } ?: "https://www.wikipedia.org"
            )
        )
    }
    var activeTabId by remember { mutableStateOf(tabs.first().id) }
    val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
    var addressInput by remember(activeTab.id) { mutableStateOf(activeTab.url) }
    var webViewRef by remember(activeTab.id) { mutableStateOf<WebView?>(null) }
    var showDrawerDialog by remember { mutableStateOf<Int?>(null) } // 0=bookmarks,1=history,2=downloads
    var reloadNonce by remember { mutableIntStateOf(0) }

    fun normalizeUrl(raw: String): String {
        val t = raw.trim()
        return when {
            t.startsWith("https://") -> t
            t.startsWith("http://") -> t.replaceFirst("http://", "https://")
            t.contains(".") && !t.contains(" ") -> "https://$t"
            else -> "https://duckduckgo.com/?q=${URLEncoder.encode(t, "UTF-8")}"
        }
    }

    fun navigateTo(raw: String) {
        val url = normalizeUrl(raw)
        addressInput = url
        val idx = tabs.indexOfFirst { it.id == activeTab.id }
        if (idx >= 0) tabs[idx] = tabs[idx].copy(url = url)
        webViewRef?.loadUrl(url)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Tab bar
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .background(visuals.chromeBar.copy(alpha = 0.72f))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(tabs, key = { it.id }) { tab ->
                val isActive = tab.id == activeTab.id
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isActive) visuals.accent.copy(alpha = 0.28f) else Color.Transparent,
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { activeTabId = tab.id }
                ) {
                    Row(
                        modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(tab.title.take(18), style = MaterialTheme.typography.labelSmall, color = visuals.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (tabs.size > 1) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Close tab",
                                tint = visuals.textSecondary,
                                modifier = Modifier.padding(start = 6.dp).size(14.dp).clickable {
                                    tabs.remove(tab)
                                    if (activeTabId == tab.id) activeTabId = tabs.first().id
                                }
                            )
                        }
                    }
                }
            }
            item {
                IconButton(onClick = {
                    val newTab = BrowserTab(title = "New Tab", url = "https://duckduckgo.com")
                    tabs.add(newTab)
                    activeTabId = newTab.id
                }) {
                    Icon(Icons.Rounded.Add, contentDescription = "New tab", tint = visuals.highlight, modifier = Modifier.size(18.dp))
                }
            }
        }

        // Address bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(visuals.chromeBar.copy(alpha = 0.45f))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { webViewRef?.goBack() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = visuals.textPrimary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { webViewRef?.goForward() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Forward", tint = visuals.textPrimary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { webViewRef?.reload(); reloadNonce++ }) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Reload", tint = visuals.textPrimary, modifier = Modifier.size(18.dp))
            }
            OutlinedTextField(
                value = addressInput,
                onValueChange = { addressInput = it },
                singleLine = true,
                placeholder = { Text("Enter URL or search...") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { navigateTo(addressInput) }),
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                scope.launch {
                    vm.repository.addBookmark(activeTab.title, activeTab.url)
                    vm.showToast("Bookmark saved")
                }
            }) {
                Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Bookmark page", tint = visuals.highlight, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { showDrawerDialog = 0 }) {
                Icon(Icons.Rounded.Bookmarks, contentDescription = "Bookmarks", tint = visuals.textPrimary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { showDrawerDialog = 1 }) {
                Icon(Icons.Rounded.History, contentDescription = "History", tint = visuals.textPrimary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { showDrawerDialog = 2 }) {
                Icon(Icons.Rounded.Download, contentDescription = "Downloads", tint = visuals.textPrimary, modifier = Modifier.size(18.dp))
            }
        }

        // Quick bookmarks ribbon
        if (bookmarks.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(bookmarks.take(6), key = { it.id }) { bm ->
                    FilterChip(
                        selected = false,
                        onClick = { navigateTo(bm.url) },
                        label = { Text(bm.title, style = MaterialTheme.typography.labelSmall, maxLines = 1) }
                    )
                }
            }
        }

        // Hardened WebView host
        key(activeTab.id) {
            AndroidView(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                val scheme = request?.url?.scheme?.lowercase() ?: return true
                                return scheme != "https" && scheme != "http"
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                val resolvedUrl = url ?: return
                                val pageTitle = view?.title?.takeIf { it.isNotBlank() } ?: resolvedUrl
                                addressInput = resolvedUrl
                                val idx = tabs.indexOfFirst { it.id == activeTab.id }
                                if (idx >= 0) tabs[idx] = tabs[idx].copy(title = pageTitle, url = resolvedUrl)
                                scope.launch { vm.repository.addHistory(pageTitle, resolvedUrl) }
                            }
                        }
                        setDownloadListener(DownloadListener { dlUrl, _, contentDisposition, mimeType, _ ->
                            val fileName = URLUtil.guessFileName(dlUrl, contentDisposition, mimeType)
                            scope.launch {
                                vm.repository.addDownload(fileName, dlUrl, mimeType ?: "application/octet-stream", "Logged (open in system browser to save)")
                                vm.showToast("Download logged: $fileName")
                            }
                        })
                        loadUrl(activeTab.url)
                        webViewRef = this
                    }
                },
                update = { wv ->
                    webViewRef = wv
                }
            )
        }
    }

    showDrawerDialog?.let { mode ->
        AlertDialog(
            onDismissRequest = { showDrawerDialog = null },
            title = {
                Text(when (mode) { 0 -> "Bookmarks"; 1 -> "History"; else -> "Downloads Log" })
            },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    when (mode) {
                        0 -> items(bookmarks, key = { it.id }) { bm ->
                            Row(modifier = Modifier.fillMaxWidth().clickable { navigateTo(bm.url); showDrawerDialog = null }.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bm.title, style = MaterialTheme.typography.labelLarge)
                                    Text(bm.url, style = MaterialTheme.typography.bodySmall, color = visuals.textSecondary, maxLines = 1)
                                }
                                IconButton(onClick = { scope.launch { vm.repository.deleteBookmark(bm) } }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Delete bookmark", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        1 -> items(history, key = { it.id }) { h ->
                            Column(modifier = Modifier.fillMaxWidth().clickable { navigateTo(h.url); showDrawerDialog = null }.padding(6.dp)) {
                                Text(h.title, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                Text(h.url, style = MaterialTheme.typography.bodySmall, color = visuals.textSecondary, maxLines = 1)
                            }
                        }
                        else -> items(downloads, key = { it.id }) { d ->
                            Column(modifier = Modifier.fillMaxWidth().padding(6.dp)) {
                                Text(d.fileName, style = MaterialTheme.typography.labelLarge)
                                Text(d.status, style = MaterialTheme.typography.bodySmall, color = visuals.highlight)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (mode == 1) TextButton(onClick = { scope.launch { vm.repository.clearHistory() } }) { Text("Clear History") }
                else if (mode == 2) TextButton(onClick = { scope.launch { vm.repository.clearDownloads() } }) { Text("Clear Log") }
                TextButton(onClick = { showDrawerDialog = null }) { Text("Close") }
            }
        )
    }
}
