package dev.thotaupiqueur.brewos.ui.art

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.thotaupiqueur.brewos.domain.progress.Badge
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The drawing at the centre of a medal: one per badge. */
enum class Glyph { RECIPE_CARD, RECIPE_BOOK, KETTLE, KETTLES, BOTTLE, MASH_TUN, DROP, HYDROMETER, THERMOMETER }

val Badge.glyph: Glyph
    get() = when (this) {
        Badge.FIRST_RECIPE -> Glyph.RECIPE_CARD
        Badge.FIVE_RECIPES -> Glyph.RECIPE_BOOK
        Badge.FIRST_BREW -> Glyph.KETTLE
        Badge.FIVE_BREWS -> Glyph.KETTLES
        Badge.FIRST_PACKAGING -> Glyph.BOTTLE
        Badge.EQUIPMENT_SET -> Glyph.MASH_TUN
        Badge.WATER_IMPORTED -> Glyph.DROP
        Badge.FERMENTATION_LOG -> Glyph.HYDROMETER
        Badge.CAREFUL_MEASURER -> Glyph.THERMOMETER
    }

data class EmblemPalette(val face: Color, val rim: Color, val glyph: Color)

private val Ink = Color(0xFF2E1B0B)
private val LockedFace = Color(0xFFD9D4CE)
private val LockedRim = Color(0xFFA39A90)
private val LockedInk = Color(0xFF6E665E)

private fun Badge.hue(): Color = when (this) {
    Badge.FIRST_RECIPE -> Color(0xFFF2B65A)
    Badge.FIVE_RECIPES -> Color(0xFFF5C842)
    Badge.FIRST_BREW -> Color(0xFFE8935A)
    Badge.FIVE_BREWS -> Color(0xFFE07A5F)
    Badge.FIRST_PACKAGING -> Color(0xFF8FCB8B)
    Badge.EQUIPMENT_SET -> Color(0xFF9DB4C8)
    Badge.WATER_IMPORTED -> Color(0xFF7FC4E8)
    Badge.FERMENTATION_LOG -> Color(0xFFE8D27A)
    Badge.CAREFUL_MEASURER -> Color(0xFF7CCFBF)
}

/** Vivid colours once earned; a muted grey medal while locked, so that the state never rests on the hue alone. */
fun emblemPalette(badge: Badge, earned: Boolean): EmblemPalette =
    if (earned) {
        val face = badge.hue()
        EmblemPalette(face, lerp(face, Color.Black, 0.35f), Ink)
    } else {
        EmblemPalette(LockedFace, LockedRim, LockedInk)
    }

/** Metal of the rank medal. */
enum class RankTier(val face: Color, val rim: Color) {
    COPPER(Color(0xFFE3A272), Color(0xFF8A4F26)),
    SILVER(Color(0xFFDCE1E6), Color(0xFF7D8791)),
    GOLD(Color(0xFFF6D56B), Color(0xFF9C7A12)),
    AMBER(Color(0xFFF0B44C), Color(0xFF8A4B0E)),
}

fun rankTier(level: Int): RankTier = when {
    level <= 2 -> RankTier.COPPER
    level <= 4 -> RankTier.SILVER
    level <= 7 -> RankTier.GOLD
    else -> RankTier.AMBER
}

/** Share of the badges held: the bar never shows more than what was earned. */
fun levelProgress(held: Int, total: Int): Float = if (total <= 0) 0f else held.toFloat() / total

/** A round medal with a notched rim and the badge drawing; a small padlock while locked. */
@Composable
fun BadgeEmblem(badge: Badge, earned: Boolean, modifier: Modifier = Modifier, size: Dp = 56.dp) {
    val palette = emblemPalette(badge, earned)
    Canvas(modifier.size(size)) {
        medal(palette.face, palette.rim)
        drawGlyph(badge.glyph, palette.glyph)
        if (!earned) padlock(palette.rim)
    }
}

