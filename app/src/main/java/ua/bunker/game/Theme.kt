package ua.bunker.game

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.random.Random

/** Кольори зі спільного Style (той самий набір, що й у веб-версії). */
object Pal {
    val Ink = Color(Style.INK)
    val Bg = Color(Style.BG)
    val Panel = Color(Style.PANEL)
    val PanelHi = Color(Style.PANEL_HI)
    val Line = Color(Style.LINE)
    val Yellow = Color(Style.YELLOW)
    val Band = Color(Style.BAND)
    val Red = Color(Style.RED)
    val Plaster = Color(Style.PLASTER)
    val Text = Color(Style.TEXT)
    val Muted = Color(Style.MUTED)
    fun frame(cat: String) = Color(Style.frame(cat))
}

/** Шрифти: Oswald — трафаретні заголовки, Rubik — текст, Rubik Glitch — шапки карток. */
class AppFonts(val display: FontFamily, val body: FontFamily, val glitch: FontFamily)

val LocalFonts = staticCompositionLocalOf<AppFonts> { error("Немає шрифтів") }

/** Скошений кут, як на рамках карток у коробці. */
fun chamfer(c: Dp = 12.dp): CutCornerShape = CutCornerShape(topEnd = c)
val CardShape = RoundedCornerShape(10.dp)

@Composable
fun ShelterTheme(content: @Composable () -> Unit) {
    val f = appFonts()
    val base = Typography()
    fun TextStyle.d() = copy(fontFamily = f.display, fontWeight = FontWeight.Bold)
    fun TextStyle.b() = copy(fontFamily = f.body)
    val typography = Typography(
        displayLarge = base.displayLarge.d(), displayMedium = base.displayMedium.d(), displaySmall = base.displaySmall.d(),
        headlineLarge = base.headlineLarge.d(), headlineMedium = base.headlineMedium.d(), headlineSmall = base.headlineSmall.d(),
        titleLarge = base.titleLarge.d(), titleMedium = base.titleMedium.b(), titleSmall = base.titleSmall.b(),
        bodyLarge = base.bodyLarge.b(), bodyMedium = base.bodyMedium.b(), bodySmall = base.bodySmall.b(),
        labelLarge = base.labelLarge.copy(fontFamily = f.display, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, letterSpacing = 0.6.sp),
        labelMedium = base.labelMedium.b(), labelSmall = base.labelSmall.b(),
    )
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Pal.Yellow, onPrimary = Pal.Ink,
            secondary = Pal.Band, onSecondary = Pal.Ink,
            tertiary = Pal.Red,
            background = Pal.Bg, onBackground = Pal.Text,
            surface = Pal.Panel, onSurface = Pal.Text,
            surfaceVariant = Pal.PanelHi, onSurfaceVariant = Pal.Muted,
            surfaceContainerHigh = Pal.Panel, surfaceContainerHighest = Pal.PanelHi,
            surfaceContainer = Pal.Panel, surfaceContainerLow = Pal.Panel,
            outline = Pal.Line, outlineVariant = Pal.Line,
            error = Color(Style.BAD),
        ),
        typography = typography,
        shapes = Shapes(
            extraSmall = chamfer(6.dp), small = chamfer(8.dp), medium = chamfer(12.dp),
            large = chamfer(14.dp), extraLarge = chamfer(18.dp),
        ),
    ) {
        CompositionLocalProvider(LocalFonts provides f) {
            ProvideTextStyle(MaterialTheme.typography.bodyLarge) { content() }
        }
    }
}

/** Темний бетон із зерном і віньєткою — тло всієї гри. */
fun Modifier.concrete(): Modifier = drawWithCache {
    val rnd = Random(17)
    val n = (size.width * size.height / 700f).toInt().coerceIn(200, 9000)
    val light = List(n / 2) { Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * size.height) }
    val dark = List(n) { Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * size.height) }
    val vignette = Brush.radialGradient(
        listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f)),
        center = Offset(size.width / 2, size.height * 0.35f), radius = maxOf(size.width, size.height) * 0.9f,
    )
    onDrawBehind {
        drawRect(Pal.Bg)
        drawPoints(light, PointMode.Points, Color.White.copy(alpha = 0.035f), strokeWidth = 2.5f)
        drawPoints(dark, PointMode.Points, Color.Black.copy(alpha = 0.22f), strokeWidth = 2f)
        drawRect(vignette)
    }
}

