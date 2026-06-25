package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun NexusEyeCanvas(
    modifier: Modifier = Modifier,
    isGlitchMode: Boolean = false,
    syncActive: Boolean = false,
    isThinking: Boolean = false,
    isTalking: Boolean = false,
    isDoingManyThings: Boolean = false
) {
    // Dynamic animated states driven by smooth ticks
    var outerRingRotation by remember { mutableStateOf(0f) }
    var innerRingRotation by remember { mutableStateOf(0f) }
    var pulseScale by remember { mutableStateOf(1.0f) }
    var eyeYScale by remember { mutableStateOf(1.0f) }
    var pupilOffsetX by remember { mutableStateOf(0f) }
    var pupilOffsetY by remember { mutableStateOf(0f) }

    // Tick generators
    var pulseTick by remember { mutableStateOf(0f) }
    var pupilTickX by remember { mutableStateOf(0f) }
    var pupilTickY by remember { mutableStateOf(0f) }
    var talkTick by remember { mutableStateOf(0f) }
    var blinkTimer by remember { mutableStateOf(0) }

    LaunchedEffect(isThinking, isTalking, isDoingManyThings, isGlitchMode, syncActive) {
        while (true) {
            // Modulate speeds based on current quantum states
            val rotSpeed = when {
                isGlitchMode -> 8.5f
                isThinking -> 6.0f
                isDoingManyThings -> 3.2f
                syncActive -> 2.2f
                else -> 1.0f
            }

            outerRingRotation = (outerRingRotation + 0.8f * rotSpeed) % 360f
            innerRingRotation = (innerRingRotation - 1.2f * rotSpeed) % 360f

            // Pulse width and rate modulation
            val pulseFreq = if (isThinking) 0.12f else if (isDoingManyThings) 0.08f else 0.04f
            val pulseAmp = if (isThinking) 0.12f else if (isDoingManyThings) 0.08f else 0.05f
            pulseTick += pulseFreq
            pulseScale = 1.0f + sin(pulseTick) * pulseAmp

            // Pupil scan deflection
            val scanFreqX = if (isThinking) 0.14f else 0.05f
            val scanFreqY = if (isThinking) 0.10f else 0.035f
            pupilTickX += scanFreqX
            pupilTickY += scanFreqY
            pupilOffsetX = sin(pupilTickX) * (if (isThinking) 24f else 12f)
            pupilOffsetY = cos(pupilTickY) * (if (isThinking) 16f else 8f)

            // Vocal talking height oscillation
            if (isTalking) {
                talkTick += 0.3f
                eyeYScale = 1.0f + sin(talkTick * 1.8f) * 0.16f
            } else {
                // Normal random-ish blinking timer
                blinkTimer = (blinkTimer + 1) % 250
                eyeYScale = if (blinkTimer >= 240) {
                    if (blinkTimer in 242..245) 0.05f else 1.0f
                } else {
                    1.0f
                }
            }

            delay(16)
        }
    }

    // Rapid horizontal glitch offset when in glitch mode
    val glitchTransition = rememberInfiniteTransition(label = "GlitchOffset")
    val glitchOffsetVal by glitchTransition.animateFloat(
        initialValue = 0f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 300
                0f at 0
                -4f at 50
                6f at 100
                0f at 150
                -8f at 200
                8f at 250
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "GlitchOffset"
    )

    // Interactive canvas
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(260.dp)
    ) {
        val centerX = size.width / 2f
        val centerY = size.height / 2f
        val baseRadius = size.width.coerceAtMost(size.height) * 0.38f * pulseScale

        // Establish core theme colors based on glitch mode
        val primaryColor = if (isGlitchMode) NeonCrimson else NeonBlue
        val secondaryColor = if (isGlitchMode) Color(0xFFFF8A80) else NeonPurple
        val glowColor = if (isGlitchMode) CyberHoloCrimson else CyberHolo

        // Random jitter offset if glitching or syncing
        val jitterX = if (isGlitchMode) glitchOffsetVal else 0f
        val jitterY = if (isGlitchMode && Random.nextFloat() > 0.8f) Random.nextFloat() * 12f - 6f else 0f
        
        val effectiveCenter = Offset(centerX + jitterX, centerY + jitterY)

        withTransform({
            // Apply scale for eye blinks
            scale(scaleX = 1f, scaleY = eyeYScale, pivot = effectiveCenter)
        }) {
            // 1. Draw Cyber Ambient Grid Backlighting (neural pathways)
            val pathBrush = Brush.radialGradient(
                colors = listOf(glowColor.copy(alpha = 0.45f), Color.Transparent),
                center = effectiveCenter,
                radius = baseRadius * 1.8f
            )
            drawCircle(
                brush = pathBrush,
                radius = baseRadius * 1.6f,
                center = effectiveCenter
            )

            // 2. Compute Outer Horizontal Rhombus parameters
            val rWidth = baseRadius * 3.4f
            val rHeight = baseRadius * 1.15f

            // Create outer path
            val outerRhombus = Path().apply {
                moveTo(effectiveCenter.x, effectiveCenter.y - rHeight / 2)
                lineTo(effectiveCenter.x + rWidth / 2, effectiveCenter.y)
                lineTo(effectiveCenter.x, effectiveCenter.y + rHeight / 2)
                lineTo(effectiveCenter.x - rWidth / 2, effectiveCenter.y)
                close()
            }

            // Fill eye background with completely transparent layer
            drawPath(
                path = outerRhombus,
                color = Color.Transparent
            )

            // Outer soft glow border
            drawPath(
                path = outerRhombus,
                color = glowColor.copy(alpha = 0.35f),
                style = Stroke(width = 12f)
            )

            // Main sharp border
            drawPath(
                path = outerRhombus,
                color = primaryColor,
                style = Stroke(width = 3.5f)
            )

            // Inner nested rhombus (slightly smaller inset)
            val rWidthInner = rWidth * 0.88f
            val rHeightInner = rHeight * 0.88f
            val innerRhombus = Path().apply {
                moveTo(effectiveCenter.x, effectiveCenter.y - rHeightInner / 2)
                lineTo(effectiveCenter.x + rWidthInner / 2, effectiveCenter.y)
                lineTo(effectiveCenter.x, effectiveCenter.y + rHeightInner / 2)
                lineTo(effectiveCenter.x - rWidthInner / 2, effectiveCenter.y)
                close()
            }
            drawPath(
                path = innerRhombus,
                color = secondaryColor.copy(alpha = 0.35f),
                style = Stroke(width = 2f)
            )

            // Animated/Dashed Tech border using outerRingRotation for dash phase shift
            drawPath(
                path = outerRhombus,
                color = primaryColor.copy(alpha = 0.5f),
                style = Stroke(
                    width = 1.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(45f, 25f), outerRingRotation * 2.5f)
                )
            )

            // 3. Central Iris & Pupil (Vertical Rhombus)
            // It connects the top and bottom of the outer rhombus precisely
            val irisWidth = baseRadius * 0.54f
            val irisHeight = rHeight // spans top to bottom of outer rhombus

            val irisPath = Path().apply {
                moveTo(effectiveCenter.x, effectiveCenter.y - irisHeight / 2)
                lineTo(effectiveCenter.x + irisWidth / 2, effectiveCenter.y)
                lineTo(effectiveCenter.x, effectiveCenter.y + irisHeight / 2)
                lineTo(effectiveCenter.x - irisWidth / 2, effectiveCenter.y)
                close()
            }

            // Fill iris with a linear gradient capturing the vibrant multi-toned aesthetic of the image
            val irisGradient = Brush.linearGradient(
                colors = listOf(secondaryColor.copy(alpha = 0.8f), Color.White, secondaryColor.copy(alpha = 0.8f)),
                start = Offset(effectiveCenter.x - irisWidth / 2, effectiveCenter.y),
                end = Offset(effectiveCenter.x + irisWidth / 2, effectiveCenter.y)
            )
            drawPath(
                path = irisPath,
                brush = irisGradient
            )

            // Draw primary sharp border of the iris
            drawPath(
                path = irisPath,
                color = Color.White,
                style = Stroke(width = 2f)
            )

            // 4. Glowing coral/red inner boundary of the vertical diamond
            val innerIrisWidth = irisWidth * 0.72f
            val innerIrisHeight = irisHeight * 0.86f
            val innerIrisPath = Path().apply {
                moveTo(effectiveCenter.x, effectiveCenter.y - innerIrisHeight / 2)
                lineTo(effectiveCenter.x + innerIrisWidth / 2, effectiveCenter.y)
                lineTo(effectiveCenter.x, effectiveCenter.y + innerIrisHeight / 2)
                lineTo(effectiveCenter.x - innerIrisWidth / 2, effectiveCenter.y)
                close()
            }

            val innerIrisColor = if (isGlitchMode) NeonCrimson else Color(0xFFFF4D4D) // Bright Coral-Red Neon
            drawPath(
                path = innerIrisPath,
                color = innerIrisColor,
                style = Stroke(width = 3.5f)
            )

            // Fill inner iris with a subtle glow color
            drawPath(
                path = innerIrisPath,
                color = innerIrisColor.copy(alpha = 0.25f)
            )

            // 5. Centered Black slit pupil with orbital motion
            val pupilCenter = Offset(
                effectiveCenter.x + pupilOffsetX * 0.35f,
                effectiveCenter.y + pupilOffsetY * 0.25f
            )
            val pupilWidth = irisWidth * 0.26f
            val pupilHeight = irisHeight * 0.78f

            val pupilPath = Path().apply {
                moveTo(pupilCenter.x, pupilCenter.y - pupilHeight / 2)
                lineTo(pupilCenter.x + pupilWidth / 2, pupilCenter.y)
                lineTo(pupilCenter.x, pupilCenter.y + pupilHeight / 2)
                lineTo(pupilCenter.x - pupilWidth / 2, pupilCenter.y)
                close()
            }

            // Draw pupil background
            drawPath(
                path = pupilPath,
                color = CyberBlack
            )

            // Tiny vertical white reflection line inside the slit pupil
            val reflectWidth = pupilWidth * 0.3f
            val reflectHeight = pupilHeight * 0.45f
            val reflectPath = Path().apply {
                moveTo(pupilCenter.x - pupilWidth * 0.08f, pupilCenter.y - reflectHeight / 2)
                lineTo(pupilCenter.x - pupilWidth * 0.08f + reflectWidth / 2, pupilCenter.y)
                lineTo(pupilCenter.x - pupilWidth * 0.08f, pupilCenter.y + reflectHeight / 2)
                lineTo(pupilCenter.x - pupilWidth * 0.08f - reflectWidth / 2, pupilCenter.y)
                close()
            }
            drawPath(
                path = reflectPath,
                color = Color.White.copy(alpha = 0.85f)
            )

            // 6. Draw HUD Telemetry Brackets around left & right tips of the outer rhombus
            // Left tip bracket
            val leftTipX = effectiveCenter.x - rWidth / 2
            val leftBracketPath = Path().apply {
                moveTo(leftTipX - 8f, effectiveCenter.y - 18f)
                lineTo(leftTipX - 18f, effectiveCenter.y)
                lineTo(leftTipX - 8f, effectiveCenter.y + 18f)
            }
            drawPath(
                path = leftBracketPath,
                color = secondaryColor,
                style = Stroke(width = 4f, cap = StrokeCap.Round)
            )

            // Right tip bracket
            val rightTipX = effectiveCenter.x + rWidth / 2
            val rightBracketPath = Path().apply {
                moveTo(rightTipX + 8f, effectiveCenter.y - 18f)
                lineTo(rightTipX + 18f, effectiveCenter.y)
                lineTo(rightTipX + 8f, effectiveCenter.y + 18f)
            }
            drawPath(
                path = rightBracketPath,
                color = secondaryColor,
                style = Stroke(width = 4f, cap = StrokeCap.Round)
            )

            // 7. Outer scope parallel lines for sci-fi tracking HUD
            // Top scope indicator
            val scopeYTop = effectiveCenter.y - rHeight * 0.75f
            drawLine(
                color = primaryColor.copy(alpha = 0.5f),
                start = Offset(effectiveCenter.x - rWidth * 0.18f, scopeYTop),
                end = Offset(effectiveCenter.x + rWidth * 0.18f, scopeYTop),
                strokeWidth = 2f
            )
            // Left and right small tick down
            drawLine(
                color = primaryColor.copy(alpha = 0.5f),
                start = Offset(effectiveCenter.x - rWidth * 0.18f, scopeYTop),
                end = Offset(effectiveCenter.x - rWidth * 0.18f, scopeYTop + 6f),
                strokeWidth = 2f
            )
            drawLine(
                color = primaryColor.copy(alpha = 0.5f),
                start = Offset(effectiveCenter.x + rWidth * 0.18f, scopeYTop),
                end = Offset(effectiveCenter.x + rWidth * 0.18f, scopeYTop + 6f),
                strokeWidth = 2f
            )

            // Bottom scope indicator
            val scopeYBottom = effectiveCenter.y + rHeight * 0.75f
            drawLine(
                color = primaryColor.copy(alpha = 0.5f),
                start = Offset(effectiveCenter.x - rWidth * 0.18f, scopeYBottom),
                end = Offset(effectiveCenter.x + rWidth * 0.18f, scopeYBottom),
                strokeWidth = 2f
            )
            // Left and right small tick up
            drawLine(
                color = primaryColor.copy(alpha = 0.5f),
                start = Offset(effectiveCenter.x - rWidth * 0.18f, scopeYBottom),
                end = Offset(effectiveCenter.x - rWidth * 0.18f, scopeYBottom - 6f),
                strokeWidth = 2f
            )
            drawLine(
                color = primaryColor.copy(alpha = 0.5f),
                start = Offset(effectiveCenter.x + rWidth * 0.18f, scopeYBottom),
                end = Offset(effectiveCenter.x + rWidth * 0.18f, scopeYBottom - 6f),
                strokeWidth = 2f
            )

            // 7.5 Extra Concentric HUD Orbit Rings for Multitasking
            if (isDoingManyThings) {
                drawCircle(
                    color = primaryColor.copy(alpha = 0.22f),
                    radius = baseRadius * 1.32f,
                    center = effectiveCenter,
                    style = Stroke(
                        width = 1.8f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 30f), outerRingRotation * -1.5f)
                    )
                )
                drawCircle(
                    color = secondaryColor.copy(alpha = 0.18f),
                    radius = baseRadius * 1.55f,
                    center = effectiveCenter,
                    style = Stroke(
                        width = 1.2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(40f, 40f), outerRingRotation * 3.0f)
                    )
                )
                // Draw floating telemetry dots orbiting
                val angleRad1 = Math.toRadians((outerRingRotation * 2f).toDouble())
                val dotX1 = effectiveCenter.x + (baseRadius * 1.32f * Math.cos(angleRad1)).toFloat()
                val dotY1 = effectiveCenter.y + (baseRadius * 1.32f * Math.sin(angleRad1)).toFloat()
                drawCircle(
                    color = primaryColor,
                    radius = 4f,
                    center = Offset(dotX1, dotY1)
                )

                val angleRad2 = Math.toRadians((outerRingRotation * -2.5f + 180f).toDouble())
                val dotX2 = effectiveCenter.x + (baseRadius * 1.55f * Math.cos(angleRad2)).toFloat()
                val dotY2 = effectiveCenter.y + (baseRadius * 1.55f * Math.sin(angleRad2)).toFloat()
                drawCircle(
                    color = secondaryColor,
                    radius = 3.5f,
                    center = Offset(dotX2, dotY2)
                )
            }
        }

        // 8. Horizontal glitch slices (Drawn only during glitch mode)
        if (isGlitchMode && Random.nextFloat() > 0.4f) {
            val sliceCount = Random.nextInt(2, 6)
            for (s in 0 until sliceCount) {
                val lineY = centerY + (Random.nextFloat() * baseRadius * 2f - baseRadius)
                val lineWidth = baseRadius * (1.2f + Random.nextFloat() * 1.5f)
                val lineStart = centerX - lineWidth / 2f + (Random.nextFloat() * 40f - 20f)
                drawLine(
                    color = NeonCrimson.copy(alpha = 0.8f),
                    start = Offset(lineStart, lineY),
                    end = Offset(lineStart + lineWidth, lineY),
                    strokeWidth = Random.nextFloat() * 6f + 2f
                )
            }
        }

        // Quantum sync scan line (Horizontal overlay when synchronizing)
        if (syncActive) {
            val scanY = centerY + (sin(System.currentTimeMillis() / 200.0) * baseRadius * 1.5).toFloat()
            drawLine(
                color = if (isGlitchMode) NeonCrimson else NeonGreen,
                start = Offset(centerX - baseRadius * 1.8f, scanY),
                end = Offset(centerX + baseRadius * 1.8f, scanY),
                strokeWidth = 4f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
            )
        }
    }
}
