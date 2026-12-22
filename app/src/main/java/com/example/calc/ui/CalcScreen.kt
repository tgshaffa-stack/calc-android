package com.example.calc.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.calc.Accent
import com.example.calc.Calculator
import com.example.calc.CalcUiState
import com.example.calc.CalcViewModel

@Composable
fun CalcScreen(viewModel: CalcViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CalcTheme(accent = state.accent) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF12121C), Color(0xFF05050A)))),
        ) {
            LiquidBackground(accent = state.accent)
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                TopBar(
                    scientific = state.scientific,
                    onToggleScientific = viewModel::toggleScientific,
                    onHistory = viewModel::openHistory,
                    onSettings = viewModel::openSettings,
                )
                Display(state, onSolve = viewModel::openSolution, modifier = Modifier.weight(1f))
                Keypad(state = state, onKey = viewModel::onKey)
            }
        }
        if (state.historyOpen) {
            HistorySheet(
                history = state.history,
                onDismiss = viewModel::closeHistory,
                onPick = viewModel::useHistoryResult,
                onClear = viewModel::clearHistory,
            )
        }
        if (state.settingsOpen) {
            SettingsSheet(
                accent = state.accent,
                onAccent = viewModel::setAccent,
                onDismiss = viewModel::closeSettings,
            )
        }
        if (state.fractionOpen) {
            FractionSheet(
                onDismiss = viewModel::closeFractions,
                onInsert = viewModel::insertExpression,
            )
        }
        if (state.solutionOpen) {
            SolutionSheet(lines = state.solution, onDismiss = viewModel::closeSolution)
        }
    }
}

/** Soft colored blobs over the dark gradient: fake blur with radial gradients only. */
@Composable
private fun LiquidBackground(accent: Accent) {
    val colors = glowColors(accent)
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        fun blob(color: Color, cx: Float, cy: Float, radius: Float, alpha: Float) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = alpha), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = radius,
                ),
                radius = radius,
                center = Offset(cx, cy),
            )
        }

        blob(colors[0], w * 0.12f, h * 0.10f, w * 0.85f, 0.32f)
        blob(colors[1], w * 0.95f, h * 0.42f, w * 0.75f, 0.20f)
        blob(colors[2], w * 0.15f, h * 0.92f, w * 0.90f, 0.16f)
    }
}

@Composable
private fun TopBar(
    scientific: Boolean,
    onToggleScientific: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Калькулятор",
            color = Color.White.copy(alpha = 0.85f),
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
        )
        ScientificChip(active = scientific, onClick = onToggleScientific)
        Spacer(Modifier.width(4.dp))
        IconButton(onClick = onHistory) {
            Icon(
                Icons.Filled.List,
                contentDescription = "История",
                tint = Color.White.copy(alpha = 0.8f),
            )
        }
        IconButton(onClick = onSettings) {
            Icon(
                Icons.Filled.Settings,
                contentDescription = "Настройки",
                tint = Color.White.copy(alpha = 0.8f),
            )
        }
    }
}

@Composable
private fun ScientificChip(active: Boolean, onClick: () -> Unit) {
    val accent = LocalAccent.current
    Box(
        Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f))
            .border(
                1.dp,
                if (active) accent.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.15f),
                RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(
            text = "науч",
            color = if (active) accent else Color.White.copy(alpha = 0.8f),
            fontSize = 13.sp,
        )
    }
}

@Composable
private fun Display(state: CalcUiState, onSolve: () -> Unit, modifier: Modifier = Modifier) {
    val scroll = rememberScrollState()
    val canSolve = remember(state.input) {
        state.input.isNotBlank() && Calculator.evaluateOrNull(state.input) != null
    }
    LaunchedEffect(state.bigText) {
        scroll.scrollTo(scroll.maxValue)
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.Bottom,
    ) {
        Text(
            text = state.smallText,
            color = Color.White.copy(alpha = 0.5f),
            fontSize = 18.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            Text(
                text = state.bigText,
                color = if (state.error) Color(0xFFFF6B6B) else Color.White,
                fontSize = 56.sp,
                fontWeight = FontWeight.Light,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.horizontalScroll(scroll),
            )
        }
        if (canSolve) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "решение по шагам",
                color = LocalAccent.current,
                fontSize = 13.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .clickable(onClick = onSolve)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

private val OPERATOR_KEYS = setOf("÷", "×", "−", "+", "%", "C")

@Composable
private fun Keypad(state: CalcUiState, onKey: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (state.scientific) {
            ScientificPad(onKey)
        }

        val rows = listOf(
            listOf("C", "⌫", "%", "÷"),
            listOf("7", "8", "9", "×"),
            listOf("4", "5", "6", "−"),
            listOf("1", "2", "3", "+"),
            listOf("(", ")", "0", "."),
        )
        rows.forEach { row ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { key ->
                    GlassButton(
                        label = key,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        accent = key in OPERATOR_KEYS,
                        onClick = { onKey(key) },
                    )
                }
            }
        }

        GlassButton(
            label = "=",
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            accent = true,
            onClick = { onKey("=") },
        )
    }
}

@Composable
private fun ScientificPad(onKey: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(40.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("√", "x²", "xʸ", "sin").forEach { key ->
                GlassButton(
                    label = key,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    accent = true,
                    onClick = { onKey(key) },
                )
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .height(40.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("cos", "tan", "π", "a/b").forEach { key ->
                GlassButton(
                    label = key,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    accent = true,
                    onClick = { onKey(key) },
                )
            }
        }
    }
}

/** Liquid-glass key: translucent gradient, thin white border, press scale + fade, haptics. */
@Composable
private fun GlassButton(
    label: String,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    onClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val accentColor = LocalAccent.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.95f else 1f, label = "scale")
    val alpha by animateFloatAsState(if (pressed) 0.75f else 1f, label = "alpha")

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.06f)),
                ),
            )
            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (accent) accentColor else Color.White,
            fontSize = if (label.length > 1) 17.sp else 22.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsSheet(
    accent: Accent,
    onAccent: (Accent) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF14141C),
        contentColor = Color.White,
        dragHandle = { BottomSheetDefaults.DragHandle(color = Color.White.copy(alpha = 0.3f)) },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = "Настройки",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(20.dp))
            Text(
                text = "Акцентный цвет",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 14.sp,
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Accent.entries.forEach { option ->
                    val selected = option == accent
                    val color = accentColor(option)
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) color.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.08f))
                            .border(
                                1.dp,
                                if (selected) color else Color.White.copy(alpha = 0.18f),
                                RoundedCornerShape(16.dp),
                            )
                            .clickable { onAccent(option) }
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = option.label,
                            color = if (selected) Color.Black else Color.White,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                }
            }
        }
    }
}
