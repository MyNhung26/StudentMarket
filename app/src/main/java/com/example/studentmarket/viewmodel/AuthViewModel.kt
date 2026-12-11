package com.example.studentmarket.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studentmarket.model.User
import com.example.studentmarket.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed class AuthState {
    object Idle : AuthState()
    object Loading : AuthState()
    data class Authenticated(val user: User) : AuthState()
    object Unauthenticated : AuthState()
    data class Error(val message: String) : AuthState()
    data class Info(val message: String) : AuthState()
}

class AuthViewModel(
    private val repository: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _authState = MutableStateFlow<AuthState>(AuthState.Idle)
    val authState: StateFlow<AuthState> = _authState

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser

    // Tự động kiểm tra đăng nhập khi mở ứng dụng
    fun checkCurrentUser() {
        val uid = repository.getCurrentUid()
        if (uid == null) {
            _authState.value = AuthState.Unauthenticated
            return
        }
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            val user = repository.getUserProfile(uid)
            if (user != null && user.status != "locked") {
                _currentUser.value = user
                _authState.value = AuthState.Authenticated(user)
            } else {
                repository.logout()
                _currentUser.value = null
                _authState.value = AuthState.Unauthenticated
            }
        }
    }

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _authState.value = AuthState.Error("Vui lòng nhập đầy đủ email và mật khẩu")
            return
        }
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            repository.login(email.trim(), password)
                .onSuccess { user ->
                    _currentUser.value = user
                    _authState.value = AuthState.Authenticated(user)
                }
                .onFailure {
                    _authState.value = AuthState.Error(it.message ?: "Đăng nhập thất bại")
                }
        }
    }

    fun register(fullName: String, email: String, phone: String, password: String) {
        if (fullName.isBlank() || email.isBlank() || phone.isBlank()) {
            _authState.value = AuthState.Error("Vui lòng nhập đầy đủ thông tin")
            return
        }
        if (password.length < 6) {
            _authState.value = AuthState.Error("Mật khẩu phải có ít nhất 6 ký tự")
            return
        }
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            repository.register(fullName.trim(), email.trim(), phone.trim(), password)
                .onSuccess { user ->
                    _currentUser.value = user
                    _authState.value = AuthState.Authenticated(user)
                }
                .onFailure {
                    _authState.value = AuthState.Error(it.message ?: "Đăng ký thất bại")
                }
        }
    }

    fun resetPassword(email: String) {
        if (email.isBlank()) {
            _authState.value = AuthState.Error("Vui lòng nhập email để nhận link khôi phục")
            return
        }
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            repository.sendPasswordReset(email.trim())
                .onSuccess {
                    _authState.value = AuthState.Info("Đã gửi email đặt lại mật khẩu. Hãy kiểm tra hộp thư!")
                }
                .onFailure {
                    _authState.value = AuthState.Error(it.message ?: "Không thể gửi email khôi phục")
                }
        }
    }

    fun updateProfile(fullName: String, phone: String) {
        val uid = _currentUser.value?.uid ?: return
        if (fullName.isBlank() || phone.isBlank()) return
        viewModelScope.launch {
            repository.updateProfile(uid, fullName.trim(), phone.trim())
                .onSuccess {
                    _currentUser.value = _currentUser.value?.copy(fullName = fullName.trim(), phone = phone.trim())
                    _authState.value = AuthState.Info("Cập nhật hồ sơ thành công!")
                }
        }
    }

    fun clearMessage() {
        if (_authState.value is AuthState.Error || _authState.value is AuthState.Info) {
            _authState.value = if (_currentUser.value != null) {
                AuthState.Authenticated(_currentUser.value!!)
            } else {
                AuthState.Unauthenticated
            }
        }
    }

    fun logout() {
        repository.logout()
        _currentUser.value = null
        _authState.value = AuthState.Unauthenticated
    }
}