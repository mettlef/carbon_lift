package com.carbonlift.app

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.carbonlift.app.ui.components.applySetKey
import org.junit.Assert.assertEquals
import org.junit.Test

class SetKeypadTest {
    @Test fun editsRespectSelectionAndCursor() {
        val selected = TextFieldValue("125", TextRange(1, 3))
        assertEquals("10", selected.applySetKey("0").text)
        assertEquals("1", selected.applySetKey("b").text)
        assertEquals("25", selected.copy(selection = TextRange(1)).applySetKey("b").text)
    }

    @Test fun decimalAndStepKeys() {
        val weight = TextFieldValue("20.5", TextRange(4))
        assertEquals(weight, weight.applySetKey("."))
        assertEquals("21.5", weight.applySetKey("+").text)
        assertEquals("0", TextFieldValue("0").applySetKey("−").text)
    }
}
