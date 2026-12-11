package com.example.studentmarket.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studentmarket.repository.AdminOverview
import com.example.studentmarket.repository.AdminRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class AdminUiState(val data: AdminOverview? = null, val busy: Boolean = false,
                        val error: String? = null, val message: String? = null)

class AdminViewModel : ViewModel() {
    private val repo = AdminRepository()
    private val _state = MutableStateFlow(AdminUiState())
    val state: StateFlow<AdminUiState> = _state

    fun refresh() = execute { repo.loadOverview() }

    fun updateAccount(uid: String, field: String, value: String) = execute {
        repo.updateAccount(uid, field, value)
        repo.loadOverview()
    }

    fun saveCategory(id: String?, name: String, description: String) = execute {
        repo.saveCategory(id, name, description)
        repo.loadOverview()
    }

    fun moderateProduct(id: String, next: String) = execute {
        repo.moderateProduct(id, next)
        repo.loadOverview()
    }

    fun deleteCategory(id: String) = execute {
        repo.deleteCategory(id)
        repo.loadOverview()
    }

    private fun execute(action: suspend () -> AdminOverview) {
        if (_state.value.busy) return
        _state.value = _state.value.copy(busy = true, error = null, message = null)
        viewModelScope.launch {
            try {
                _state.value = AdminUiState(data = action())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(busy = false, error = e.localizedMessage ?: "Không thể tải dữ liệu")
            }
        }
    }
}
