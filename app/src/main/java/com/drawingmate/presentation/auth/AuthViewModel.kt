package com.drawingmate.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.drawingmate.domain.model.Couple
import com.drawingmate.domain.model.User
import com.drawingmate.domain.usecase.ConnectCoupleUseCase
import com.drawingmate.domain.usecase.GenerateInviteCodeUseCase
import com.drawingmate.domain.usecase.SignInAnonymouslyUseCase
import com.drawingmate.domain.repository.AuthRepository
import com.drawingmate.domain.repository.CoupleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import com.drawingmate.data.local.DrawingDao
import javax.inject.Inject

sealed interface AuthUiState {
    object Initial : AuthUiState
    object Loading : AuthUiState
    data class Authenticated(val user: User) : AuthUiState
    data class Coupled(val user: User, val couple: Couple) : AuthUiState
    data class Error(val message: String) : AuthUiState
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val signInAnonymouslyUseCase: SignInAnonymouslyUseCase,
    private val generateInviteCodeUseCase: GenerateInviteCodeUseCase,
    private val connectCoupleUseCase: ConnectCoupleUseCase,
    private val authRepository: AuthRepository,
    private val coupleRepository: CoupleRepository,
    private val drawingDao: DrawingDao
) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Initial)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _inviteCode = MutableStateFlow<String?>(null)
    val inviteCode: StateFlow<String?> = _inviteCode.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    init {
        observeAuthChanges()
    }

    private fun clearLocalData() {
        viewModelScope.launch(Dispatchers.IO) {
            drawingDao.deleteAllDrawings()
        }
    }

    private fun observeAuthChanges() {
        viewModelScope.launch {
            authRepository.observeCurrentUser().collectLatest { user ->
                if (user == null) {
                    _uiState.value = AuthUiState.Initial
                    _inviteCode.value = null
                    clearLocalData()
                } else {
                    _inviteCode.value = user.inviteCode
                    if (user.coupleId != null) {
                        coupleRepository.observeCouple(user.coupleId).collectLatest { couple ->
                            if (couple != null) {
                                _uiState.value = AuthUiState.Coupled(user, couple)
                            } else {
                                _uiState.value = AuthUiState.Authenticated(user)
                                clearLocalData()
                            }
                        }
                    } else {
                        _uiState.value = AuthUiState.Authenticated(user)
                        clearLocalData()
                    }
                }
            }
        }
    }

    fun signIn() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            signInAnonymouslyUseCase().onFailure {
                _errorMessage.value = it.localizedMessage ?: "로그인에 실패했습니다."
            }
            _isLoading.value = false
        }
    }

    fun generateCode() {
        viewModelScope.launch {
            val currentState = _uiState.value
            if (currentState is AuthUiState.Authenticated) {
                _isLoading.value = true
                _errorMessage.value = null
                generateInviteCodeUseCase(currentState.user.uid).onFailure {
                    _errorMessage.value = it.localizedMessage ?: "초대 코드 생성 실패"
                }
                _isLoading.value = false
            }
        }
    }

    fun connect(code: String) {
        viewModelScope.launch {
            val currentState = _uiState.value
            if (currentState is AuthUiState.Authenticated) {
                _isLoading.value = true
                _errorMessage.value = null
                connectCoupleUseCase(currentState.user.uid, code).onFailure {
                    _errorMessage.value = it.localizedMessage ?: "연결에 실패했습니다."
                }
                _isLoading.value = false
            }
        }
    }

    fun disconnect() {
        viewModelScope.launch {
            val currentState = _uiState.value
            if (currentState is AuthUiState.Coupled) {
                _isLoading.value = true
                _errorMessage.value = null
                coupleRepository.disconnectCouple(currentState.couple.id).onFailure {
                    _errorMessage.value = it.localizedMessage ?: "연결 해제 실패"
                }
                _isLoading.value = false
            }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }
}
