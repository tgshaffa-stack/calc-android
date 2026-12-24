package com.example.calc

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class Accent(val label: String) {
    RED("Красный"),
    GREEN("Зелёный"),
}

data class HistoryEntry(val expression: String, val result: String)

data class CalcUiState(
    val input: String = "",
    val result: String? = null,
    val evaluated: Boolean = false,
    val error: Boolean = false,
    val scientific: Boolean = false,
    val historyOpen: Boolean = false,
    val settingsOpen: Boolean = false,
    val fractionOpen: Boolean = false,
    val solutionOpen: Boolean = false,
    val solution: List<String> = emptyList(),
    val history: List<HistoryEntry> = emptyList(),
    val accent: Accent = Accent.RED,
) {
    /** Large line: what the user is typing, or the result after "=". */
    val bigText: String
        get() = when {
            error -> "Ошибка"
            evaluated && result != null -> result
            input.isBlank() -> "0"
            else -> input
        }

    /** Small line above: the expression, or a live preview of the result. */
    val smallText: String
        get() = when {
            error -> input
            evaluated -> if (input.isBlank()) "" else "$input ="
            else -> Calculator.evaluateOrNull(input)?.let { "= ${Calculator.format(it)}" } ?: ""
        }
}

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

/** Persists user settings (currently the accent color) in DataStore Preferences. */
class SettingsRepository(private val context: Context) {

    val accent: Flow<Accent> = context.settingsDataStore.data.map { prefs ->
        val stored = prefs[ACCENT_KEY]
        Accent.entries.firstOrNull { it.name == stored } ?: Accent.RED
    }

    suspend fun setAccent(accent: Accent) {
        context.settingsDataStore.edit { prefs -> prefs[ACCENT_KEY] = accent.name }
    }

    private companion object {
        val ACCENT_KEY = stringPreferencesKey("accent")
    }
}

class CalcViewModel(application: Application) : AndroidViewModel(application) {

    private val settings = SettingsRepository(application)
    private val _state = MutableStateFlow(CalcUiState())
    val state: StateFlow<CalcUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            settings.accent.collect { accent ->
                _state.update { it.copy(accent = accent) }
            }
        }
    }

    fun onKey(key: String) {
        when (key) {
            "C" -> clear()
            "⌫" -> backspace()
            "=" -> evaluateInput()
            "a/b" -> openFractions()
            else -> append(expand(key))
        }
    }

    private fun expand(key: String): String = when (key) {
        "√" -> "√("
        "x²" -> "^2"
        "xʸ" -> "^"
        "sin", "cos", "tan" -> "$key("
        else -> key
    }

    private fun clear() {
        _state.update { it.copy(input = "", result = null, evaluated = false, error = false) }
    }

    private fun backspace() {
        _state.update {
            if (it.evaluated || it.error) {
                it.copy(input = "", result = null, evaluated = false, error = false)
            } else {
                it.copy(input = it.input.dropLast(1))
            }
        }
    }

    private fun append(text: String) {
        _state.update { current ->
            var input = current.input
            var evaluated = current.evaluated
            var result = current.result

            if (current.error) {
                input = ""
                evaluated = false
                result = null
            }
            if (evaluated) {
                // An operator continues from the result, anything else starts fresh.
                val first = text.firstOrNull()
                input = if (first != null && first in "+−×÷^%") result.orEmpty() else ""
                evaluated = false
                result = null
            }
            if (text == ".") {
                val currentNumber = input.takeLastWhile { it.isDigit() || it == '.' }
                if ('.' in currentNumber) return@update current
            }

            current.copy(input = input + text, result = result, evaluated = evaluated, error = false)
        }
    }

    private fun evaluateInput() {
        val current = _state.value
        if (current.input.isBlank() || current.evaluated) return
        try {
            val balanced = Calculator.balanceParentheses(current.input)
            val formatted = Calculator.format(Calculator.evaluate(balanced))
            _state.update {
                it.copy(
                    input = balanced,
                    result = formatted,
                    evaluated = true,
                    error = false,
                    history = (listOf(HistoryEntry(balanced, formatted)) + it.history).take(MAX_HISTORY),
                )
            }
        } catch (_: CalculatorException) {
            _state.update { it.copy(error = true, evaluated = false, result = null) }
        }
    }

    fun toggleScientific() = _state.update { it.copy(scientific = !it.scientific) }

    fun openHistory() = _state.update { it.copy(historyOpen = true) }

    fun closeHistory() = _state.update { it.copy(historyOpen = false) }

    fun clearHistory() = _state.update { it.copy(history = emptyList()) }

    fun openSettings() = _state.update { it.copy(settingsOpen = true) }

    fun closeSettings() = _state.update { it.copy(settingsOpen = false) }

    fun openFractions() = _state.update { it.copy(fractionOpen = true) }

    fun closeFractions() = _state.update { it.copy(fractionOpen = false) }

    /** Opens the step-by-step solution for the current input. */
    fun openSolution() {
        val input = _state.value.input
        if (input.isBlank()) return
        val lines = runCatching { Calculator.solution(input) }.getOrDefault(emptyList())
        _state.update { it.copy(solutionOpen = true, solution = lines) }
    }

    fun closeSolution() = _state.update { it.copy(solutionOpen = false) }

    /** Text coming from the fraction editor, inserted at the end of the current input. */
    fun insertExpression(text: String) {
        _state.update {
            val base = if (it.evaluated || it.error) "" else it.input
            it.copy(
                input = base + text,
                result = null,
                evaluated = false,
                error = false,
                fractionOpen = false,
            )
        }
    }

    /** Tapping a history row inserts its result into the current input. */
    fun useHistoryResult(result: String) {
        _state.update {
            val input = if (it.input.isBlank() || it.evaluated || it.error) result else it.input + result
            it.copy(input = input, result = null, evaluated = false, error = false, historyOpen = false)
        }
    }

    fun setAccent(accent: Accent) {
        _state.update { it.copy(accent = accent) }
        viewModelScope.launch { settings.setAccent(accent) }
    }

    private companion object {
        const val MAX_HISTORY = 50
    }
}
