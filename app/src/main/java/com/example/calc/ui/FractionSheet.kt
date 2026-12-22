package com.example.calc.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calc.CalculatorException
import com.example.calc.Rational

data class FractionTerm(
    val numerator: String = "",
    val denominator: String = "",
    val operator: String = "+",
)

private val OPERATORS = listOf("+", "−", "×", "÷")

/**
 * Visual fraction editor: stacked numerator / line / denominator cards,
 * several fractions joined by an operator, exact result, insert into the main input.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FractionSheet(
    onDismiss: () -> Unit,
    onInsert: (String) -> Unit,
) {
    val accent = LocalAccent.current
    var terms by remember { mutableStateOf(listOf(FractionTerm())) }

    val expression = remember(terms) { buildExpression(terms) }
    val result = remember(terms) { runCatching { evaluateTerms(terms) }.getOrNull() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF14141C),
        contentColor = Color.White,
        dragHandle = { BottomSheetDefaults.DragHandle(color = Color.White.copy(alpha = 0.3f)) },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = "Дроби",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(16.dp))

            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                terms.forEachIndexed { index, term ->
                    if (index > 0) {
                        OperatorChip(term.operator) { newOperator ->
                            terms = terms.toMutableList().also {
                                it[index] = it[index].copy(operator = newOperator)
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    FractionCard(
                        term = term,
                        onChange = { updated ->
                            terms = terms.toMutableList().also { it[index] = updated }
                        },
                        removable = terms.size > 1,
                        onRemove = {
                            terms = terms.filterIndexed { i, _ -> i != index }
                        },
                    )
                    Spacer(Modifier.width(10.dp))
                }
                AddFractionButton { terms = terms + FractionTerm() }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = if (result != null) {
                    "= ${result.toFractionString()} ≈ ${result.toDecimalString()}"
                } else {
                    "Проверь знаменатели: делить на ноль нельзя"
                },
                color = if (result != null) accent else Color(0xFFFF6B6B),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
            )

            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SheetButton("Вставить в пример", Modifier.weight(1f), primary = false) {
                    onInsert(expression)
                }
                SheetButton("Результат", Modifier.weight(1f), primary = true) {
                    result?.let { onInsert("(${it.toFractionString()})") }
                }
            }
        }
    }
}

private fun terminalText(term: FractionTerm): String {
    val numerator = term.numerator.ifBlank { "0" }
    val denominator = term.denominator.ifBlank { "1" }
    return "($numerator/$denominator)"
}

private fun buildExpression(terms: List<FractionTerm>): String =
    terms.mapIndexed { index, term ->
        val prefix = if (index == 0) "" else " ${term.operator} "
        prefix + terminalText(term)
    }.joinToString("")

private fun evaluateTerms(terms: List<FractionTerm>): Rational {
    var value = Rational.parse(terms.first().numerator, terms.first().denominator)
    terms.drop(1).forEach { term ->
        val next = Rational.parse(term.numerator, term.denominator)
        value = when (term.operator) {
            "+" -> value + next
            "−" -> value - next
            "×" -> value * next
            "÷" -> value / next
            else -> throw CalculatorException()
        }
    }
    return value
}

@Composable
private fun FractionCard(
    term: FractionTerm,
    onChange: (FractionTerm) -> Unit,
    removable: Boolean,
    onRemove: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.width(76.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            NumberField(term.numerator, hint = "0") { onChange(term.copy(numerator = it)) }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(Color.White.copy(alpha = 0.7f)),
            )
            NumberField(term.denominator, hint = "1") { onChange(term.copy(denominator = it)) }
        }
        Box(Modifier.height(20.dp), contentAlignment = Alignment.Center) {
            if (removable) {
                Text(
                    text = "убрать",
                    color = Color.White.copy(alpha = 0.4f),
                    fontSize = 11.sp,
                    modifier = Modifier
                        .clickable(onClick = onRemove)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun NumberField(value: String, hint: String, onValueChange: (String) -> Unit) {
    BasicTextField(
        value = value,
        onValueChange = { text ->
            onValueChange(text.filter { it.isDigit() || it == '-' }.take(12))
        },
        textStyle = TextStyle(
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        ),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier
            .width(76.dp)
            .height(40.dp),
        decorationBox = { innerTextField ->
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (value.isEmpty()) {
                    Text(hint, color = Color.White.copy(alpha = 0.3f), fontSize = 20.sp)
                }
                innerTextField()
            }
        },
    )
}

@Composable
private fun OperatorChip(operator: String, onCycle: (String) -> Unit) {
    val accent = LocalAccent.current
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f))
            .clickable {
                val next = OPERATORS[(OPERATORS.indexOf(operator) + 1) % OPERATORS.size]
                onCycle(next)
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(operator, color = accent, fontSize = 22.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun AddFractionButton(onClick: () -> Unit) {
    val accent = LocalAccent.current
    Box(
        Modifier
            .width(70.dp)
            .height(100.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "+ дробь",
            color = accent,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SheetButton(
    label: String,
    modifier: Modifier,
    primary: Boolean,
    onClick: () -> Unit,
) {
    val accent = LocalAccent.current
    Box(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (primary) accent else Color.White.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (primary) Color.Black else Color.White,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
        )
    }
}
