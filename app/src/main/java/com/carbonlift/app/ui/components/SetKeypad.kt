package com.carbonlift.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardHide
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.ExperimentalComposeUiApi
import kotlinx.coroutines.awaitCancellation
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonlift.app.R
import com.carbonlift.app.ui.theme.LocalCarbonLiftColors
import java.math.BigDecimal

private class SetKeypad {
    var onKey by mutableStateOf<((String) -> Unit)?>(null)
    var decimal by mutableStateOf(false)
}

private val LocalSetKeypad = staticCompositionLocalOf<SetKeypad> { error("Missing SetEditorList") }

@Composable
fun SetEditorList(
    modifier: Modifier,
    contentPadding: PaddingValues,
    content: LazyListScope.() -> Unit
) {
    val keypad = remember { SetKeypad() }
    val focus = LocalFocusManager.current
    val close = { focus.clearFocus(force = true) }
    BackHandler(enabled = keypad.onKey != null, onBack = close)
    CompositionLocalProvider(LocalSetKeypad provides keypad) {
        Column(modifier.fillMaxWidth().imePadding()) {
            LazyColumn(Modifier.weight(1f), contentPadding = contentPadding, content = content)
            keypad.onKey?.let { onKey ->
                NumberPad(keypad.decimal, onKey, close)
            }
        }
    }
}

@Composable
private fun NumberPad(decimal: Boolean, onKey: (String) -> Unit, close: () -> Unit) {
    val colors = LocalCarbonLiftColors.current
    val rows = listOf("123h", "456+", "789−", if (decimal) ".0bd" else " 0bd")
    BoxWithConstraints(Modifier.fillMaxWidth().background(colors.sheetSurface)) {
        val keyHeight = minOf(46.dp, maxHeight * 0.15f)
        Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    row.forEach { key ->
                        val size = Modifier.weight(1f).height(keyHeight)
                        if (key == ' ') {
                            Spacer(size)
                        } else {
                            Box(
                                size.clip(RoundedCornerShape(10.dp))
                                    .background(if (key == 'd') colors.successGreen else colors.surfaceElevated)
                                    .clickable { if (key == 'h' || key == 'd') close() else onKey(key.toString()) },
                                contentAlignment = Alignment.Center
                            ) {
                                when (key) {
                                    'h' -> Icon(Icons.Default.KeyboardHide, stringResource(R.string.close), tint = colors.textPrimary)
                                    'b' -> Icon(Icons.AutoMirrored.Filled.Backspace, stringResource(R.string.remove), tint = colors.textPrimary)
                                    'd' -> Icon(Icons.Default.Check, stringResource(R.string.done), tint = Color.White)
                                    else -> Text(key.toString(), color = colors.textPrimary, fontSize = 21.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun TextFieldValue.applySetKey(key: String): TextFieldValue {
    val start = selection.min
    val end = selection.max
    if (key == "+" || key == "−") {
        val number = text.replace(',', '.').toBigDecimalOrNull() ?: BigDecimal.ZERO
        val step = if (key == "+") BigDecimal.ONE else BigDecimal.ONE.negate()
        val result = (number + step).max(BigDecimal.ZERO).stripTrailingZeros().toPlainString()
        return TextFieldValue(result, TextRange(result.length))
    }
    val from = if (key == "b" && start == end) (start - 1).coerceAtLeast(0) else start
    val insertion = if (key == "b") "" else key
    val result = text.replaceRange(from, end, insertion)
    if (result.count { it == '.' || it == ',' } > 1) return this
    return TextFieldValue(result, TextRange(from + insertion.length))
}

@Composable
@OptIn(ExperimentalComposeUiApi::class)
fun CompactNumericCell(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Decimal,
    isCompleted: Boolean = false
) {
    val colors = LocalCarbonLiftColors.current
    val keypad = LocalSetKeypad.current
    var focused by remember { mutableStateOf(false) }
    var selection by remember { mutableStateOf(TextRange.Zero) }
    val field = TextFieldValue(value, selection)
    val update: (TextFieldValue) -> Unit = {
        selection = it.selection
        if (it.text != value) onValueChange(it.text)
    }
    if (focused) {
        val handle by rememberUpdatedState<(String) -> Unit> { update(field.applySetKey(it)) }
        DisposableEffect(keypad, keyboardType) {
            val handler: (String) -> Unit = { handle(it) }
            keypad.decimal = keyboardType == KeyboardType.Decimal
            keypad.onKey = handler
            onDispose { if (keypad.onKey === handler) keypad.onKey = null }
        }
    }
    val shape = RoundedCornerShape(8.dp)
    // Keep native cursor positioning and selection while supplying our own keys.
    InterceptPlatformTextInput(interceptor = { _, _ -> awaitCancellation() }) {
        BasicTextField(
            value = field,
            onValueChange = update,
            modifier = modifier.height(34.dp)
                .onFocusChanged { focused = it.isFocused }
                .clip(shape)
                .background(if (isCompleted) Color.Transparent else colors.surfaceElevated)
                .then(if (focused) Modifier.border(1.dp, colors.primaryBlue, shape) else Modifier)
                .padding(horizontal = 4.dp),
            singleLine = true,
            textStyle = TextStyle(
                color = colors.textPrimary, fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center
            ),
            cursorBrush = SolidColor(colors.primaryBlue),
            decorationBox = { inner ->
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (value.isEmpty()) Text(placeholder, color = colors.textTertiary, fontSize = 14.sp)
                    inner()
                }
            }
        )
    }
}