/** The rank medal: a metal star burst with the level number drawn by the caller on top. */
@Composable
fun RankEmblem(level: Int, modifier: Modifier = Modifier, size: Dp = 72.dp) {
    val tier = rankTier(level)
    Canvas(modifier.size(size)) {
        val c = center
        val outer = this.size.minDimension / 2
        val points = 16
        val burst = Path().apply {
            for (i in 0 until points * 2) {
                val r = if (i % 2 == 0) outer else outer * 0.86f
                val a = PI * i / points - PI / 2
                val p = Offset(c.x + r * cos(a).toFloat(), c.y + r * sin(a).toFloat())
                if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
            }
            close()
        }
        drawPath(burst, tier.rim)
        drawCircle(
            Brush.radialGradient(listOf(lerp(tier.face, Color.White, 0.35f), tier.face), center = c, radius = outer),
            radius = outer * 0.78f,
        )
        drawCircle(tier.rim, radius = outer * 0.78f, style = Stroke(outer * 0.05f))
        // A small hop cone at the top of the medal.
        hopCone(Offset(c.x, c.y - outer * 0.6f), outer * 0.1f, tier.rim)
    }
}

private fun DrawScope.medal(face: Color, rim: Color) {
    val r = size.minDimension / 2
    val notches = Path().apply {
        val teeth = 24
        for (i in 0 until teeth * 2) {
            val radius = if (i % 2 == 0) r else r * 0.92f
            val a = PI * i / teeth
            val p = Offset(center.x + radius * cos(a).toFloat(), center.y + radius * sin(a).toFloat())
            if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
        }
        close()
    }
    drawPath(notches, rim)
    drawCircle(Brush.radialGradient(listOf(lerp(face, Color.White, 0.3f), face), center, r), radius = r * 0.8f)
}

private fun DrawScope.padlock(color: Color) {
    val r = size.minDimension / 2
    val body = Offset(center.x + r * 0.42f, center.y + r * 0.42f)
    val w = r * 0.36f
    drawCircle(Color.White, radius = w * 0.85f, center = body)
    drawRoundRect(
        color, topLeft = Offset(body.x - w / 2, body.y - w * 0.15f), size = Size(w, w * 0.6f),
        cornerRadius = CornerRadius(w * 0.12f),
    )
    drawArc(
        color, 180f, 180f, false, topLeft = Offset(body.x - w * 0.32f, body.y - w * 0.5f),
        size = Size(w * 0.64f, w * 0.7f), style = Stroke(w * 0.14f),
    )
}

private fun DrawScope.hopCone(at: Offset, r: Float, color: Color) {
    for (row in 0..2) {
        val y = at.y - r + row * r * 0.75f
        val half = r * (0.9f - row * 0.2f)
        drawOval(color, topLeft = Offset(at.x - half, y), size = Size(half * 2, r * 0.9f))
    }
}

