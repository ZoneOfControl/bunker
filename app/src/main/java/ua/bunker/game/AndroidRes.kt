package ua.bunker.game

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

/** Шрифти й картинки на Android (на Mac — у Main.kt). */
@Composable
fun appFonts(): AppFonts = remember {
    AppFonts(
        display = FontFamily(Font(R.font.oswald_semibold, FontWeight.SemiBold), Font(R.font.oswald_bold, FontWeight.Bold)),
        body = FontFamily(Font(R.font.rubik_regular), Font(R.font.rubik_medium, FontWeight.Medium), Font(R.font.rubik_bold, FontWeight.Bold)),
        glitch = FontFamily(Font(R.font.rubik_glitch)),
    )
}

@Composable
fun brandImage(name: String): Painter = painterResource(if (name == "logo") R.drawable.logo else R.drawable.card_back)
