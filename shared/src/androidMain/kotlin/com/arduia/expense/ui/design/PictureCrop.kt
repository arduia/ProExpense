package com.arduia.expense.ui.design

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.arduia.expense.shared.CropCorner
import com.arduia.expense.shared.CropFrame
import com.arduia.expense.shared.CropSquare
import com.arduia.expense.shared.R
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.backwardScreenExit
import com.arduia.expense.ui.theme.forwardScreenEnter
import com.arduia.expense.ui.theme.rememberProReduceMotion
import com.arduia.expense.ui.theme.rememberProRtl
import kotlin.math.roundToInt

private const val STEP = 0.1f
private const val SMALLER = 0.8f
private const val LARGER = 1.25f
private const val PERCENT = 100

/** On a small square, a side is shared by two corners and the middle, which moves it. */
private const val CORNERS_AND_MIDDLE = 3

/** Drawn over a photo, so the same in light and dark. */
private val outside = Color.Black.copy(alpha = 0.55f)
private val circleGuide = Color.White.copy(alpha = 0.85f)
private val handleRadius = 11.dp
private val grabRadius = 24.dp

/** Room around the photo, so that a corner at its very edge can still be seen and taken hold of. */
private val verticalRoom = 16.dp

/** A photo being cropped; [busy] while the part is cut out. */
@Immutable
data class PictureCropUi(
    val photo: ImageBitmap,
    val square: CropSquare = CropFrame(photo.height / photo.width.toFloat()).largest(),
    val busy: Boolean = false,
)

@Immutable
class PictureCropActions(
    val onSquare: (CropSquare) -> Unit = {},
    val onUse: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/** Whose picture the page speaks of. */
enum class PictureCropWording(
    @StringRes internal val title: Int,
    @StringRes internal val spoken: Int,
) {
    Own(R.string.picture_crop_title, R.string.picture_crop_spoken),
    Friend(R.string.picture_crop_friend_title, R.string.picture_crop_friend_spoken),
}

/** Slides the crop page over a form while there is a photo to crop; place it last, so back reaches it first. */
@Composable
fun ProPictureCropHost(
    crop: PictureCropUi?,
    actions: PictureCropActions,
    wording: PictureCropWording = PictureCropWording.Own,
) {
    val motion = ProExpenseTheme.motion
    val reduceMotion = rememberProReduceMotion()
    val rtl = rememberProRtl()
    val shown = rememberLast(crop)
    AnimatedVisibility(
        visible = crop != null,
        enter = motion.forwardScreenEnter(reduceMotion, rtl),
        exit = motion.backwardScreenExit(reduceMotion, rtl),
    ) {
        shown?.let { ProPictureCropScreen(it, actions, wording = wording) }
    }
}

/** Chooses the part of a photo to use as a picture (REQ-MORE-3 R7, REQ-ONB-2 R3a, REQ-PRD-3 R23). */
@Composable
fun ProPictureCropScreen(
    crop: PictureCropUi,
    actions: PictureCropActions,
    modifier: Modifier = Modifier,
    wording: PictureCropWording = PictureCropWording.Own,
) {
    val photo = crop.photo
    val busy = crop.busy
    val dimens = ProExpenseTheme.dimensions
    val colors = ProExpenseTheme.colors
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.paper)
                // Nothing on the page underneath answers a tap.
                .pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume() } }
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("picture-crop"),
    ) {
        ProFlatHeader(title = stringResource(wording.title), onBack = { if (!busy) actions.onBack() })
        Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            BoxWithConstraints(
                modifier = Modifier.weight(1f, fill = false).fillMaxWidth(),
                contentAlignment = Alignment.TopCenter,
            ) {
                val room = Size((maxWidth - dimens.screenPadding * 2).value, (maxHeight - verticalRoom * 2).value)
                val scale = minOf(room.width / photo.width, room.height / photo.height).coerceAtLeast(0f)
                CropArea(
                    photo = photo,
                    square = crop.square,
                    spoken = stringResource(wording.spoken),
                    enabled = !busy,
                    onSquare = actions.onSquare,
                    sideRoom = dimens.screenPadding,
                    modifier =
                        Modifier.size(
                            width = (photo.width * scale).dp + dimens.screenPadding * 2,
                            height = (photo.height * scale).dp + verticalRoom * 2,
                        ),
                )
            }
            Text(
                text = stringResource(R.string.picture_crop_hint),
                style = ProExpenseTheme.typography.body,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = dimens.screenPadding),
            )
        }
        UseButton(busy, actions.onUse)
    }
}

