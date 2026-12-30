package com.arduia.expense.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.arduia.expense.shared.R

@OptIn(ExperimentalTextApi::class)
private fun variableFont(
    resId: Int,
    weight: FontWeight,
): Font =
    Font(
        resId = resId,
        weight = weight,
        variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
    )

internal val ManropeFamily =
    FontFamily(
        variableFont(R.font.manrope_variable, FontWeight.Light),
        variableFont(R.font.manrope_variable, FontWeight.Normal),
        variableFont(R.font.manrope_variable, FontWeight.Medium),
        variableFont(R.font.manrope_variable, FontWeight.SemiBold),
        variableFont(R.font.manrope_variable, FontWeight.Bold),
        variableFont(R.font.manrope_variable, FontWeight.ExtraBold),
    )

// Prompt ships static weights only (not a variable font) — plain Font entries.
internal val PromptFamily =
    FontFamily(
        Font(R.font.prompt_medium, FontWeight.Normal),
        Font(R.font.prompt_medium, FontWeight.Medium),
        Font(R.font.prompt_semibold, FontWeight.SemiBold),
        Font(R.font.prompt_semibold, FontWeight.Bold),
    )

internal val GeistMonoFamily =
    FontFamily(
        variableFont(R.font.geist_mono_variable, FontWeight.Normal),
        variableFont(R.font.geist_mono_variable, FontWeight.Medium),
        variableFont(R.font.geist_mono_variable, FontWeight.SemiBold),
    )

private val FigmaAlignedPlatform = PlatformTextStyle(includeFontPadding = false)

private val FigmaAlignedLineHeight =
    LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both,
    )

/**
 * Strips font padding and re-centers line height so a single glyph (e.g. an avatar initial)
 * sits dead-center inside a fixed box. Use for non-title text rendered in a circle/badge.
 */
fun TextStyle.centeredGlyph(): TextStyle =
    copy(
        platformStyle = FigmaAlignedPlatform,
        lineHeightStyle = FigmaAlignedLineHeight,
    )

@OptIn(ExperimentalTextApi::class)
private fun titleTextStyle(
    fontFamily: FontFamily,
    fontSizeSp: Float,
    lineHeightSp: Float,
    letterSpacingEm: Float = 0f,
    fontWeight: FontWeight = FontWeight.Normal,
    fontStyle: FontStyle = FontStyle.Normal,
): TextStyle =
    TextStyle(
        fontFamily = fontFamily,
        fontSize = fontSizeSp.sp,
        lineHeight = lineHeightSp.sp,
        letterSpacing = letterSpacingEm.em,
        fontWeight = fontWeight,
        fontStyle = fontStyle,
        platformStyle = FigmaAlignedPlatform,
        lineHeightStyle = FigmaAlignedLineHeight,
    )

@OptIn(ExperimentalTextApi::class)
private fun amountTextStyle(
    fontSizeSp: Float,
    lineHeightSp: Float,
    letterSpacingEm: Float,
): TextStyle =
    titleTextStyle(
        fontFamily = PromptFamily,
        fontSizeSp = fontSizeSp,
        lineHeightSp = lineHeightSp,
        letterSpacingEm = letterSpacingEm,
        fontWeight = FontWeight.SemiBold,
    )