/** Чорно-жовті смуги «обережно». */
@Composable
fun HazardStripes(modifier: Modifier = Modifier.fillMaxWidth().height(8.dp), dark: Color = Pal.Ink, light: Color = Pal.Yellow) {
    Canvas(modifier) {
        drawRect(dark)
        val w = size.height * 1.6f
        var x = -size.height
        while (x < size.width + size.height) {
            val p = Path().apply {
                moveTo(x, size.height); lineTo(x + size.height, 0f); lineTo(x + size.height + w, 0f); lineTo(x + w, size.height); close()
            }
            drawPath(p, light)
            x += w * 2
        }
    }
}

/** Логотип: червоний трафарет «УКРИТТЯ №17 →» на штукатурці. */
@Composable
fun ShelterLogo(modifier: Modifier = Modifier, plate: Boolean = true) {
    // табличка вже намальована в logo.png (штукатурка з плямами)
    Box(modifier.then(if (plate) Modifier.clip(chamfer(10.dp)) else Modifier), contentAlignment = Alignment.Center) {
        Image(brandImage("logo"), "Укриття №17", Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth)
    }
}

/** Заголовок розділу трафаретом: «ГРАВЦІ», «МОЇ КАРТКИ». */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, color: Color = Pal.Yellow) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(width = 4.dp, height = 18.dp).background(color))
        Spacer(Modifier.width(8.dp))
        Text(text.uppercase(), fontFamily = LocalFonts.current.display, fontWeight = FontWeight.Bold, fontSize = 18.sp, letterSpacing = 1.sp, color = Pal.Text)
    }
}

/** Панель: темна плита з тонкою рамкою і скошеним кутом. */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    border: Color = Pal.Line,
    color: Color = Pal.Panel,
    stripes: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.clip(chamfer(14.dp)).background(color).border(1.dp, border, chamfer(14.dp))) {
        if (stripes) HazardStripes()
        CompositionLocalProvider(LocalContentColor provides Pal.Text) { content() }
    }
}

fun categoryIcon(cat: String): ImageVector = when (cat) {
    "prof" -> Icons.Default.Work
    "bio" -> Icons.Default.Person
    "health" -> Icons.Default.MonitorHeart
    "hobby" -> Icons.Default.Palette
    "phobia" -> Icons.Default.Psychology
    "bag" -> Icons.Default.Luggage
    "fact" -> Icons.Default.Lightbulb
    "special" -> Icons.Default.Bolt
    "catastrophe" -> Icons.Default.Warning
    else -> Icons.Default.Shield
}

/**
 * Ігрова картка як у коробці: кольорова рамка категорії, жовта шапка з назвою,
 * чорне поле з іконкою і жовта плашка зі значенням. [width] задає масштаб усього.
 */