@Composable
private fun UseButton(
    busy: Boolean,
    onUse: () -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    ProButton(
        text = stringResource(if (busy) R.string.picture_crop_busy else R.string.picture_crop_use),
        onClick = { if (!busy) onUse() },
        size = ProButtonSize.Lg,
        leading = if (busy) ({ ProButtonRing() }) else null,
        maxLines = 2,
        fillMaxWidth = true,
        modifier =
            Modifier
                .padding(horizontal = dimens.screenPadding)
                .padding(top = dimens.space12, bottom = dimens.space16)
                .testTag("picture-crop-use")
                .semantics { if (busy) disabled() },
    )
}

@Composable
private fun CropArea(
    photo: ImageBitmap,
    square: CropSquare,
    spoken: String,
    enabled: Boolean,
    onSquare: (CropSquare) -> Unit,
    sideRoom: Dp,
    modifier: Modifier = Modifier,
) {
    val frame = CropFrame(photo.height / photo.width.toFloat())
    val current by rememberUpdatedState(square)
    val change by rememberUpdatedState(onSquare)
    val ring = ProExpenseTheme.colors.primary
    Canvas(
        modifier
            // The corners sit where a swipe from the edge would go back.
            .systemGestureExclusion()
            .cropSemantics(frame, square, spoken, enabled, onSquare)
            .testTag("picture-crop-area")
            .pointerInput(frame, enabled) {
                if (!enabled) return@pointerInput
                val origin = Offset(sideRoom.toPx(), verticalRoom.toPx())
                val width = size.width - origin.x * 2
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val start = current
                    val grab = minOf(grabRadius.toPx(), start.side * width / CORNERS_AND_MIDDLE)
                    val corner = cornerAt((down.position - origin) / width, start, grab / width)
                    down.consume()
                    drag(down.id) {
                        // From where the finger went down, so the square never drifts away from it.
                        val moved = (it.position - down.position) / width
                        it.consume()
                        change(
                            if (corner == null) {
                                frame.moved(start, moved.x, moved.y)
                            } else {
                                frame.resized(start, corner, moved.x, moved.y)
                            },
                        )
                    }
                }
            },
    ) { drawCrop(photo, square, ring, Offset(sideRoom.toPx(), verticalRoom.toPx())) }
}

private fun CropCorner.of(square: CropSquare): Offset =
    when (this) {
        CropCorner.TOP_LEFT -> Offset(square.left, square.top)
        CropCorner.TOP_RIGHT -> Offset(square.left + square.side, square.top)
        CropCorner.BOTTOM_LEFT -> Offset(square.left, square.top + square.side)
        CropCorner.BOTTOM_RIGHT -> Offset(square.left + square.side, square.top + square.side)
    }

private fun cornerAt(
    position: Offset,
    square: CropSquare,
    reach: Float,
): CropCorner? =
    CropCorner.entries
        .minBy { (it.of(square) - position).getDistance() }
        .takeIf { (it.of(square) - position).getDistance() <= reach }

private fun DrawScope.drawCrop(
    photo: ImageBitmap,
    square: CropSquare,
    ring: Color,
    origin: Offset,
) {
    val width = size.width - origin.x * 2
    val height = size.height - origin.y * 2
    val area = Rect(origin, Size(width, height))
    val kept = Rect(origin + Offset(square.left, square.top) * width, Size(square.side * width, square.side * width))
    val rounded = Path().apply { addRoundRect(RoundRect(area, CornerRadius(12.dp.toPx()))) }
    clipPath(rounded) {
        drawImage(
            image = photo,
            dstOffset = IntOffset(origin.x.roundToInt(), origin.y.roundToInt()),
            dstSize = IntSize(width.roundToInt(), height.roundToInt()),
        )
        clipRect(kept.left, kept.top, kept.right, kept.bottom, ClipOp.Difference) {
            drawRect(outside, area.topLeft, area.size)
        }
    }
    val border = 2.dp.toPx()
    drawRect(Color.White, kept.topLeft + Offset(border / 2, border / 2), kept.inset(border), style = Stroke(border))
    val dash = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))
    drawCircle(
        color = circleGuide,
        radius = kept.width / 2 - border,
        center = kept.center,
        style = Stroke(width = 1.5.dp.toPx(), pathEffect = dash),
    )
    CropCorner.entries.forEach {
        val centre = origin + it.of(square) * width
        drawCircle(ring, handleRadius.toPx(), centre)
        drawCircle(Color.White, (handleRadius - 3.dp).toPx(), centre)
    }
}