@Immutable
data class ProTypography(
    val displayAmount: TextStyle,
    val summaryAmount: TextStyle,
    /** The one big figure of Home's main card, between [summaryAmount] and [detailsAmount]. */
    val heroAmount: TextStyle,
    val detailsAmount: TextStyle,
    val cardAmount: TextStyle,
    val listAmount: TextStyle,
    /** The total under a week's dates — between [listAmount] and [cardAmount]. */
    val weekAmount: TextStyle,
    val appBarTitle: TextStyle,
    val heroGreeting: TextStyle,
    val heroGreetingEmphasis: TextStyle,
    val sheetTitle: TextStyle,
    val sectionHead: TextStyle,
    val screenHeaderTitle: TextStyle,
    /** The app's name under the large logo of the splash. */
    val splashName: TextStyle,
    val onboardingSlideTitle: TextStyle,
    val onboardingBody: TextStyle,
    val profileScreenTitle: TextStyle,
    val navAction: TextStyle,
    val body: TextStyle,
    val bodyMedium: TextStyle,
    val bodySemiBold: TextStyle,
    /** The one thing to tap in a reminder, where weight alone sets it off from the text beside it. */
    val bodyBold: TextStyle,
    /** Row names and values on the dense report and file cards. */
    val rowLabel: TextStyle,
    /** The amount at the end of a report row, one step below [listAmount]. */
    val rowAmount: TextStyle,
    /** The day number on a calendar tile. */
    val calendarDay: TextStyle,
    /** The word or amount under a calendar tile's day; shrinks to fit, never below 8sp. */
    val calendarMark: TextStyle,
    /** A step larger and bolder than [body] — for a form's single primary "name" input. */
    val fieldValue: TextStyle,
    /** Title of an empty or error message inside a list. */
    val messageTitle: TextStyle,
    /** Calendar day numbers and picked dates (date range picker). */
    val pickerDay: TextStyle,
    val pickerDaySelected: TextStyle,
    /** Supporting text under a row title — between [body] and [caption] (Notifications rows). */
    val bodyCompact: TextStyle,
    /** A sentence under the title of a card. */
    val cardNote: TextStyle,
    val caption: TextStyle,
    val captionMedium: TextStyle,
    /** The line in a row that says how it goes, e.g. "Synced today". */
    val captionSemiBold: TextStyle,
    /** [bodyBold] beside caption text. */
    val captionBold: TextStyle,
    val chipLabel: TextStyle,
    val chipLabelSelected: TextStyle,
    val eyebrow: TextStyle,
    val button: TextStyle,
    val tabTimestamp: TextStyle,
    val monoFigure: TextStyle,
    val keypadKey: TextStyle,
    val navLabel: TextStyle,
    val searchField: TextStyle,
    val sansFamily: FontFamily,
    val amountFamily: FontFamily,
    val monoFamily: FontFamily,
)

val LocalProTypography = staticCompositionLocalOf { ProDefaultTypography }

internal fun proLineHeight(
    fontSizeSp: Float,
    multiplier: Float,
) = (fontSizeSp * multiplier).sp

