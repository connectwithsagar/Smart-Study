package com.example.smartstudy.ui.scan

import android.graphics.Bitmap
import androidx.lifecycle.*
import com.example.smartstudy.ai.AIBrain
import com.example.smartstudy.ai.QuizSession
import com.example.smartstudy.ai.StudySummary
import com.example.smartstudy.data.local.NoteDao
import com.example.smartstudy.data.local.NoteEntity
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class ScanViewModel : ViewModel() {
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    private var job: Job? = null
    private var generation = 0
    private val _extractedText = MutableLiveData<String?>()
    val extractedText: LiveData<String?> = _extractedText
    private val _studySummary = MutableLiveData<StudySummary?>()
    val studySummary: LiveData<StudySummary?> = _studySummary
    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading
    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error
    enum class SaveState { IDLE, SAVING, SAVED, FAILED }
    private val _saveState = MutableLiveData(SaveState.IDLE)
    val saveState: LiveData<SaveState> = _saveState
    var quizSession: QuizSession? = null
        private set

    fun processImage(bitmap: Bitmap, rotation: Int) {
        clearResults()
        val token = generation
        _isLoading.value = true
        job = viewModelScope.launch {
            try {
                val result = recognizer.process(InputImage.fromBitmap(bitmap, rotation)).await()
                if (token == generation) {
                    _extractedText.value = result.text.take(AIBrain.MAX_TEXT_LENGTH)
                    if (result.text.isBlank()) _error.value = "No readable text. Type or paste your notes instead."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (token == generation) _error.value = "Unable to read this image. Try again or enter notes manually."
            } finally {
                if (token == generation) _isLoading.value = false
            }
        }
    }

    fun summarizeAndGenerateQuiz(text: String) {
        if (_isLoading.value == true) return
        job?.cancel()
        val token = ++generation
        _error.value = null
        _studySummary.value = null
        quizSession = null
        _saveState.value = SaveState.IDLE
        _isLoading.value = true
        job = viewModelScope.launch {
            try {
                val summary = withContext(Dispatchers.Default) { AIBrain.process(text) }
                if (token == generation) {
                    quizSession = QuizSession(summary.questions)
                    _studySummary.value = summary
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalArgumentException) {
                if (token == generation) _error.value = e.message ?: "Check your notes and try again."
            } catch (e: Exception) {
                if (token == generation) _error.value = "Unable to prepare the study material."
            } finally {
                if (token == generation) _isLoading.value = false
            }
        }
    }

    fun saveQuiz(dao: NoteDao) {
        val session = quizSession ?: return
        val summary = _studySummary.value ?: return
        if (!session.complete || session.questions.isEmpty()) return
        if (_saveState.value == SaveState.SAVING || _saveState.value == SaveState.SAVED) return
        _saveState.value = SaveState.SAVING
        val token = generation
        viewModelScope.launch {
            try {
                dao.insertNote(NoteEntity(rawText = summary.originalText, summary = summary.summarizedText,
                    quizScore = session.percentage, date = System.currentTimeMillis()))
                if (generation == token) _saveState.value = SaveState.SAVED
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (generation == token) _saveState.value = SaveState.FAILED
            }
        }
    }

    fun clearResults() {
        generation++
        job?.cancel()
        _extractedText.value = null
        _studySummary.value = null
        _error.value = null
        _isLoading.value = false
        quizSession = null
        _saveState.value = SaveState.IDLE
    }

    override fun onCleared() {
        recognizer.close()
        super.onCleared()
    }
}