private fun Rect.inset(border: Float) = Size(width - border, height - border)

@Composable
private fun Modifier.cropSemantics(
    frame: CropFrame,
    square: CropSquare,
    spoken: String,
    enabled: Boolean,
    onSquare: (CropSquare) -> Unit,
): Modifier {
    val state =
        stringResource(
            R.string.picture_crop_spoken_state,
            (square.side / frame.largest().side * PERCENT).roundToInt(),
            (square.left * PERCENT).roundToInt(),
            (square.top / frame.height * PERCENT).roundToInt(),
        )

    @Composable
    fun action(
        label: Int,
        result: CropSquare,
    ) = CustomAccessibilityAction(stringResource(label)) {
        onSquare(result)
        true
    }

    val actions =
        listOf(
            action(R.string.picture_crop_left, frame.moved(square, -STEP, 0f)),
            action(R.string.picture_crop_right, frame.moved(square, STEP, 0f)),
            action(R.string.picture_crop_up, frame.moved(square, 0f, -STEP)),
            action(R.string.picture_crop_down, frame.moved(square, 0f, STEP)),
            action(R.string.picture_crop_smaller, frame.scaled(square, SMALLER)),
            action(R.string.picture_crop_larger, frame.scaled(square, LARGER)),
        )
    return semantics {
        contentDescription = spoken
        stateDescription = state
        if (enabled) customActions = actions
    }
}

/** A drawn landscape, for previews and screenshots. */
fun sampleCropPhoto(
    width: Int = 390,
    height: Int = 520,
): ImageBitmap {
    val image = ImageBitmap(width, height)
    val size = Size(width.toFloat(), height.toFloat())
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), size) {
        drawRect(Color(0xFFBFE0EE))
        drawCircle(Color(0xFFFFE29A), size.minDimension * 0.09f, Offset(size.width * 0.82f, size.height * 0.16f))
        val hills =
            Path().apply {
                moveTo(0f, size.height * 0.58f)
                lineTo(size.width * 0.28f, size.height * 0.33f)
                lineTo(size.width * 0.54f, size.height * 0.56f)
                lineTo(size.width * 0.74f, size.height * 0.4f)
                lineTo(size.width, size.height * 0.6f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
        drawPath(hills, Color(0xFF7FA8A0))
        drawRect(Color(0xFF5E8C6A), Offset(0f, size.height * 0.72f))
        drawCircle(Color(0xFFE8B48E), size.minDimension * 0.17f, Offset(size.width / 2, size.height * 0.52f))
    }
    return image
}

@Composable
private fun CropPreviewHost(
    square: CropSquare,
    busy: Boolean = false,
    darkTheme: Boolean = false,
) {
    ProExpenseTheme(darkTheme = darkTheme) {
        ProPictureCropScreen(PictureCropUi(sampleCropPhoto(), square, busy), PictureCropActions())
    }
}

@Preview(
    name = "Crop — opened",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun CropOpenedPreview() = CropPreviewHost(CropFrame(height = 520f / 390f).largest())

@Preview(
    name = "Crop — moved (dark)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun CropMovedPreview() = CropPreviewHost(CropSquare(0.2f, 0.42f, 0.59f), darkTheme = true)

@Preview(
    name = "Crop — preparing",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun CropBusyPreview() = CropPreviewHost(CropSquare(0.2f, 0.42f, 0.59f), busy = true)

@Preview(
    name = "Crop — a friend's picture",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun CropFriendPreview() {
    ProExpenseTheme {
        ProPictureCropScreen(
            crop = PictureCropUi(sampleCropPhoto()),
            actions = PictureCropActions(),
            wording = PictureCropWording.Friend,
        )
    }
}
