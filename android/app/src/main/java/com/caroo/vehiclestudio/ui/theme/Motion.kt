package com.caroo.vehiclestudio.ui.theme

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

object CarooMotion {
    /** Non-bouncy physics spring for shared element and shared bounds transitions. */
    val BoundsSpring = spring<Rect>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    /** Crisp damped spring for the grounded NavigationBar active pill slide. */
    val NavPillSpring = spring<Float>(
        dampingRatio = 0.72f,
        stiffness = 420f
    )

    /** Damped snap spring for studio customization sheet detent transitions. */
    val SheetSnapSpring = spring<Dp>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )

    /** Smooth camera preset scale/pan spring inside the 3D Studio viewport. */
    val CameraSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    /** 120ms ease-out state change color tween (caroo_design_system.md). */
    val ColorStateTween = tween<Color>(durationMillis = 120)

    val NavFadeEnter: EnterTransition = fadeIn(animationSpec = tween(durationMillis = 220))
    val NavFadeExit: ExitTransition = fadeOut(animationSpec = tween(durationMillis = 180))

    const val StudioExitCoverMs: Int = 180
    val StudioFadeEnter: EnterTransition = fadeIn(animationSpec = tween(durationMillis = 260))
    val StudioFadeExit: ExitTransition = fadeOut(animationSpec = tween(durationMillis = 220))
}
