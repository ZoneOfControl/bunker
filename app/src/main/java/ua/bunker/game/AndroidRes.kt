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
    // ельфійська: усе тенгваром (латиниця й цифри беруться із системного шрифту)
    if (I18n.lang == Lang.ELF) FontFamily(Font(R.font.tengwar)).let { return@remember AppFonts(it, it, it) }
    AppFonts(
        display = FontFamily(Font(R.font.oswald_semibold, FontWeight.SemiBold), Font(R.font.oswald_bold, FontWeight.Bold)),
        body = FontFamily(Font(R.font.rubik_regular), Font(R.font.rubik_medium, FontWeight.Medium), Font(R.font.rubik_bold, FontWeight.Bold)),
        glitch = FontFamily(Font(R.font.rubik_glitch)),
    )
}

@Composable
fun brandImage(name: String): Painter = painterResource(if (name == "logo") R.drawable.logo else R.drawable.card_back)
