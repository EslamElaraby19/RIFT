package com.pixelbytes.riftcoach.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.pixelbytes.riftcoach.R

/** Body and UI face: Cairo covers both Latin and Arabic, so every app language shares one voice. */
val BodyFamily = FontFamily(
    Font(R.font.cairo_regular, FontWeight.Normal),
    Font(R.font.cairo_medium, FontWeight.Medium),
    Font(R.font.cairo_semibold, FontWeight.SemiBold),
    Font(R.font.cairo_bold, FontWeight.Bold),
)

/** Display face for the wordmark and tier badges: Cinzel's carved capitals nod to the game's titling. */
val DisplayFamily = FontFamily(
    Font(R.font.cinzel_semibold, FontWeight.SemiBold),
    Font(R.font.cinzel_bold, FontWeight.Bold),
    Font(R.font.cinzel_black, FontWeight.Black),
)

/** Wordmark in Cinzel with wide tracking. */
val Wordmark = TextStyle(fontFamily = DisplayFamily, fontWeight = FontWeight.Bold, fontSize = 27.sp, letterSpacing = 7.sp)

/** RIFT's type scale: Cairo for everything that may be Arabic, Cinzel for display-only lettering. */
val RiftTypography: Typography = Typography().run {
    copy(
        displayLarge = displayLarge.copy(fontFamily = DisplayFamily, fontWeight = FontWeight.Bold, fontSize = 52.sp, lineHeight = 60.sp),
        displayMedium = displayMedium.copy(fontFamily = DisplayFamily, fontWeight = FontWeight.Bold, fontSize = 42.sp, lineHeight = 50.sp),
        displaySmall = displaySmall.copy(fontFamily = DisplayFamily, fontWeight = FontWeight.SemiBold, fontSize = 34.sp, lineHeight = 42.sp),
        headlineLarge = headlineLarge.copy(fontFamily = BodyFamily, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 38.sp),
        headlineMedium = headlineMedium.copy(fontFamily = BodyFamily, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 34.sp),
        headlineSmall = headlineSmall.copy(fontFamily = BodyFamily, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 30.sp),
        titleLarge = titleLarge.copy(fontFamily = BodyFamily, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp),
        titleMedium = titleMedium.copy(fontFamily = BodyFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp),
        titleSmall = titleSmall.copy(fontFamily = BodyFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 21.sp),
        bodyLarge = bodyLarge.copy(fontFamily = BodyFamily, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
        bodyMedium = bodyMedium.copy(fontFamily = BodyFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp),
        bodySmall = bodySmall.copy(fontFamily = BodyFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 18.sp),
        labelLarge = labelLarge.copy(fontFamily = BodyFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
        labelMedium = labelMedium.copy(fontFamily = BodyFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 17.sp),
        labelSmall = labelSmall.copy(fontFamily = BodyFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 15.sp),
    )
}
