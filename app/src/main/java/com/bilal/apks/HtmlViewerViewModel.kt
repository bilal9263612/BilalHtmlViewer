package com.bilal.apks

import android.net.Uri
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class HtmlViewerViewModel : ViewModel() {
    private val _htmlContentUri = MutableStateFlow<Uri?>(null)
    val htmlContentUri: StateFlow<Uri?> = _htmlContentUri.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun selectHtmlFile(uri: Uri) {
        _htmlContentUri.value = uri
        _errorMessage.value = null // Clear any previous error
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun setError(message: String) {
        _errorMessage.value = message
    }
}
