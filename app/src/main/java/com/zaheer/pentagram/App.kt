package com.zaheer.pentagram

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit

@Composable
fun App(modifier: Modifier = Modifier) {
    val context = LocalContext.current

    val sharedPref = remember {
        context.getSharedPreferences(
            "pentagramPrefs",
            Context.MODE_PRIVATE
        )
    }

    val cellAngles = remember { cellAnglesL }

    val fontSizeSp = remember {
        mutableFloatStateOf(
            sharedPref.getFloat("saved_fontSize", 20f)
        )
    }
    val inputEbarat = remember {
        val saved = sharedPref.getString("ebaraatPref", null)

        mutableStateListOf(
            *(if (saved.isNullOrBlank()) {
                defaultNames
            } else {
                saved.split("|")
            }).toTypedArray()
        )
    }

    fun saveEbarat() {
        sharedPref.edit {
            putString("ebaraatPref", inputEbarat.joinToString("|"))
        }
    }

    var showPentagram by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize().padding(8.dp)
            .background(brush = warmEditorialGradient)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.White.copy(alpha = 0.95f)
            )
        ) {
            Text(
                text = stringResource(R.string.app_name),
                modifier = Modifier
                    .fillMaxWidth(),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            inputEbarat.forEachIndexed { index, value ->
                CustomOutlinedTextField(
                    value = value,
                    onValueChange = {
                        inputEbarat[index] = it
                        showPentagram = false
                        saveEbarat()
                    },
                    label = "İfade etmek ${index + 1}",
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(
                    12.dp,
                    Alignment.CenterHorizontally
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Show Pentagram button
                Button(
                    onClick = {
                        showPentagram = !showPentagram
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF3949AB)
                    ),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 6.dp,
                        pressedElevation = 2.dp
                    )
                ) {
                    Text(
                        text = "Pentagram'ı göster",
                        fontWeight = FontWeight.Bold
                    )
                }

                // Clear all textboxes button
                OutlinedButton(
                    onClick = {
                        inputEbarat.indices.forEach {
                            inputEbarat[it] = ""
                        }
                        saveEbarat()
                        showPentagram = false
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color(0xFFD32F2F)
                    ),
                    border = BorderStroke(1.dp, Color(0xFFD32F2F))
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Clear all"
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Temizle",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (showPentagram) {
                GeometricFigureWithText(
                    ebaraat = inputEbarat,
                    fontSize = fontSizeSp.floatValue.sp,
                    cellAngles = cellAngles,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .padding(8.dp)
                )
                FontSizeView(
                    fontSizeSp = fontSizeSp.floatValue,
                    onFontSizeChange = { newSize ->
                        fontSizeSp.floatValue = newSize
                        sharedPref.edit {
                            putFloat("saved_fontSize", newSize)
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun FontSizeView(
    fontSizeSp: Float,
    onFontSizeChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {

        OutlinedButton(
            onClick = {
                if (fontSizeSp > 8f) {
                    onFontSizeChange(fontSizeSp - 2f)
                }
            }
        ) {
            Text("A-")
        }

        Box(
            modifier = Modifier.padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("${fontSizeSp.toInt()} sp")
        }

        OutlinedButton(
            onClick = {
                if (fontSizeSp < 48f) {
                    onFontSizeChange(fontSizeSp + 2f)
                }
            }
        ) {
            Text("A+")
        }
    }
}


