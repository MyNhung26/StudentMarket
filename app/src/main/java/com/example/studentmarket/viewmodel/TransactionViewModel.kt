package com.example.studentmarket.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studentmarket.model.Transaction
import com.example.studentmarket.repository.TransactionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class TradeUiState(val items: List<Transaction> = emptyList(), val busy: Boolean = false,
                        val error: String? = null, val message: String? = null)

class TransactionViewModel : ViewModel() {
    private val repo = TransactionRepository()
    private val _state = MutableStateFlow(TradeUiState())
    val state: StateFlow<TradeUiState> = _state

    fun refresh() = execute { repo.load() }
    fun request(productId: String, onSuccess: () -> Unit) = execute("Đã gửi yêu cầu mua", onSuccess) {
        repo.request(productId)
        repo.load()
    }
    fun change(id: String, action: String, place: String = "", onSuccess: () -> Unit = {}) = execute("Đã cập nhật giao dịch", onSuccess) {
        repo.change(id, action, place)
        repo.load()
    }
    private fun execute(message: String? = null, onSuccess: () -> Unit = {}, action: suspend () -> List<Transaction>) {
        if (_state.value.busy) return
        _state.value = _state.value.copy(busy = true, error = null, message = null)
        viewModelScope.launch {
            try {
                val items = action()
                _state.value = TradeUiState(items = items, message = message)
                onSuccess()
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                _state.value = _state.value.copy(busy = false, error = e.localizedMessage ?: "Không thể xử lý giao dịch")
            }
        }
    }
}
