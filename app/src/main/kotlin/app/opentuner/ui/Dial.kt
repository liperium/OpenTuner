package app.opentuner.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import app.opentuner.music.Note
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Width to height ratio that [Dial] is drawn for. */
const val DIAL_ASPECT = 1.8f

/** Half of the arc, in degrees: 50 cents lands this far from the top. */
private const val HALF_SWEEP = 70f

/** The tuner needle: -50 to +50 [cents] on an arc. Larger offsets stay at the end. */
@Composable
fun Dial(cents: Double?, accent: Color, modifier: Modifier) {
    val needle by animateFloatAsState(
        (cents ?: 0.0).toFloat().coerceIn(-50f, 50f),
        spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow),
        label = "needle",
    )
    val track = MaterialTheme.colorScheme.outlineVariant
    val zone = LocalTuningColors.current.inTune
    Canvas(modifier) {
        val stroke = size.width * 0.022f
        val radius = size.width * 0.46f
        val center = Offset(size.width / 2, radius + size.width * 0.05f)

        fun at(c: Float, r: Float): Offset {
            val angle = (c / 50 * HALF_SWEEP - 90) * PI.toFloat() / 180
            return center + Offset(cos(angle), sin(angle)) * r
        }

        fun arc(color: Color, from: Float, to: Float, cap: StrokeCap) = drawArc(
            color,
            startAngle = from / 50 * HALF_SWEEP - 90,
            sweepAngle = (to - from) / 50 * HALF_SWEEP,
            useCenter = false,
            topLeft = center - Offset(radius, radius),
            size = Size(radius * 2, radius * 2),
            style = Stroke(stroke, cap = cap),
        )

        arc(track, -50f, 50f, StrokeCap.Round)
        val limit = Note.IN_TUNE_CENTS.toFloat()
        arc(zone, -limit, limit, StrokeCap.Butt)
        for (c in -50..50 step 10) {
            val length = size.width * if (abs(c) == 50 || c == 0) 0.04f else 0.022f
            val outer = radius - stroke * 1.3f
            drawLine(track, at(c.toFloat(), outer), at(c.toFloat(), outer - length), stroke * 0.3f, StrokeCap.Round)
        }
        if (cents != null) {
            drawLine(
                accent,
                at(needle, radius + size.width * 0.035f),
                at(needle, radius - size.width * 0.085f),
                stroke * 0.9f,
                StrokeCap.Round,
            )
        }
    }
}
