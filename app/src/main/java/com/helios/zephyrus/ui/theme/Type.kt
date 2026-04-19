package com.helios.zephyrus.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.Font
import com.helios.zephyrus.R

// Set of Material typography styles to start with
val AppFont = FontFamily(
    Font(R.font.disketbold)
)
val Typography = Typography().run {
    copy(
        displayLarge = displayLarge.copy(fontFamily = AppFont),
        displayMedium = displayMedium.copy(fontFamily = AppFont),
        displaySmall = displaySmall.copy(fontFamily = AppFont),

        headlineLarge = headlineLarge.copy(fontFamily = AppFont),
        headlineMedium = headlineMedium.copy(fontFamily = AppFont),
        headlineSmall = headlineSmall.copy(fontFamily = AppFont),

        titleLarge = titleLarge.copy(fontFamily = AppFont),
        titleMedium = titleMedium.copy(fontFamily = AppFont),
        titleSmall = titleSmall.copy(fontFamily = AppFont),

        bodyLarge = bodyLarge.copy(fontFamily = AppFont),
        bodyMedium = bodyMedium.copy(fontFamily = AppFont),
        bodySmall = bodySmall.copy(fontFamily = AppFont),

        labelLarge = labelLarge.copy(fontFamily = AppFont),
        labelMedium = labelMedium.copy(fontFamily = AppFont),
        labelSmall = labelSmall.copy(fontFamily = AppFont)
    )
}