/** The badge drawings, in a square of 60 % of the medal. */
private fun DrawScope.drawGlyph(glyph: Glyph, ink: Color) {
    val s = size.minDimension * 0.6f
    val o = Offset(center.x - s / 2, center.y - s / 2)
    fun p(x: Float, y: Float) = Offset(o.x + x * s, o.y + y * s)
    val line = Stroke(width = s * 0.08f)
    when (glyph) {
        Glyph.RECIPE_CARD -> {
            drawRoundRect(ink, p(0.2f, 0.1f), Size(s * 0.6f, s * 0.8f), CornerRadius(s * 0.06f), style = line)
            listOf(0.35f, 0.5f, 0.65f).forEach { drawLine(ink, p(0.32f, it), p(0.68f, it), s * 0.06f) }
        }
        Glyph.RECIPE_BOOK -> {
            drawRoundRect(ink, p(0.1f, 0.15f), Size(s * 0.38f, s * 0.7f), CornerRadius(s * 0.04f), style = line)
            drawRoundRect(ink, p(0.52f, 0.15f), Size(s * 0.38f, s * 0.7f), CornerRadius(s * 0.04f), style = line)
            drawLine(ink, p(0.5f, 0.12f), p(0.5f, 0.88f), s * 0.06f)
        }
        Glyph.KETTLE -> kettle(ink, s, o, 0f, 1f)
        Glyph.KETTLES -> {
            kettle(ink, s, o, -0.18f, 0.7f)
            kettle(ink, s, o, 0.2f, 0.7f)
        }
        Glyph.BOTTLE -> {
            val bottle = Path().apply {
                moveTo(p(0.42f, 0.05f).x, p(0.42f, 0.05f).y)
                lineTo(p(0.58f, 0.05f).x, p(0.58f, 0.05f).y)
                lineTo(p(0.58f, 0.3f).x, p(0.58f, 0.3f).y)
                lineTo(p(0.7f, 0.45f).x, p(0.7f, 0.45f).y)
                lineTo(p(0.7f, 0.95f).x, p(0.7f, 0.95f).y)
                lineTo(p(0.3f, 0.95f).x, p(0.3f, 0.95f).y)
                lineTo(p(0.3f, 0.45f).x, p(0.3f, 0.45f).y)
                lineTo(p(0.42f, 0.3f).x, p(0.42f, 0.3f).y)
                close()
            }
            drawPath(bottle, ink, style = line)
            drawRect(ink, p(0.3f, 0.58f), Size(s * 0.4f, s * 0.18f))
        }
        Glyph.MASH_TUN -> {
            drawRoundRect(ink, p(0.15f, 0.3f), Size(s * 0.7f, s * 0.6f), CornerRadius(s * 0.08f), style = line)
            drawLine(ink, p(0.85f, 0.75f), p(0.98f, 0.75f), s * 0.08f)
            drawLine(ink, p(0.5f, 0.05f), p(0.5f, 0.6f), s * 0.07f)
            drawLine(ink, p(0.32f, 0.6f), p(0.68f, 0.6f), s * 0.07f)
        }
        Glyph.DROP -> {
            val drop = Path().apply {
                moveTo(p(0.5f, 0.05f).x, p(0.5f, 0.05f).y)
                cubicTo(p(0.8f, 0.4f).x, p(0.8f, 0.4f).y, p(0.85f, 0.6f).x, p(0.85f, 0.6f).y, p(0.5f, 0.95f).x, p(0.5f, 0.95f).y)
                cubicTo(p(0.15f, 0.6f).x, p(0.15f, 0.6f).y, p(0.2f, 0.4f).x, p(0.2f, 0.4f).y, p(0.5f, 0.05f).x, p(0.5f, 0.05f).y)
            }
            drawPath(drop, ink, style = line)
            drawArc(ink, 100f, 70f, false, p(0.3f, 0.5f), Size(s * 0.3f, s * 0.3f), style = Stroke(s * 0.06f))
        }
        Glyph.HYDROMETER -> {
            drawLine(ink, p(0.5f, 0.05f), p(0.5f, 0.55f), s * 0.08f)
            drawOval(ink, p(0.36f, 0.5f), Size(s * 0.28f, s * 0.42f), style = line)
            listOf(0.15f, 0.27f, 0.39f).forEach { drawLine(ink, p(0.5f, it), p(0.62f, it), s * 0.05f) }
        }
        Glyph.THERMOMETER -> {
            drawRoundRect(ink, p(0.42f, 0.05f), Size(s * 0.16f, s * 0.6f), CornerRadius(s * 0.08f), style = line)
            drawCircle(ink, radius = s * 0.16f, center = p(0.5f, 0.78f))
            listOf(0.2f, 0.32f, 0.44f).forEach { drawLine(ink, p(0.62f, it), p(0.74f, it), s * 0.05f) }
        }
    }
}

private fun DrawScope.kettle(ink: Color, s: Float, o: Offset, shift: Float, scale: Float) {
    val w = s * 0.6f * scale
    val h = s * 0.55f * scale
    val left = o.x + s * (0.5f + shift) - w / 2
    val top = o.y + s * 0.3f
    drawRoundRect(ink, Offset(left, top), Size(w, h), CornerRadius(w * 0.15f), style = Stroke(s * 0.07f))
    drawLine(ink, Offset(left - w * 0.12f, top), Offset(left + w * 1.12f, top), s * 0.07f)
    // Steam.
    drawArc(ink, 200f, 140f, false, Offset(left + w * 0.3f, top - h * 0.45f), Size(w * 0.4f, h * 0.4f), style = Stroke(s * 0.05f))
}