val ProDefaultTypography =
    ProTypography(
        displayAmount =
            amountTextStyle(
                fontSizeSp = 58f,
                lineHeightSp = 58f,
                letterSpacingEm = -0.02f,
            ),
        summaryAmount =
            amountTextStyle(
                fontSizeSp = 40f,
                lineHeightSp = 40f,
                letterSpacingEm = -0.02f,
            ),
        heroAmount =
            amountTextStyle(
                fontSizeSp = 34f,
                lineHeightSp = 38f,
                letterSpacingEm = -0.01f,
            ),
        detailsAmount =
            amountTextStyle(
                fontSizeSp = 26f,
                lineHeightSp = 28f,
                letterSpacingEm = -0.01f,
            ),
        // Compact card amounts (Home's active-event card) — one step down from detailsAmount,
        // matching canvas's VBCardSpendTrip inline amount (22sp).
        cardAmount =
            amountTextStyle(
                fontSizeSp = 22f,
                lineHeightSp = 24f,
                letterSpacingEm = -0.01f,
            ),
        listAmount =
            amountTextStyle(
                fontSizeSp = 15f,
                lineHeightSp = 15f,
                letterSpacingEm = 0f,
            ),
        rowAmount =
            amountTextStyle(
                fontSizeSp = 13.5f,
                lineHeightSp = 19f,
                letterSpacingEm = 0f,
            ),
        weekAmount =
            amountTextStyle(
                fontSizeSp = 17f,
                lineHeightSp = 22f,
                letterSpacingEm = 0f,
            ),
        appBarTitle =
            titleTextStyle(
                fontFamily = PromptFamily,
                fontSizeSp = 16f,
                lineHeightSp = 19.2f,
                fontWeight = FontWeight.SemiBold,
            ),
        heroGreeting =
            titleTextStyle(
                fontFamily = PromptFamily,
                fontSizeSp = 24f,
                lineHeightSp = 26.4f,
                letterSpacingEm = -0.01f,
                fontWeight = FontWeight.SemiBold,
            ),
        heroGreetingEmphasis =
            titleTextStyle(
                fontFamily = PromptFamily,
                fontSizeSp = 24f,
                lineHeightSp = 26.4f,
                letterSpacingEm = -0.01f,
                fontWeight = FontWeight.SemiBold,
            ),
        sheetTitle =
            titleTextStyle(
                fontFamily = PromptFamily,
                fontSizeSp = 22f,
                lineHeightSp = 24f,
                letterSpacingEm = -0.01f,
                fontWeight = FontWeight.SemiBold,
            ),
        sectionHead =
            titleTextStyle(
                fontFamily = PromptFamily,
                fontSizeSp = 15.5f,
                lineHeightSp = 18f,
                letterSpacingEm = 0f,
                fontWeight = FontWeight.SemiBold,
            ),
        screenHeaderTitle =
            titleTextStyle(
                fontFamily = PromptFamily,
                fontSizeSp = 16f,
                lineHeightSp = 19.2f,
                letterSpacingEm = 0f,
                fontWeight = FontWeight.SemiBold,
            ),
        splashName =
            titleTextStyle(
                fontFamily = PromptFamily,
                fontSizeSp = 38f,
                lineHeightSp = 46f,
                letterSpacingEm = -0.025f,
                fontWeight = FontWeight.SemiBold,
            ).copy(lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)),
        onboardingSlideTitle =
            titleTextStyle(
                fontFamily = PromptFamily,
                fontSizeSp = 33f,
                lineHeightSp = 40f,
                letterSpacingEm = -0.02f,
                fontWeight = FontWeight.SemiBold,
                // Prompt is taller than its line: untrimmed, one line takes the 40sp the design gives it.
            ).copy(lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)),
        onboardingBody =
            TextStyle(
                fontFamily = ManropeFamily,
                fontSize = 15.sp,
                lineHeight = proLineHeight(15f, 1.45f),
                fontWeight = FontWeight.Normal,
                // Even lines instead of one last word alone; from Android 13.
                lineBreak = LineBreak.Heading,
            ),
        profileScreenTitle =
            titleTextStyle(
                fontFamily = PromptFamily,
                fontSizeSp = 28f,
                lineHeightSp = 30f,
                letterSpacingEm = -0.01f,
                fontWeight = FontWeight.SemiBold,
            ),
        navAction =
            TextStyle(
                fontFamily = ManropeFamily,
                fontSize = 13.sp,
                lineHeight = proLineHeight(13f, 1.4f),
                fontWeight = FontWeight.Medium,
            ),
        body =
            TextStyle(
                fontFamily = ManropeFamily,
                fontSize = 14.sp,
                lineHeight = proLineHeight(14f, 1.4f),
                fontWeight = FontWeight.Normal,
            ),
        bodyMedium =
            TextStyle(
                fontFamily = ManropeFamily,
                fontSize = 14.sp,
                lineHeight = proLineHeight(14f, 1.4f),
                fontWeight = FontWeight.Medium,
            ),
        bodySemiBold =
            TextStyle(
                fontFamily = ManropeFamily,
                fontSize = 14.sp,
                lineHeight = proLineHeight(14f, 1.4f),
                fontWeight = FontWeight.SemiBold,
            ),
        bodyBold =
            TextStyle(
                fontFamily = ManropeFamily,
                fontSize = 14.sp,
                lineHeight = proLineHeight(14f, 1.4f),
                fontWeight = FontWeight.Bold,
            ),
        rowLabel =
            TextStyle(
                fontFamily = ManropeFamily,
                fontSize = 13.sp,
                lineHeight = proLineHeight(13f, 1.4f),
                fontWeight = FontWeight.SemiBold,
            ),
        calendarDay =
            TextStyle(
                fontFamily = ManropeFamily,
                fontSize = 12.5.sp,
                lineHeight = proLineHeight(12.5f, 1.2f),
                fontWeight = FontWeight.SemiBold,
            ),
        calendarMark =
            TextStyle(
                fontFamily = ManropeFamily,
                fontSize = 9.5.sp,
                lineHeight = proLineHeight(9.5f, 1.1f),
                fontWeight = FontWeight.Bold,
            ),
        pickerDay =
            TextStyle(
                fontFamily = ManropeFamily,
                fontSize = 15.sp,
                lineHeight = proLineHeight(15f, 1.3f),
                fontWeight = FontWeight.Medium,
            ),
        pickerDaySelected =
            TextStyle(
                fontFamily = ManropeFamily,
                fontSize = 15.sp,
                lineHeight = proLineHeight(15f, 1.3f),
                fontWeight = FontWeight.SemiBold,
            ),
        messageTitle =
            TextStyle(
                fontFamily = ManropeFamily,
                fontSize = 17.sp,
                lineHeight = proLineHeight(17f, 1.4f),
                fontWeight = FontWeight.Bold,
            ),
        fieldValue =
            TextStyle(
                fontFamily = ManropeFamily,
                fontSize = 16.sp,
                lineHeight = proLineHeight(16f, 1.4f),
                fontWeight = FontWeight.Medium,
            ),
        bodyCompact =
            TextStyle(
                fontFamily = ManropeFamily,
                fontSize = 12.5.sp,
                lineHeight = proLineHeight(12.5f, 1.4f),
                fontWeight = FontWeight.Normal,
            ),
        cardNote =
            TextStyle(
                fontFamily = ManropeFamily,
                fontSize = 13.sp,
                lineHeight = proLineHeight(13f, 1.4f),
                fontWeight = FontWeight.Normal,
            ),
        caption =
            TextStyle(
                fontFamily = ManropeFamily,
                fontSize = 12.sp,
                lineHeight = proLineHeight(12f, 1.4f),
                fontWeight = FontWeight.Normal,
            ),
        captionMedium =
            TextStyle(
                fontFamily = ManropeFamily,
                fontSize = 12.sp,
                lineHeight = proLineHeight(12f, 1.4f),
                fontWeight = FontWeight.Medium,
            ),
        captionSemiBold =
            TextStyle(
                fontFamily = ManropeFamily,
                fontSize = 12.sp,
                lineHeight = proLineHeight(12f, 1.4f),
                fontWeight = FontWeight.SemiBold,
            ),
        captionBold =
            TextStyle(
                fontFamily = ManropeFamily,
                fontSize = 12.sp,
                lineHeight = proLineHeight(12f, 1.4f),
                fontWeight = FontWeight.Bold,
            ),
        chipLabel =
            TextStyle(
                fontFamily = PromptFamily,
                fontSize = 12.5.sp,
                lineHeight = proLineHeight(12.5f, 1.3f),
                fontWeight = FontWeight.Medium,
            ),
        chipLabelSelected =
            TextStyle(
                fontFamily = PromptFamily,
                fontSize = 12.5.sp,
                lineHeight = proLineHeight(12.5f, 1.3f),
                fontWeight = FontWeight.SemiBold,
            ),
        eyebrow =
            TextStyle(
                fontFamily = GeistMonoFamily,
                fontSize = 12.sp,
                lineHeight = proLineHeight(12f, 1.3f),
                letterSpacing = 0.12.em,
                fontWeight = FontWeight.SemiBold,
            ),
        button =
            TextStyle(
                fontFamily = ManropeFamily,
                fontSize = 14.sp,
                lineHeight = proLineHeight(14f, 1.4f),
                letterSpacing = (-0.005).em,
                fontWeight = FontWeight.SemiBold,
            ),
        tabTimestamp =
            TextStyle(
                fontFamily = GeistMonoFamily,
                fontSize = 12.sp,
                lineHeight = proLineHeight(12f, 1.3f),
                letterSpacing = 0.08.em,
                fontWeight = FontWeight.Normal,
                fontFeatureSettings = "tnum",
            ),
        monoFigure =
            TextStyle(
                fontFamily = GeistMonoFamily,
                fontSize = 12.sp,
                lineHeight = proLineHeight(12f, 1.3f),
                letterSpacing = 0.04.em,
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum",
            ),
        keypadKey =
            amountTextStyle(
                fontSizeSp = 21f,
                lineHeightSp = 21f,
                letterSpacingEm = 0f,
            ),
        navLabel =
            TextStyle(
                fontFamily = PromptFamily,
                fontSize = 12.sp,
                lineHeight = proLineHeight(12f, 1.2f),
                letterSpacing = 0.01.em,
                fontWeight = FontWeight.Medium,
            ),
        searchField =
            TextStyle(
                fontFamily = ManropeFamily,
                fontSize = 13.sp,
                lineHeight = proLineHeight(13f, 1.4f),
                fontWeight = FontWeight.Normal,
            ),
        sansFamily = ManropeFamily,
        amountFamily = PromptFamily,
        monoFamily = GeistMonoFamily,
    )

fun ProTypography.toMaterialTypography(): Typography =
    Typography(
        displayLarge = displayAmount,
        headlineMedium = heroGreeting,
        titleLarge = sheetTitle,
        titleMedium = sectionHead,
        bodyLarge = body,
        bodyMedium = bodyMedium,
        bodySmall = caption,
        labelLarge = button,
        labelMedium = eyebrow,
        labelSmall = navLabel,
    )