@Composable
fun GameCard(
    cat: String,
    value: String,
    width: Dp,
    modifier: Modifier = Modifier,
    title: String = Style.header(cat),
    tag: String? = null,
    tagIcon: ImageVector? = null,
    dim: Boolean = false,
) {
    val f = LocalFonts.current
    val w = width.value
    Column(
        modifier.width(width).height(width * 1.36f)
            .clip(CardShape).background(Pal.frame(cat)).padding((w * 0.035f).dp)
            .clip(chamfer((w * 0.09f).dp)).background(Pal.Ink),
    ) {
        Box(Modifier.fillMaxWidth().weight(0.19f).background(Pal.Band), contentAlignment = Alignment.Center) {
            Text(
                title.uppercase(), fontFamily = f.glitch, color = Pal.Ink, maxLines = 1,
                fontSize = (w * if (title.length > 10) 0.085f else 0.115f).sp, overflow = TextOverflow.Clip,
            )
        }
        Box(Modifier.fillMaxWidth().weight(0.41f), contentAlignment = Alignment.Center) {
            Box(
                Modifier.padding(bottom = if (tag != null) (w * 0.06f).dp else 0.dp).fillMaxHeight(0.62f).aspectRatio(1f).border(2.dp, Pal.Band.copy(alpha = if (dim) 0.5f else 1f), RoundedCornerShape((w * 0.07f).dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(categoryIcon(cat), null, tint = Pal.Band.copy(alpha = if (dim) 0.5f else 1f), modifier = Modifier.fillMaxSize(0.62f))
            }
            if (tag != null) Row(
                Modifier.align(Alignment.BottomCenter).padding(bottom = (w * 0.02f).dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (tagIcon != null) Icon(tagIcon, null, tint = Pal.Muted, modifier = Modifier.size((w * 0.075f).dp))
                Text(" $tag", color = Pal.Muted, fontSize = (w * 0.058f).sp, fontFamily = f.body)
            }
        }
        Box(
            Modifier.fillMaxWidth().weight(0.40f).background(Pal.Band).padding(horizontal = (w * 0.05f).dp, vertical = (w * 0.03f).dp),
            contentAlignment = Alignment.Center,
        ) {
            val sp = w * Style.valueScale(value)
            Text(
                value.uppercase(), fontFamily = f.display, fontWeight = FontWeight.Bold, color = Pal.Ink,
                fontSize = sp.sp, lineHeight = (sp * 1.12f).sp, textAlign = TextAlign.Center, maxLines = 4, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Сорочка картки (закрита картка). */
@Composable
fun CardBack(width: Dp, modifier: Modifier = Modifier, caption: String? = null) {
    Box(modifier.width(width).height(width * 1.36f).clip(CardShape), contentAlignment = Alignment.Center) {
        Image(brandImage("card_back"), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        if (caption != null) Text(
            caption, Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Pal.Ink.copy(alpha = 0.85f)).padding(4.dp),
            color = Pal.Band, fontSize = (width.value * 0.07f).sp, textAlign = TextAlign.Center,
        )
    }
}

/** Широка картка з текстом: катастрофа й особливі умови. */
@Composable
fun WideCard(
    cat: String,
    title: String,
    modifier: Modifier = Modifier,
    header: String = Style.header(cat),
    content: @Composable ColumnScope.() -> Unit,
) {
    val f = LocalFonts.current
    val frameMod = if (cat == "special") Modifier.drawWithCache {
        onDrawBehind {
            drawRect(Pal.Ink)
            val step = 26f
            var x = -size.height
            while (x < size.width) {
                drawPath(Path().apply { moveTo(x, size.height); lineTo(x + size.height, 0f); lineTo(x + size.height + step, 0f); lineTo(x + step, size.height); close() }, Pal.Yellow)
                x += step * 2
            }
        }
    } else Modifier.background(Pal.frame(cat))
    Column(modifier.fillMaxWidth().clip(CardShape).then(frameMod).padding(6.dp).clip(chamfer(16.dp)).background(Pal.Ink)) {
        Row(Modifier.fillMaxWidth().background(Pal.Band).padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(categoryIcon(cat), null, tint = Pal.Ink, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(header.uppercase(), fontFamily = f.glitch, color = Pal.Ink, fontSize = 18.sp, maxLines = 1)
        }
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(title.uppercase(), fontFamily = f.display, fontWeight = FontWeight.Bold, color = Pal.Band, fontSize = 22.sp, lineHeight = 26.sp)
            content()
        }
    }
}

/** Кнопки гри: прямокутні, зі скошеним кутом, трафаретний шрифт. */
@Composable
fun GButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) = Button(
    onClick, modifier, enabled, shape = chamfer(10.dp), contentPadding = contentPadding,
    colors = ButtonDefaults.buttonColors(containerColor = Pal.Yellow, contentColor = Pal.Ink, disabledContainerColor = Pal.PanelHi),
    content = content,
)

@Composable
fun GOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) = OutlinedButton(
    onClick, modifier, enabled, shape = chamfer(10.dp), contentPadding = contentPadding,
    border = border ?: BorderStroke(1.5.dp, if (enabled) Pal.Yellow else Pal.Line),
    colors = ButtonDefaults.outlinedButtonColors(contentColor = Pal.Yellow),
    content = content,
)
