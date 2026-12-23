package com.yourapp.pdfreader.ui.reader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.yourapp.pdfreader.ui.components.PillButton
import com.yourapp.pdfreader.ui.theme.IosTokens
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoToPageSheet(
    current: Int,
    total: Int,
    onDismiss: () -> Unit,
    onGo: (Int) -> Unit
) {
    val maxIndex = (total - 1).coerceAtLeast(0)
    var slider by remember(current) { mutableFloatStateOf(current.coerceIn(0, maxIndex).toFloat()) }
    var text by remember(current) { mutableStateOf("${current.coerceIn(0, maxIndex) + 1}") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = IosTokens.SheetShape,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text(
                text = "Go to page",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            if (total > 1) {
                Slider(
                    value = slider,
                    onValueChange = {
                        slider = it
                        text = "${it.roundToInt() + 1}"
                    },
                    valueRange = 0f..maxIndex.toFloat()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { input ->
                        val digits = input.filter(Char::isDigit).take(6)
                        text = digits
                        digits.toIntOrNull()?.let { pageNum ->
                            slider = (pageNum - 1).coerceIn(0, maxIndex).toFloat()
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = IosTokens.ControlShape,
                    label = { Text("Page (1–$total)") },
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(12.dp))
                PillButton(
                    label = "Go",
                    onClick = { onGo(slider.roundToInt().coerceIn(0, maxIndex)) }
                )
            }
        }
    }
}
