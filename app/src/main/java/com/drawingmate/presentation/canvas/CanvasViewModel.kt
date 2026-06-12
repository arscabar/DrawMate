package com.drawingmate.presentation.canvas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.drawingmate.domain.model.Drawing
import com.drawingmate.domain.model.Stroke
import com.drawingmate.domain.usecase.SubmitDrawingUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Stack
import javax.inject.Inject

data class CanvasUiState(
    val strokes: List<Stroke> = emptyList(),
    val currentStrokeColor: Int = 0xFFFE5F55.toInt(), // Vibrant Coral Pink
    val currentStrokeWidth: Float = 12f,
    val isQuizMode: Boolean = false,
    val prompt: String = "",
    val isSaving: Boolean = false,
    val isSaveSuccess: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class CanvasViewModel @Inject constructor(
    private val submitDrawingUseCase: SubmitDrawingUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(CanvasUiState())
    val uiState: StateFlow<CanvasUiState> = _uiState.asStateFlow()

    private val undoStack = Stack<List<Stroke>>()
    private val redoStack = Stack<List<Stroke>>()

    fun changeColor(color: Int) {
        _uiState.value = _uiState.value.copy(currentStrokeColor = color)
    }

    fun changeWidth(width: Float) {
        _uiState.value = _uiState.value.copy(currentStrokeWidth = width)
    }

    fun setQuizMode(isQuiz: Boolean) {
        _uiState.value = _uiState.value.copy(isQuizMode = isQuiz)
    }

    fun changePrompt(prompt: String) {
        _uiState.value = _uiState.value.copy(prompt = prompt)
    }

    fun addStroke(stroke: Stroke) {
        redoStack.clear()
        val currentStrokes = _uiState.value.strokes
        undoStack.push(currentStrokes)
        _uiState.value = _uiState.value.copy(strokes = currentStrokes + stroke)
    }

    fun undo() {
        if (undoStack.isNotEmpty()) {
            val currentStrokes = _uiState.value.strokes
            redoStack.push(currentStrokes)

            val previousStrokes = undoStack.pop()
            _uiState.value = _uiState.value.copy(strokes = previousStrokes)
        }
    }

    fun redo() {
        if (redoStack.isNotEmpty()) {
            val currentStrokes = _uiState.value.strokes
            undoStack.push(currentStrokes)

            val nextStrokes = redoStack.pop()
            _uiState.value = _uiState.value.copy(strokes = nextStrokes)
        }
    }

    fun clearCanvas() {
        if (_uiState.value.strokes.isNotEmpty()) {
            redoStack.clear()
            undoStack.push(_uiState.value.strokes)
            _uiState.value = _uiState.value.copy(strokes = emptyList())
        }
    }

    fun submitDrawing(userId: String, coupleId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true, error = null)
            val formatter = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
            formatter.timeZone = java.util.TimeZone.getTimeZone("Asia/Seoul")
            val today = formatter.format(Date())
            
            val drawing = Drawing(
                userId = userId,
                coupleId = coupleId,
                missionDate = today,
                isQuiz = _uiState.value.isQuizMode,
                prompt = if (_uiState.value.isQuizMode) _uiState.value.prompt else "",
                isGuessed = false,
                strokes = _uiState.value.strokes,
                createdAt = System.currentTimeMillis()
            )
            
            submitDrawingUseCase(drawing)
                .onSuccess {
                    _uiState.value = _uiState.value.copy(isSaving = false, isSaveSuccess = true)
                }
                .onFailure {
                    _uiState.value = _uiState.value.copy(
                        isSaving = false,
                        error = it.localizedMessage ?: "그림 저장 중 오류가 발생했습니다."
                    )
                }
        }
    }

    fun resetSaveSuccess() {
        _uiState.value = _uiState.value.copy(isSaveSuccess = false)
    }
}
