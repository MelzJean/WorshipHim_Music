package com.casipong.worshiphim.music.core.ui.theme

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith

/** Shared fluid transition specs for overlays, sheets, and tab switches. */
object ScreenTransitions {

    val sheetEnter: EnterTransition =
        slideInVertically(animationSpec = tween(340, easing = FastOutSlowInEasing)) { it } +
            fadeIn(animationSpec = tween(240, easing = LinearOutSlowInEasing))

    val sheetExit: ExitTransition =
        slideOutVertically(animationSpec = tween(280, easing = FastOutLinearInEasing)) { it } +
            fadeOut(animationSpec = tween(200, easing = FastOutLinearInEasing))

    val drillEnter: EnterTransition =
        slideInHorizontally(animationSpec = tween(320, easing = FastOutSlowInEasing)) { (it * 0.16f).toInt() } +
            fadeIn(animationSpec = tween(240, easing = LinearOutSlowInEasing)) +
            scaleIn(initialScale = 0.97f, animationSpec = tween(320, easing = FastOutSlowInEasing))

    val drillExit: ExitTransition =
        slideOutHorizontally(animationSpec = tween(250, easing = FastOutLinearInEasing)) { (it * 0.16f).toInt() } +
            fadeOut(animationSpec = tween(190, easing = FastOutLinearInEasing)) +
            scaleOut(targetScale = 0.97f, animationSpec = tween(250, easing = FastOutLinearInEasing))

    val bottomChromeEnter: EnterTransition =
        slideInVertically(animationSpec = tween(320, easing = FastOutSlowInEasing)) { it } +
            fadeIn(animationSpec = tween(240, easing = LinearOutSlowInEasing))

    val bottomChromeExit: ExitTransition =
        slideOutVertically(animationSpec = tween(260, easing = FastOutLinearInEasing)) { it } +
            fadeOut(animationSpec = tween(200, easing = FastOutLinearInEasing))

    fun <S> tabTransform(): AnimatedContentTransitionScope<S>.() -> ContentTransform = {
        (fadeIn(tween(240, easing = LinearOutSlowInEasing)) +
            scaleIn(initialScale = 0.985f, animationSpec = tween(260, easing = FastOutSlowInEasing)))
            .togetherWith(
                fadeOut(tween(180, easing = FastOutLinearInEasing)) +
                    scaleOut(targetScale = 0.985f, animationSpec = tween(180, easing = FastOutLinearInEasing))
            )
    }
}
