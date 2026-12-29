package com.example.ui.files

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.repository.FileCategory
import com.example.data.repository.FileEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

enum class ClipboardMode { COPY, MOVE }

data class FileClipboard(
    val entry: FileEntry,
    val mode: ClipboardMode
)

class FilesViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.fileManagerRepository

    val rootPath: String = repo.rootDirectory().absolutePath

    private val _selectedCategory = MutableStateFlow(FileCategory.ALL)
    val selectedCategory: StateFlow<FileCategory> = _selectedCategory.asStateFlow()

    private val _currentPath = MutableStateFlow(rootPath)
    val currentPath: StateFlow<String> = _currentPath.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _entries = MutableStateFlow<List<FileEntry>>(emptyList())
    val entries: StateFlow<List<FileEntry>> = _entries.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _clipboard = MutableStateFlow<FileClipboard?>(null)
    val clipboard: StateFlow<FileClipboard?> = _clipboard.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            _isLoading.value = true
            val category = _selectedCategory.value
            val query = _searchQuery.value.trim()
            val dir = File(_currentPath.value)
            _entries.value = if (category == FileCategory.ALL) {
                if (query.isNotEmpty()) repo.searchInDirectory(dir, query)
                else repo.listDirectory(dir)
            } else {
                repo.listByCategory(category, query)
            }
            _isLoading.value = false
        }
    }

    fun selectCategory(category: FileCategory) {
        _selectedCategory.value = category
        if (category == FileCategory.ALL) {
            _currentPath.value = rootPath
        }
        refresh()
    }

    fun updateSearch(query: String) {
        _searchQuery.value = query
        refresh()
    }

    fun openFolder(path: String) {
        _selectedCategory.value = FileCategory.ALL
        _currentPath.value = path
        _searchQuery.value = ""
        refresh()
    }

    fun navigateUp(): Boolean {
        if (_selectedCategory.value != FileCategory.ALL) {
            selectCategory(FileCategory.ALL)
            return true
        }
        val current = File(_currentPath.value)
        if (current.absolutePath == rootPath) return false
        val parent = current.parentFile ?: return false
        if (parent.absolutePath.length < rootPath.length) {
            _currentPath.value = rootPath
        } else {
            _currentPath.value = parent.absolutePath
        }
        refresh()
        return true
    }

    fun openFile(entry: FileEntry) {
        if (entry.isDirectory) {
            openFolder(entry.path)
        } else {
            val ok = repo.openFile(entry.path)
            if (!ok) {
                _feedbackMessage.value = "Tidak ada aplikasi untuk membuka file ini."
            }
        }
    }

    fun createFolder(name: String) {
        viewModelScope.launch {
            val ok = repo.createFolder(File(_currentPath.value), name)
            _feedbackMessage.value = if (ok) "Folder berhasil dibuat." else "Gagal membuat folder."
            refresh()
        }
    }

    fun renameEntry(entry: FileEntry, newName: String) {
        viewModelScope.launch {
            val ok = repo.rename(entry.path, newName)
            _feedbackMessage.value = if (ok) "Nama berhasil diubah." else "Gagal mengganti nama."
            refresh()
        }
    }

    fun deleteEntry(entry: FileEntry) {
        viewModelScope.launch {
            val ok = repo.delete(entry.path)
            _feedbackMessage.value = if (ok) "${entry.name} dihapus." else "Gagal menghapus."
            refresh()
        }
    }

    fun startCopy(entry: FileEntry) {
        _clipboard.value = FileClipboard(entry, ClipboardMode.COPY)
        _feedbackMessage.value = "Buka folder tujuan lalu tekan Tempel."
    }

    fun startMove(entry: FileEntry) {
        _clipboard.value = FileClipboard(entry, ClipboardMode.MOVE)
        _feedbackMessage.value = "Buka folder tujuan lalu tekan Tempel."
    }

    fun clearClipboard() {
        _clipboard.value = null
    }

    fun pasteHere() {
        val clip = _clipboard.value ?: return
        viewModelScope.launch {
            val dest = File(_currentPath.value)
            val ok = when (clip.mode) {
                ClipboardMode.COPY -> repo.copyTo(clip.entry.path, dest)
                ClipboardMode.MOVE -> repo.moveTo(clip.entry.path, dest)
            }
            _clipboard.value = null
            _feedbackMessage.value = when {
                ok && clip.mode == ClipboardMode.COPY -> "Berhasil disalin ke folder ini."
                ok && clip.mode == ClipboardMode.MOVE -> "Berhasil dipindahkan."
                else -> "Operasi gagal."
            }
            refresh()
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FilesViewModel(container) as T
        }
    }
}
