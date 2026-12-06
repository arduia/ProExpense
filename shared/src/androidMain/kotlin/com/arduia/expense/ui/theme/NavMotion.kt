package com.arduia.expense.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith

fun ProMotion.reducedEnter(): EnterTransition = fadeIn(tween(durationMillis = fadeDurationMillis, easing = standardEasing))

fun ProMotion.reducedExit(): ExitTransition = fadeOut(tween(durationMillis = fadeDurationMillis, easing = standardEasing))

// [rtl] mirrors the horizontal direction so "forward" always comes from the reading end edge.
fun ProMotion.forwardScreenEnter(
    reduceMotion: Boolean = false,
    rtl: Boolean = false,
): EnterTransition =
    if (reduceMotion) {
        reducedEnter()
    } else {
        slideInHorizontally(
            initialOffsetX = { fullWidth -> fullWidth.mirrored(rtl) },
            animationSpec = tween(durationMillis = screenDurationMillis, easing = standardEasing),
        ) + fadeIn(tween(durationMillis = fadeDurationMillis, easing = standardEasing))
    }

fun ProMotion.forwardScreenExit(
    reduceMotion: Boolean = false,
    rtl: Boolean = false,
): ExitTransition =
    if (reduceMotion) {
        reducedExit()
    } else {
        slideOutHorizontally(
            targetOffsetX = { fullWidth -> (-fullWidth / PARALLAX_DIVISOR).mirrored(rtl) },
            animationSpec = tween(durationMillis = screenDurationMillis, easing = standardEasing),
        ) + fadeOut(tween(durationMillis = fadeDurationMillis, easing = standardEasing))
    }

fun ProMotion.backwardScreenEnter(
    reduceMotion: Boolean = false,
    rtl: Boolean = false,
): EnterTransition =
    if (reduceMotion) {
        reducedEnter()
    } else {
        slideInHorizontally(
            initialOffsetX = { fullWidth -> (-fullWidth / PARALLAX_DIVISOR).mirrored(rtl) },
            animationSpec = tween(durationMillis = screenDurationMillis, easing = standardEasing),
        ) + fadeIn(tween(durationMillis = fadeDurationMillis, easing = standardEasing))
    }

fun ProMotion.backwardScreenExit(
    reduceMotion: Boolean = false,
    rtl: Boolean = false,
): ExitTransition =
    if (reduceMotion) {
        reducedExit()
    } else {
        slideOutHorizontally(
            targetOffsetX = { fullWidth -> fullWidth.mirrored(rtl) },
            animationSpec = tween(durationMillis = screenDurationMillis, easing = standardEasing),
        ) + fadeOut(tween(durationMillis = fadeDurationMillis, easing = standardEasing))
    }

fun ProMotion.tabFadeEnter(reduceMotion: Boolean = false): EnterTransition =
    fadeIn(tween(durationMillis = fadeDurationMillis, easing = standardEasing))

fun ProMotion.tabFadeExit(reduceMotion: Boolean = false): ExitTransition =
    fadeOut(tween(durationMillis = fadeDurationMillis, easing = standardEasing))

fun ProMotion.sheetEnter(reduceMotion: Boolean = false): EnterTransition =
    if (reduceMotion) {
        reducedEnter()
    } else {
        slideInVertically(
            initialOffsetY = { fullHeight -> fullHeight },
            animationSpec = tween(durationMillis = sheetDurationMillis, easing = standardEasing),
        ) + fadeIn(tween(durationMillis = fadeDurationMillis, easing = standardEasing))
    }

fun ProMotion.sheetExit(reduceMotion: Boolean = false): ExitTransition =
    if (reduceMotion) {
        reducedExit()
    } else {
        slideOutVertically(
            targetOffsetY = { fullHeight -> fullHeight },
            animationSpec = tween(durationMillis = sheetDurationMillis, easing = standardEasing),
        ) + fadeOut(tween(durationMillis = fadeDurationMillis, easing = standardEasing))
    }

fun ProMotion.stepTransition(
    fromIndex: Int,
    toIndex: Int,
    reduceMotion: Boolean = false,
    rtl: Boolean = false,
): ContentTransform =
    if (toIndex >= fromIndex) {
        pushTransition(reduceMotion, rtl)
    } else {
        popTransition(reduceMotion, rtl)
    }

/** A screen pushed on top: it comes in from the end edge, the one below shifts back and fades (REQ-UI-2 R4). */
fun ProMotion.pushTransition(
    reduceMotion: Boolean = false,
    rtl: Boolean = false,
): ContentTransform = forwardScreenEnter(reduceMotion, rtl) togetherWith forwardScreenExit(reduceMotion, rtl)

/** The reverse of [pushTransition], for back — on-screen, system or predictive (REQ-UI-2 R4). */
fun ProMotion.popTransition(
    reduceMotion: Boolean = false,
    rtl: Boolean = false,
): ContentTransform = backwardScreenEnter(reduceMotion, rtl) togetherWith backwardScreenExit(reduceMotion, rtl)

/** Main tabs are peers: a cross-fade in place, never a slide (REQ-UI-2 R5). */
fun ProMotion.tabTransition(): ContentTransform = tabFadeEnter() togetherWith tabFadeExit()

private const val PARALLAX_DIVISOR = 4

private fun Int.mirrored(rtl: Boolean): Int = if (rtl) -this else this
