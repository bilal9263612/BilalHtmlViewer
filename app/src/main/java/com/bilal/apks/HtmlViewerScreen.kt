package com.bilal.apks

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.accompanist.web.WebView
import com.google.accompanist.web.rememberWebViewState

// Extension function to get the file name from a Uri
fun Uri.getFileName(context: Context): String? {
    if (scheme == "content") {
        context.contentResolver.query(this, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex != -1) {
                    return cursor.getString(nameIndex)
                }
            }
        }
    }
    return lastPathSegment
}

@Composable
fun HtmlViewerScreen(viewModel: HtmlViewerViewModel = viewModel()) {
    val htmlContentUri by viewModel.htmlContentUri.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri: Uri? ->
            uri?.let {
                // Take persistable URI permission for long-term access
                val takeFlags: Int = Intent.FLAG_GRANT_READ_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(it, takeFlags)
                viewModel.selectHtmlFile(it)
            }
        }
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bilal HTML Viewer") },
                actions = {
                    IconButton(onClick = {
                        // Launch file picker for HTML files
                        filePickerLauncher.launch(arrayOf("text/html"))
                    }) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = "Open HTML File")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            errorMessage?.let { message ->
                AlertDialog(
                    onDismissRequest = { viewModel.clearError() },
                    title = { Text("Error") },
                    text = { Text(message) },
                    confirmButton = {
                        Button(onClick = { viewModel.clearError() }) {
                            Text("OK")
                        }
                    }
                )
            }

            if (htmlContentUri == null) {
                EmptyState(onOpenFileClick = { filePickerLauncher.launch(arrayOf("text/html")) })
            } else {
                HtmlContent(uri = htmlContentUri!!, context = context)
            }
        }
    }
}

@Composable
fun EmptyState(onOpenFileClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Filled.FolderOpen,
            contentDescription = "Open File",
            modifier = Modifier.size(96.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Select an HTML file to view",
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(modifier = Modifier.height(8.dp))
        Button(onClick = onOpenFileClick) {
            Text("Open HTML File")
        }
    }
}

@Composable
fun HtmlContent(uri: Uri, context: Context) {
    val fileName = remember(uri) { uri.getFileName(context) ?: "Unknown File" }
    val htmlContent = remember(uri) {
        try {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        } catch (e: Exception) {
            Log.e("HtmlViewer", "Error reading file: ${e.message}", e)
            "<html><body><h1>Error Loading File</h1><p>${e.message}</p></body></html>"
        }
    }

    if (htmlContent != null) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = "Viewing: $fileName",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(8.dp)
            )
            Divider()
            // The WebView will load the HTML content from the local string
            val webViewState = rememberWebViewState(data = htmlContent, baseUrl = "file:///")

            WebView(
                state = webViewState,
                modifier = Modifier.fillMaxSize(),
                onCreated = { webView ->
                    // Configure WebView settings for local content and offline use
                    webView.settings.apply {
                        javaScriptEnabled = true // Enable JS if needed for some HTML features
                        allowFileAccess = true // Crucial for loading local resources (images, CSS)
                        allowContentAccess = true
                        // Set a custom WebViewClient to handle local resource loading if necessary,
                        // but for simple HTML strings with file:/// base URL, it might not be needed.
                        // However, for robust offline support, a custom client is often better.
                        // For this simple case, we rely on the file:/// base URL and contentResolver.
                    }
                }
            )
        }
    } else {
        // Should not happen if the file read logic is correct, but as a fallback
        Text("Could not read file content.", modifier = Modifier.padding(16.dp))
    }
}
