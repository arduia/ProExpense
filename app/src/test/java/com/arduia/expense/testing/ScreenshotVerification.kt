package com.arduia.expense.testing

import android.graphics.Bitmap
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import com.dropbox.differ.SimpleImageComparator
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.provideRoborazziContext

/**
 * This environment's native Skia rasterizer renders text/curve edges with different sub-pixel
 * anti-aliasing and hinting than wherever a baseline was originally recorded, even for byte-
 * identical layouts. Measured directly (`ComparisonResult.pixelDifferences`, exact per-pixel
 * comparator, no tolerance): up to ~22% of pixels differ on text-heavy screens, all invisible to
 * the eye — an exact-match comparison flags this as a failure on every screen, including on the
 * environment that originally recorded the baseline.
 *
 * [SimpleImageComparator]'s `maxDistance`/`hShift`/`vShift` absorb small per-pixel color drift and
 * ~1px positional jitter (roughly halving the noise ceiling to ~10%); `changeThreshold` covers what
 * remains. Both together still fail fast on a real visual regression — verified by corrupting a
 * baseline with a large solid-color block (~14% of pixels) and confirming it's caught at this
 * config; see PR history for the raw measurements this threshold was picked from.
 *
 * Units: [RoborazziOptions.CompareOptions.changeThreshold] is a 0-1 fraction of pixels allowed to
 * differ (0.12 = 12%), not documented on the constructor itself — confirmed empirically.
 */
private const val CHANGE_THRESHOLD_FRACTION = 0.12f

@OptIn(ExperimentalRoborazziApi::class)
private fun toleranceComparator() = SimpleImageComparator(maxDistance = 0.1f, hShift = 1, vShift = 1)

/**
 * Drop-in replacement for `captureRoboImage()` — every screenshot test must call this: it also fails on a
 * control that is too small to tap ([assertTouchTargets]).
 *
 * Builds on [provideRoborazziContext]'s live options (rather than a bare `RoborazziOptions(...)`)
 * so the running Gradle task's mode (verify, record, ...) and every other default is preserved —
 * only `compareOptions` is overridden.
 */
@OptIn(ExperimentalRoborazziApi::class)
fun SemanticsNodeInteraction.captureRoboImageWithTolerance(roots: SemanticsNodeInteractionCollection? = null) {
    // A screen with a popup has several roots: pass them all, so the popup's controls are checked too.
    (roots?.fetchSemanticsNodes() ?: listOf(fetchSemanticsNode())).forEach(::assertTouchTargets)
    captureRoboImage(roborazziOptions = tolerantOptions())
}

/** The same comparison for something drawn without a screen, such as a page of a file. */
fun Bitmap.captureRoboImageWithTolerance() = captureRoboImage(roborazziOptions = tolerantOptions())

@OptIn(ExperimentalRoborazziApi::class)
private fun tolerantOptions(): RoborazziOptions =
    provideRoborazziContext().options.copy(
        compareOptions =
            RoborazziOptions.CompareOptions(
                changeThreshold = CHANGE_THRESHOLD_FRACTION,
                imageComparator = toleranceComparator(),
            ),
    )
