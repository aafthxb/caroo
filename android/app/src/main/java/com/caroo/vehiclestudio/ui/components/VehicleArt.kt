package com.caroo.vehiclestudio.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import com.caroo.vehiclestudio.data.model.ZonePaint
import com.caroo.vehiclestudio.ui.theme.parseHexColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private data class CarShapeSpec(
    val bodyPath: String,
    val glassPaths: List<String>,
    val roofY: Float,
    val hoodX: Float
)

private val CAR_SHAPES: Map<String, CarShapeSpec> = mapOf(
    "hatchback" to CarShapeSpec(
        bodyPath = "M36 158 L38 122 Q40 112 54 109 L124 102 L156 68 Q164 60 180 60 L322 60 Q340 60 350 76 L384 106 L424 112 Q444 116 444 132 L444 158 Z",
        glassPaths = listOf(
            "M138 102 L162 72 Q167 67 178 67 L226 67 L226 102 Z",
            "M234 67 L322 67 Q334 67 340 78 L362 102 L234 102 Z"
        ),
        roofY = 67f,
        hoodX = 384f
    ),
    "sedan" to CarShapeSpec(
        bodyPath = "M30 158 L32 124 Q34 114 50 111 L130 104 L170 70 Q178 62 196 62 L306 62 Q324 62 336 76 L372 106 L430 112 Q452 116 452 132 L452 158 Z",
        glassPaths = listOf(
            "M150 104 L178 74 Q184 69 196 69 L236 69 L236 104 Z",
            "M244 69 L304 69 Q316 69 324 79 L352 104 L244 104 Z"
        ),
        roofY = 69f,
        hoodX = 372f
    ),
    "suv" to CarShapeSpec(
        bodyPath = "M34 158 L36 116 Q38 104 54 101 L120 96 L152 58 Q160 50 176 50 L352 50 Q370 50 378 64 L398 100 L430 106 Q448 110 448 128 L448 158 Z",
        glassPaths = listOf(
            "M136 96 L160 60 Q165 56 176 56 L236 56 L236 96 Z",
            "M244 56 L350 56 Q360 56 366 66 L384 96 L244 96 Z"
        ),
        roofY = 56f,
        hoodX = 398f
    ),
    "coupe" to CarShapeSpec(
        bodyPath = "M30 158 L32 126 Q36 116 52 113 L140 106 L190 76 Q200 68 220 68 L300 68 Q322 70 338 86 L368 108 L432 114 Q452 118 452 132 L452 158 Z",
        glassPaths = listOf(
            "M162 106 L196 80 Q202 75 218 75 L250 75 L250 106 Z",
            "M258 75 L298 75 Q312 76 322 86 L346 106 L258 106 Z"
        ),
        roofY = 75f,
        hoodX = 368f
    )
)

private fun parseSvgPath(d: String): Path = PathParser().parsePathString(d).toPath()

private fun finishOpacity(finish: String): Float = when (finish.lowercase()) {
    "matte" -> 0.05f
    "metallic" -> 0.30f
    else -> 0.38f
}

/**
 * Renders the 2D studio vehicle preview matching web/src/components/VehicleArt.tsx
 * with dual-tone body/roof/hood panels, specular finish gradient, glass, lights,
 * wheel arches, 5-spoke alloys, and brake calipers.
 */
