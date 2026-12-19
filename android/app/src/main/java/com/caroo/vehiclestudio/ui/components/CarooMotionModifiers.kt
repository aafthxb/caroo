package com.caroo.vehiclestudio.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import com.caroo.vehiclestudio.ui.theme.CarooMotion

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }

val LocalNavAnimatedVisibilityScope = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }

@OptIn(ExperimentalSharedTransitionApi::class)
private val CarooBoundsTransform = BoundsTransform { _, _ -> CarooMotion.BoundsSpring }

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.carooSharedElement(
    key: String,
    clipShape: Shape? = null,
    zIndexInOverlay: Float = 0f
): Modifier {
    val sharedScope = LocalSharedTransitionScope.current
    val animatedScope = LocalNavAnimatedVisibilityScope.current
    val clipped = if (clipShape != null) this.clip(clipShape) else this
    if (sharedScope == null || animatedScope == null) {
        return clipped
    }
    return with(sharedScope) {
        val sharedModifier = this@carooSharedElement.sharedElement(
            state = rememberSharedContentState(key = key),
            animatedVisibilityScope = animatedScope,
            boundsTransform = CarooBoundsTransform,
            zIndexInOverlay = zIndexInOverlay
        )
        if (clipShape != null) sharedModifier.clip(clipShape) else sharedModifier
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.carooSharedBounds(
    key: String,
    clipShape: Shape? = null,
    enter: EnterTransition = fadeIn(animationSpec = tween(180)),
    exit: ExitTransition = fadeOut(animationSpec = tween(150)),
    remeasureToBounds: Boolean = false,
    zIndexInOverlay: Float = 0f
): Modifier {
    val sharedScope = LocalSharedTransitionScope.current
    val animatedScope = LocalNavAnimatedVisibilityScope.current
    val clipped = if (clipShape != null) this.clip(clipShape) else this
    if (sharedScope == null || animatedScope == null) {
        return clipped
    }
    val resizeMode = if (remeasureToBounds) {
        SharedTransitionScope.ResizeMode.RemeasureToBounds
    } else {
        SharedTransitionScope.ResizeMode.ScaleToBounds(ContentScale.FillWidth, Alignment.Center)
    }
    return with(sharedScope) {
        val sharedModifier = this@carooSharedBounds.sharedBounds(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = animatedScope,
            enter = enter,
            exit = exit,
            boundsTransform = CarooBoundsTransform,
            resizeMode = resizeMode,
            zIndexInOverlay = zIndexInOverlay
        )
        if (clipShape != null) sharedModifier.clip(clipShape) else sharedModifier
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.carooRenderInSharedOverlay(
    zIndexInOverlay: Float = 1f
): Modifier {
    val sharedScope = LocalSharedTransitionScope.current ?: return this
    return with(sharedScope) {
        this@carooRenderInSharedOverlay.renderInSharedTransitionScopeOverlay(
            zIndexInOverlay = zIndexInOverlay
        )
    }
}
