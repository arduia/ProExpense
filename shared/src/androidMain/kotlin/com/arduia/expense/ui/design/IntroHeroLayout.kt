package com.arduia.expense.ui.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

private val PictureMin = 96.dp
private val PictureMax = 280.dp
private val GapMax = 64.dp

/** Room for a title and a body; and for the list of free features below them. */
private val TextRoom = 170.dp
private val TextRoomWithList = 264.dp

/** The list may take this much from the picture; what is still missing then is scrolled to. */
private val PictureBesideList = 160.dp

/** Where the picture of the splash and of every intro slide sits, from the top of the usable screen. */
@Immutable
data class IntroHeroMetrics(
    val pictureTop: Dp,
    val pictureSize: Dp,
) {
    companion object {
        /** The bands the controls of the slides take; the splash leaves them free so nothing moves between the two. */
        val TopBand = 64.dp
        val BottomBand = 148.dp

        /**
         * The picture gives way first when the window is short or the text large. It depends only on the
         * window and the font size, never on a slide's text, so titles do not jump (REQ-ONB-1 R34).
         */
        fun of(
            width: Dp,
            height: Dp,
            fontScale: Float,
        ): IntroHeroMetrics {
            val zone = height - TopBand - BottomBand
            val widthLimit = (width - 40.dp).coerceIn(PictureMin, PictureMax)
            val withoutList = (zone - TextRoom * fontScale).coerceIn(PictureMin, widthLimit)
            val size =
                (zone - TextRoomWithList * fontScale)
                    .coerceIn(minOf(withoutList, PictureBesideList), withoutList)
            val gap = (zone - size - TextRoomWithList * fontScale).coerceIn(0.dp, GapMax)
            return IntroHeroMetrics(pictureTop = TopBand + gap, pictureSize = size)
        }
    }
}

/** Picture, title and body in one place for the splash and the intro slides. */
@Composable
fun IntroHeroLayout(
    metrics: IntroHeroMetrics,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    below: @Composable ColumnScope.() -> Unit = {},
    picture: @Composable () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(metrics.pictureSize)) { picture() }
        Column(
            modifier = Modifier.padding(horizontal = dimens.space28),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                style = typography.onboardingSlideTitle,
                color = colors.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = dimens.onboardingTitleGap).semantics { heading() },
            )
            Text(
                text = body,
                style = typography.onboardingBody,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = dimens.space10),
            )
        }
        below()
    }
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun IntroHeroLayoutPreview() {
    ProExpenseTheme {
        IntroHeroLayout(
            metrics = IntroHeroMetrics(pictureTop = 0.dp, pictureSize = 280.dp),
            title = "Welcome",
            body = "Your personal finance notebook.",
        ) {
            OnboardingIllustration(OnboardingIllustration.Welcome)
        }
    }
}