@Composable
fun VehicleArt(
    bodyStyle: String,
    paints: Map<String, ZonePaint>,
    modifier: Modifier = Modifier
) {
    val shape = CAR_SHAPES[bodyStyle] ?: CAR_SHAPES.getValue("sedan")

    val bodyPath = remember(bodyStyle) { parseSvgPath(shape.bodyPath) }
    val glassPaths = remember(bodyStyle) { shape.glassPaths.map(::parseSvgPath) }
    val beltlinePath = remember { parseSvgPath("M60 126 Q250 118 430 126") }

    val fallback = remember { ZonePaint(hex = "#64748B", finish = "gloss") }
    val defaultRims = remember { ZonePaint(hex = "#334155", finish = "metallic") }
    val bodyPaint = paints["body_main"] ?: paints["unified_body"] ?: fallback
    val roofPaint = paints["roof"] ?: bodyPaint
    val hoodPaint = paints["hood"] ?: bodyPaint
    val rimsPaint = paints["rims"] ?: defaultRims
    val caliperHex = paints["brake_calipers"]?.hex

    val bodyColor = remember(bodyPaint.hex) { parseHexColor(bodyPaint.hex, Color(0xFF64748B)) }
    val roofColor = remember(roofPaint.hex, bodyColor) { parseHexColor(roofPaint.hex, bodyColor) }
    val hoodColor = remember(hoodPaint.hex, bodyColor) { parseHexColor(hoodPaint.hex, bodyColor) }
    val rimColor = remember(rimsPaint.hex) { parseHexColor(rimsPaint.hex, Color(0xFF334155)) }
    val caliperColor = remember(caliperHex) { caliperHex?.let { parseHexColor(it, Color(0xFFE11D48)) } }
    val specTopAlpha = finishOpacity(bodyPaint.finish)

    val shadowBrush = remember {
        Brush.radialGradient(
            colors = listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent),
            center = Offset(244f, 178f),
            radius = 200f
        )
    }
    val bodySpecBrush = remember(specTopAlpha) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color.White.copy(alpha = specTopAlpha),
                0.38f to Color.White.copy(alpha = 0.04f),
                0.60f to Color.Black.copy(alpha = 0.08f),
                1.0f to Color.Black.copy(alpha = 0.50f)
            ),
            startY = 0f,
            endY = 200f
        )
    }
    val glassBrush = remember {
        Brush.linearGradient(
            colors = listOf(Color(0xFF1B212C), Color(0xFF07080A)),
            start = Offset(140f, 56f),
            end = Offset(370f, 108f)
        )
    }
    val wheelXs = remember { floatArrayOf(124f, 364f) }

    Canvas(modifier = modifier) {
        val scale = min(size.width / 480f, size.height / 200f)
        val dx = (size.width - 480f * scale) / 2f
        val dy = (size.height - 200f * scale) / 2f

        withTransform({
            translate(left = dx, top = dy)
            scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
        }) {
            // Soft studio ground shadow
            drawOval(
                brush = shadowBrush,
                topLeft = Offset(48f, 168f),
                size = Size(392f, 20f)
            )

            // Base body fill
            drawPath(path = bodyPath, color = bodyColor)

            // Dual-tone roof/hood panels + specular finish + beltline clipped to body
            clipPath(path = bodyPath) {
                drawRect(
                    color = roofColor,
                    topLeft = Offset.Zero,
                    size = Size(480f, shape.roofY)
                )
                drawRect(
                    color = hoodColor,
                    topLeft = Offset(shape.hoodX, 96f),
                    size = Size(100f, 40f)
                )
                drawRect(
                    brush = bodySpecBrush,
                    topLeft = Offset.Zero,
                    size = Size(480f, 200f)
                )
                drawPath(
                    path = beltlinePath,
                    color = Color.White.copy(alpha = 0.16f),
                    style = Stroke(width = 1f)
                )
            }

            // Windows with diagonal dark glass gradient
            glassPaths.forEach { gp ->
                drawPath(path = gp, brush = glassBrush)
            }

            // Headlight & taillight
            drawRoundRect(
                color = Color(0xFFF1F5F9).copy(alpha = 0.92f),
                topLeft = Offset(426f, 118f),
                size = Size(14f, 5f),
                cornerRadius = CornerRadius(2f, 2f)
            )
            drawRoundRect(
                color = Color(0xFFEF4444).copy(alpha = 0.90f),
                topLeft = Offset(if (bodyStyle == "suv") 36f else 32f, 124f),
                size = Size(8f, 4f),
                cornerRadius = CornerRadius(1.5f, 1.5f)
            )

            // Wheel arches + wheels
            wheelXs.forEach { cx ->
                drawCircle(
                    color = Color(0xFF050607),
                    radius = 32f,
                    center = Offset(cx, 150f)
                )
            }
            wheelXs.forEach { cx ->
                drawStudioWheel(
                    cx = cx,
                    cy = 150f,
                    r = 27f,
                    rimColor = rimColor,
                    caliperColor = caliperColor
                )
            }
        }
    }
}

private fun DrawScope.drawStudioWheel(
    cx: Float,
    cy: Float,
    r: Float,
    rimColor: Color,
    caliperColor: Color?
) {
    val rimR = r * 0.7f
    val center = Offset(cx, cy)

    // Tire
    drawCircle(color = Color(0xFF0B0C0F), radius = r, center = center)
    drawCircle(
        color = Color.White.copy(alpha = 0.14f),
        radius = r,
        center = center,
        style = Stroke(width = 1f)
    )

    // Rim barrel
    drawCircle(color = Color(0xFF0A0B0E), radius = rimR, center = center)
    drawCircle(
        color = rimColor,
        radius = rimR,
        center = center,
        style = Stroke(width = 3f)
    )

    // Brake caliper arc (-70 deg to -5 deg)
    if (caliperColor != null) {
        val calR = rimR * 0.82f
        drawArc(
            color = caliperColor,
            startAngle = -70f,
            sweepAngle = 65f,
            useCenter = false,
            topLeft = Offset(cx - calR, cy - calR),
            size = Size(calR * 2f, calR * 2f),
            style = Stroke(width = 5f, cap = StrokeCap.Round)
        )
    }

    // 5-spoke alloy
    for (i in 0 until 5) {
        val rad = (i * 72.0 - 90.0) * (PI / 180.0)
        val end = Offset(
            x = cx + (cos(rad) * rimR * 0.92f).toFloat(),
            y = cy + (sin(rad) * rimR * 0.92f).toFloat()
        )
        drawLine(
            color = rimColor,
            start = center,
            end = end,
            strokeWidth = 3.2f,
            cap = StrokeCap.Round
        )
    }

    // Center cap
    drawCircle(color = rimColor, radius = 4.5f, center = center)
}
