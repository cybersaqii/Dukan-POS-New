package com.example.ui.viewmodels

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.models.User
import com.example.data.repository.FirebaseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class AuthState {
    object Idle : AuthState()
    object Loading : AuthState()
    data class Authenticated(val user: User) : AuthState()
    data class NeedsVerification(val user: User) : AuthState()
    data class Error(val message: String) : AuthState()
}

class AuthViewModel(private val repository: FirebaseRepository = FirebaseRepository()) : ViewModel() {

    private val _authState = MutableStateFlow<AuthState>(AuthState.Idle)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _emailVerificationMessage = MutableStateFlow<String?>(null)
    val emailVerificationMessage: StateFlow<String?> = _emailVerificationMessage.asStateFlow()

    private val _isCheckingVerification = MutableStateFlow(false)
    val isCheckingVerification: StateFlow<Boolean> = _isCheckingVerification.asStateFlow()

    private var profileJob: kotlinx.coroutines.Job? = null

    init {
        val authInst = repository.authInstance
        if (authInst != null) {
            authInst.addAuthStateListener { fbAuth ->
                val user = fbAuth.currentUser
                if (user != null) {
                    checkCurrentUser()
                } else {
                    val localUser = repository.getLocalSessionUser()
                    if (localUser != null) {
                        checkCurrentUser()
                    } else {
                        profileJob?.cancel()
                        _currentUser.value = null
                        _authState.value = AuthState.Idle
                    }
                }
            }
        } else {
            checkCurrentUser()
        }
    }

    fun checkCurrentUser() {
        val uid = repository.currentUserId
        if (uid != null) {
            profileJob?.cancel()
            profileJob = viewModelScope.launch {
                try {
                    repository.getUserProfileFlow(uid).collect { user ->
                        if (user != null) {
                            _currentUser.value = user
                            val isSuperAdmin = user.role == "admin" || repository.isSuperAdminEmail(user.email)
                            if (isSuperAdmin || repository.isEmailVerified) {
                                _authState.value = AuthState.Authenticated(user)
                            } else {
                                _authState.value = AuthState.NeedsVerification(user)
                            }
                        } else {
                            val email = repository.currentUserEmail ?: ""
                            val isSuperAdmin = repository.isSuperAdminEmail(email)
                            val fallback = User(
                                uid = uid,
                                email = email,
                                name = email.substringBefore("@"),
                                shopName = "My Dukan",
                                role = if (isSuperAdmin) "admin" else "owner"
                            )
                            _currentUser.value = fallback
                            if (isSuperAdmin || repository.isEmailVerified) {
                                _authState.value = AuthState.Authenticated(fallback)
                            } else {
                                _authState.value = AuthState.NeedsVerification(fallback)
                            }
                        }
                    }
                } catch (e: Throwable) {
                    Log.e("AuthViewModel", "Error checking user profile flow: ${e.message}")
                }
            }
        } else {
            profileJob?.cancel()
            _authState.value = AuthState.Idle
        }
    }

    fun login(email: String, pass: String) {
        if (email.isBlank() || pass.isBlank()) {
            _authState.value = AuthState.Error("Please enter both email and password")
            return
        }

        _authState.value = AuthState.Loading
        viewModelScope.launch {
            try {
                repository.loginUser(email.trim(), pass).fold(
                    onSuccess = { user ->
                        _currentUser.value = user
                        val isSuperAdmin = user.role == "admin" || repository.isSuperAdminEmail(user.email)
                        if (isSuperAdmin || repository.isEmailVerified) {
                            _authState.value = AuthState.Authenticated(user)
                        } else {
                            _authState.value = AuthState.NeedsVerification(user)
                        }
                    },
                    onFailure = { ex ->
                        _authState.value = AuthState.Error(ex.localizedMessage ?: "Login failed")
                    }
                )
            } catch (e: Throwable) {
                _authState.value = AuthState.Error(e.localizedMessage ?: "Login error occurred")
            }
        }
    }

    fun signUp(email: String, pass: String, name: String, shopName: String, phone: String) {
        if (email.isBlank() || pass.isBlank() || name.isBlank() || shopName.isBlank()) {
            _authState.value = AuthState.Error("Please fill in all required fields")
            return
        }

        _authState.value = AuthState.Loading
        viewModelScope.launch {
            repository.signUpOwner(email.trim(), pass, name.trim(), shopName.trim(), phone.trim()).fold(
                onSuccess = { user ->
                    _currentUser.value = user
                    val isSuperAdmin = user.role == "admin" || repository.isSuperAdminEmail(user.email)
                    _emailVerificationMessage.value = "We've sent a verification link to $email. Please check your inbox and spam folder."
                    if (isSuperAdmin || repository.isEmailVerified) {
                        _authState.value = AuthState.Authenticated(user)
                    } else {
                        _authState.value = AuthState.NeedsVerification(user)
                    }
                },
                onFailure = { ex ->
                    _authState.value = AuthState.Error(ex.localizedMessage ?: "Signup failed")
                }
            )
        }
    }

    fun checkVerificationStatus(onResult: ((Boolean, String) -> Unit)? = null) {
        viewModelScope.launch {
            _isCheckingVerification.value = true
            val isVerified = repository.reloadAndCheckEmailVerified()
            val user = _currentUser.value
            _isCheckingVerification.value = false

            if (user != null) {
                val isSuperAdmin = user.role == "admin" || repository.isSuperAdminEmail(user.email)
                if (isVerified || isSuperAdmin) {
                    _authState.value = AuthState.Authenticated(user)
                    onResult?.invoke(true, "Email verified successfully!")
                } else {
                    onResult?.invoke(false, "Not verified yet, please check your email.")
                }
            } else {
                onResult?.invoke(false, "No logged in account found.")
            }
        }
    }

    fun resendVerification() {
        viewModelScope.launch {
            repository.resendVerificationEmail().fold(
                onSuccess = {
                    _emailVerificationMessage.value = "Verification email sent successfully! Please check your inbox and spam folder."
                },
                onFailure = { ex ->
                    _emailVerificationMessage.value = "Failed to resend email: ${ex.localizedMessage}"
                }
            )
        }
    }

    fun clearVerificationMessage() {
        _emailVerificationMessage.value = null
    }

    fun logout() {
        repository.signOut()
        _currentUser.value = null
        _authState.value = AuthState.Idle
    }
}
