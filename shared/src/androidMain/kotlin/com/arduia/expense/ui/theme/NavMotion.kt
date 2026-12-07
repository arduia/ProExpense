package com.arduia.expense.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically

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
        )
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
        )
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
        )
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
        )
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

// Every screen transition keeps one opaque screen under the moving one. Fading both at once let
// the window behind (blue) show through mid-transition — the "blue blink" on Home → Journal.

/** A screen pushed on top: it slides in from the end edge over the one below, which shifts back (REQ-UI-2 R4). */
fun ProMotion.pushTransition(
    reduceMotion: Boolean = false,
    rtl: Boolean = false,
): ContentTransform =
    if (reduceMotion) {
        fadeOverTransition()
    } else {
        ContentTransform(
            targetContentEnter = forwardScreenEnter(rtl = rtl),
            initialContentExit = forwardScreenExit(rtl = rtl),
            targetContentZIndex = 1f,
        )
    }

/** The reverse of [pushTransition], for back: the top screen slides off over the one below (REQ-UI-2 R4). */
fun ProMotion.popTransition(
    reduceMotion: Boolean = false,
    rtl: Boolean = false,
): ContentTransform =
    if (reduceMotion) {
        fadeOverTransition()
    } else {
        ContentTransform(
            targetContentEnter = backwardScreenEnter(rtl = rtl),
            initialContentExit = backwardScreenExit(rtl = rtl),
            targetContentZIndex = -1f,
        )
    }

/** Main tabs are peers: the new tab fades in over the old one, never a slide (REQ-UI-2 R5). */
fun ProMotion.tabTransition(): ContentTransform =
    ContentTransform(
        targetContentEnter = tabFadeEnter(),
        initialContentExit = holdUntilCovered(),
        targetContentZIndex = 1f,
    )

// Keeps the outgoing screen fully opaque until the incoming fade has finished, then drops it.
private fun ProMotion.holdUntilCovered(): ExitTransition = fadeOut(snap(delayMillis = fadeDurationMillis))

// The new screen fades in on top while the old one stays fully opaque underneath (R6).
private fun ProMotion.fadeOverTransition(): ContentTransform =
    ContentTransform(
        targetContentEnter = reducedEnter(),
        initialContentExit = holdUntilCovered(),
        targetContentZIndex = 1f,
    )

private const val PARALLAX_DIVISOR = 4

private fun Int.mirrored(rtl: Boolean): Int = if (rtl) -this else this
