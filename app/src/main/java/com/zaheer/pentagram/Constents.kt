package com.zaheer.pentagram

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp

val defaultNames =
    listOf(
        "اللہ",
        "لطیف",
        "خبیر",
        "قدیر",
        "وہاب",
        "رزاق",
        "باعث",
        "وارث",
        "عزیز",
        "ہادی",
        "سلام",
        "مومن",
        "رحیم",
        "رحمن",
        "کریم",
        "باسط",
    )
val cellAnglesL =
    listOf(
        0f,                                      // [0] Central cell
        90f, -18f, 54f, -54f, 18f,              // [1..5] 5 small triangles
        36f, -72f, 0f, 72f, -36f,              // [6..10] 5 larger triangles
        36f, -81f, 0f, -108f, -36f               // [11..15] 5 outer arc strips
    )
val warmEditorialGradient = Brush.verticalGradient(
    colors = listOf(
        Color(0xFFFBF9F5), // Warm off-white at top
        Color(0xFFF2ECE1), // Soft sand / parchment middle
        Color(0xFFE6DEC8)  // Muted warm beige at bottom
    )
)