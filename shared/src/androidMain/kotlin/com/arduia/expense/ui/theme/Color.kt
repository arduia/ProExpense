package com.arduia.expense.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class CategoryColorPair(
    val accent: Color,
    val tint: Color,
)

/** A filled tile and the text on it; every pair keeps 4.5:1. */
@Immutable
data class ProTileColors(
    val fill: Color,
    val ink: Color,
)

/** Whose icon it is: each tone is one pair of shades, the same in every place (REQ-UI-7). */
enum class ProDuoTone { Reports, Split, Loans, Friends, Categories, Settings }

/** Two shades of one colour in one icon: [main] keeps 4.5:1 on its tile or badge, [second] 3:1. */
@Immutable
data class ProDuoColors(
    val main: Color,
    val second: Color,
)

@Immutable
data class ProColors(
    val navy: Color,
    val primary: Color,
    val primaryDeep: Color,
    val primarySoft: Color,
    val primaryTint: Color,
    val primaryTintSoft: Color,
    // Text and glyphs on a primaryTint fill; meets 4.5:1 in both themes, unlike primary itself.
    val onPrimaryTint: Color,
    // Brand blue for text and links; 4.5:1 on paper and surface in both themes.
    val primaryText: Color,
    val onPrimary: Color,
    val onPrimaryWarm: Color,
    val surface: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val onSurfaceMuted: Color,
    val paper: Color,
    val paperAlt: Color,
    /** A block set into a card; unlike [paperAlt] it shows on [surface] in both themes. */
    val surfaceInset: Color,
    /** A flat control sunk into [paper], and the raised part that marks the choice in it. */
    val trackInset: Color,
    val trackThumb: Color,
    /** The one flat colour of the splash and of the launch window before it. */
    val splashGround: Color,
    val onSplash: Color,
    val keypadKeyPressed: Color,
    val success: Color,
    val successSoft: Color,
    val successTint: Color,
    val highlight: Color,
    val highlightSoft: Color,
    val highlightDeep: Color,
    val highlightTint: Color,
    val danger: Color,
    // Fill behind white text or icons; stays deep red in dark mode so white keeps 4.5:1.
    val dangerFill: Color,
    val dangerSoft: Color,
    val dangerTint: Color,
    val warning: Color,
    val warningTint: Color,
    val tag: Color,
    val tagDeep: Color,
    val tagSoft: Color,
    val tagTint: Color,
    val muted: Color,
    val muted2: Color,
    val line: Color,
    val lineSoft: Color,
    val lineStrong: Color,
    val scrim: Color,
    val navInactive: Color,
    // On the toast bar, which is onSurface with paper text (dark in light theme, light in dark).
    val toastDisc: Color,
    val toastDetail: Color,
    val toastAction: Color,
    val toastDone: Color,
    /** The soft ring around the green disc of a first save. */
    val toastDoneHalo: Color,
    val toastInfo: Color,
    val toastProblem: Color,
    /** Base hue for card/floating-surface drop shadows — blue-tinted (navy) in light, neutral black in dark. Alpha applied at the call site (see [proElevation]). */
    val cardShadowTint: Color,
    /** 165° hero-header gradient stops, light→dark end (Blue Banking canvas). */
    val heroGradientStops: List<Color>,
    val chartBar: Color,
    val chartBarSelected: Color,
    val chartBarPale: Color,
    /** Week category strip, largest first; the last one is "Other". */
    val chartSegments: List<Color>,
    /** Calendar tiles: how much was spent, from none to high. */
    val calendarLevelNone: ProTileColors,
    val calendarLevelLow: ProTileColors,
    val calendarLevelMiddle: ProTileColors,
    val calendarLevelHigh: ProTileColors,
    /** Calendar tiles that mark something else than spending; always with a word or an amount. */
    val markGreen: ProTileColors,
    val markOrange: ProTileColors,
    val markViolet: ProTileColors,
    val markRed: ProTileColors,
    val markTeal: ProTileColors,
    /** Words that cannot be used now: coming days, a choice without data. */
    val inactive: Color,
    val categoryFood: CategoryColorPair,
    val categoryTransport: CategoryColorPair,
    val categoryShopping: CategoryColorPair,
    val categoryBills: CategoryColorPair,
    val categoryHealth: CategoryColorPair,
    val categoryEntertainment: CategoryColorPair,
    val categoryCoffee: CategoryColorPair,
    val categoryPet: CategoryColorPair,
    val categoryOther: CategoryColorPair,
    val duoReports: ProDuoColors,
    val duoSplit: ProDuoColors,
    val duoLoans: ProDuoColors,
    val duoFriends: ProDuoColors,
    val duoCategories: ProDuoColors,
    val duoSettings: ProDuoColors,
    /** Behind the Split icon of an entry in a list. */
    val splitTint: Color,
) {
    fun duo(tone: ProDuoTone): ProDuoColors =
        when (tone) {
            ProDuoTone.Reports -> duoReports
            ProDuoTone.Split -> duoSplit
            ProDuoTone.Loans -> duoLoans
            ProDuoTone.Friends -> duoFriends
            ProDuoTone.Categories -> duoCategories
            ProDuoTone.Settings -> duoSettings
        }

    fun category(id: String): CategoryColorPair =
        when (id) {
            "food" -> categoryFood
            "transport" -> categoryTransport
            "shopping" -> categoryShopping
            "bills" -> categoryBills
            "health" -> categoryHealth
            "entertainment" -> categoryEntertainment
            "coffee" -> categoryCoffee
            "pet" -> categoryPet
            else -> categoryOther
        }
}

val LocalProColors = staticCompositionLocalOf { ProLightColors }

private val lightHeroGradientStops =
    listOf(
        Color(0xFF01579B),
        Color(0xFF015D9F),
        Color(0xFF0472B3),
        Color(0xFF0288D1),
        Color(0xFF0293DC),
        Color(0xFF039BE5),
    )

val ProLightColors =
    ProColors(
        navy = Color(0xFF01579B),
        primary = Color(0xFF0277BD),
        primaryDeep = Color(0xFF0288D1),
        primarySoft = Color(0xFF4FC3F7),
        primaryTint = Color(0xFFE1F5FE),
        primaryTintSoft = Color(0xFFF0FAFF),
        onPrimaryTint = Color(0xFF01579B),
        primaryText = Color(0xFF0269A4),
        onPrimary = Color(0xFFFFFFFF),
        onPrimaryWarm = Color(0xFFFFFDF6),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF212121),
        onSurfaceVariant = Color(0xFF424242),
        onSurfaceMuted = Color(0xFF616161),
        paper = Color(0xFFF5F5F5),
        paperAlt = Color(0xFFEEEEEE),
        surfaceInset = Color(0xFFEEEEEE),
        trackInset = Color(0xFFE4E4E4),
        trackThumb = Color(0xFFFFFFFF),
        splashGround = Color(0xFF0277BD),
        onSplash = Color(0xFFFFFFFF),
        keypadKeyPressed = Color(0xFFEEEEEE),
        success = Color(0xFF2E7D32),
        successSoft = Color(0xFF81C784),
        successTint = Color(0xFFE6F4E7),
        highlight = Color(0xFFF2B33D),
        highlightSoft = Color(0xFFF7CE7A),
        highlightDeep = Color(0xFF8A5A00),
        highlightTint = Color(0xFFFDF3DF),
        danger = Color(0xFFC62828),
        dangerFill = Color(0xFFC62828),
        dangerSoft = Color(0xFFE57373),
        dangerTint = Color(0xFFFDEAEA),
        warning = Color(0xFF8A5A00),
        warningTint = Color(0xFFF5E6A3),
        tag = Color(0xFFFB8C00),
        tagDeep = Color(0xFFB35400),
        tagSoft = Color(0xFFFFB74D),
        tagTint = Color(0xFFFFF1E0),
        muted = Color(0xFF6B6B6B),
        muted2 = Color(0xFFBDBDBD),
        line = Color(0x19212121),
        lineSoft = Color(0x0F212121),
        lineStrong = Color(0xFFE0E0E0),
        scrim = Color(0x6B2B1F17),
        navInactive = Color(0xFF616161),
        toastDisc = Color(0x1FFFFFFF),
        toastDetail = Color(0xFFD6D6D6),
        toastAction = Color(0xFF4FC3F7),
        toastDone = Color(0xFF81C784),
        toastDoneHalo = Color(0x3D81C784),
        toastInfo = Color(0xFF4FC3F7),
        toastProblem = Color(0xFFE57373),
        cardShadowTint = Color(0xFF01579B),
        heroGradientStops = lightHeroGradientStops,
        chartBar = Color(0xFF4FC3F7),
        chartBarSelected = Color(0xFF0277BD),
        chartBarPale = Color(0xFFCDEEFC),
        chartSegments = listOf(Color(0xFF01579B), Color(0xFF0288D1), Color(0xFF4FC3F7), Color(0xFFB0BEC5)),
        calendarLevelNone = ProTileColors(Color(0xFFF5F5F5), Color(0xFF616161)),
        calendarLevelLow = ProTileColors(Color(0xFFE1F5FE), Color(0xFF212121)),
        calendarLevelMiddle = ProTileColors(Color(0xFF81D4FA), Color(0xFF212121)),
        calendarLevelHigh = ProTileColors(Color(0xFF0277BD), Color(0xFFFFFFFF)),
        markGreen = ProTileColors(Color(0xFFC8E6C9), Color(0xFF1B5E20)),
        markOrange = ProTileColors(Color(0xFFFFE0B2), Color(0xFF5D3200)),
        markViolet = ProTileColors(Color(0xFFD1C4E9), Color(0xFF311B92)),
        markRed = ProTileColors(Color(0xFFFFCCBC), Color(0xFF6D2300)),
        markTeal = ProTileColors(Color(0xFFB2DFDB), Color(0xFF004D40)),
        inactive = Color(0xFF8A8A8A),
        categoryFood = CategoryColorPair(Color(0xFF039BE5), Color(0xFFE1F5FE)),
        categoryTransport = CategoryColorPair(Color(0xFF0288D1), Color(0xFFE1F5FE)),
        categoryShopping = CategoryColorPair(Color(0xFFEF5350), Color(0xFFFDEAEA)),
        categoryBills = CategoryColorPair(Color(0xFF757575), Color(0xFFEEEEEE)),
        categoryHealth = CategoryColorPair(Color(0xFF4CAF50), Color(0xFFE6F4E7)),
        categoryEntertainment = CategoryColorPair(Color(0xFF01579B), Color(0xFFE1F5FE)),
        categoryCoffee = CategoryColorPair(Color(0xFFB97D13), Color(0xFFFDF3DF)),
        categoryPet = CategoryColorPair(Color(0xFF66BB6A), Color(0xFFDCEDC8)),
        categoryOther = CategoryColorPair(Color(0xFF9E9E9E), Color(0xFFEEEEEE)),
        duoReports = ProDuoColors(Color(0xFF01579B), Color(0xFF0288D1)),
        duoSplit = ProDuoColors(Color(0xFF00695C), Color(0xFF1C9C88)),
        duoLoans = ProDuoColors(Color(0xFF303F9F), Color(0xFF7584D6)),
        duoFriends = ProDuoColors(Color(0xFF6A3A8C), Color(0xFFAE72C9)),
        duoCategories = ProDuoColors(Color(0xFF6D4C41), Color(0xFFA1857A)),
        duoSettings = ProDuoColors(Color(0xFF455A64), Color(0xFF71878F)),
        splitTint = Color(0xFFE6F5F3),
    )

private val darkHeroGradientStops =
    listOf(
        Color(0xFF062339),
        Color(0xFF072D49),
        Color(0xFF083550),
        Color(0xFF0A3A5C),
        Color(0xFF0B4568),
        Color(0xFF0D4F79),
    )

val ProDarkColors =
    ProColors(
        navy = Color(0xFF081726),
        primary = Color(0xFF0277BD),
        primaryDeep = Color(0xFF0D4368),
        primarySoft = Color(0xFF4FC3F7),
        primaryTint = Color(0x262BA9E8),
        primaryTintSoft = Color(0x142BA9E8),
        onPrimaryTint = Color(0xFF7FD0F5),
        primaryText = Color(0xFF4FC3F7),
        onPrimary = Color(0xFFFFFFFF),
        onPrimaryWarm = Color(0xFFFFFFFF),
        surface = Color(0xFF18232F),
        onSurface = Color(0xFFF2F6FB),
        onSurfaceVariant = Color(0xFFC2CEDB),
        onSurfaceMuted = Color(0xFF8A97A7),
        paper = Color(0xFF0D1622),
        paperAlt = Color(0xFF18232F),
        surfaceInset = Color(0xFF223140),
        trackInset = Color(0xFF18232F),
        trackThumb = Color(0xFF3D4B5B),
        splashGround = Color(0xFF0D4368),
        onSplash = Color(0xFFFFFFFF),
        keypadKeyPressed = Color(0xFF223140),
        success = Color(0xFF5CC86A),
        successSoft = Color(0xFF5CC86A),
        successTint = Color(0x295CC86A),
        highlight = Color(0xFFF2B33D),
        highlightSoft = Color(0xFFF2B33D),
        highlightDeep = Color(0xFFF0B84A),
        highlightTint = Color(0x29F2B33D),
        danger = Color(0xFFFF6F6B),
        dangerFill = Color(0xFFC62828),
        dangerSoft = Color(0xFFFF6F6B),
        dangerTint = Color(0x2EFF6F6B),
        warning = Color(0xFFE0A030),
        warningTint = Color(0xFF3D341B),
        tag = Color(0xFFFF9A3D),
        tagDeep = Color(0xFFFFB15E),
        tagSoft = Color(0xFFFF9A3D),
        tagTint = Color(0x29FF9A3D),
        muted = Color(0xFF8493A6),
        muted2 = Color(0xFF8A97A7),
        line = Color(0x19FFFFFF),
        lineSoft = Color(0x0EFFFFFF),
        lineStrong = Color(0xFF2E3A47),
        scrim = Color(0xCC000000),
        navInactive = Color(0xFF8A97A7),
        toastDisc = Color(0x140D1622),
        toastDetail = Color(0xFF4A5563),
        toastAction = Color(0xFF0269A4),
        toastDone = Color(0xFF2E7D32),
        toastDoneHalo = Color(0x332E7D32),
        toastInfo = Color(0xFF0269A4),
        toastProblem = Color(0xFFC62828),
        cardShadowTint = Color(0xFF000000),
        heroGradientStops = darkHeroGradientStops,
        chartBar = Color(0xFF0277BD),
        chartBarSelected = Color(0xFF7FD0F5),
        chartBarPale = Color(0xFF1F4258),
        chartSegments = listOf(Color(0xFFB3E5FC), Color(0xFF4FC3F7), Color(0xFF0288D1), Color(0xFF5B6B7C)),
        calendarLevelNone = ProTileColors(Color(0xFF1F2C39), Color(0xFF8A97A7)),
        calendarLevelLow = ProTileColors(Color(0xFF0D4368), Color(0xFFF2F6FB)),
        calendarLevelMiddle = ProTileColors(Color(0xFF0277BD), Color(0xFFFFFFFF)),
        calendarLevelHigh = ProTileColors(Color(0xFF7FD0F5), Color(0xFF081726)),
        markGreen = ProTileColors(Color(0xFF21472B), Color(0xFFA5E3AE)),
        markOrange = ProTileColors(Color(0xFF4F3718), Color(0xFFFFCB8A)),
        markViolet = ProTileColors(Color(0xFF3A3160), Color(0xFFD3C8FF)),
        markRed = ProTileColors(Color(0xFF542D22), Color(0xFFFFBFA8)),
        markTeal = ProTileColors(Color(0xFF17484A), Color(0xFF9FE3DC)),
        inactive = Color(0xFF6F7D8D),
        categoryFood = CategoryColorPair(Color(0xFF2BA9E8), Color(0x262BA9E8)),
        categoryTransport = CategoryColorPair(Color(0xFF4FC3F7), Color(0x262BA9E8)),
        categoryShopping = CategoryColorPair(Color(0xFFFF6F6B), Color(0x2EFF6F6B)),
        categoryBills = CategoryColorPair(Color(0xFF8A97A7), Color(0xFF223140)),
        categoryHealth = CategoryColorPair(Color(0xFF5CC86A), Color(0x295CC86A)),
        categoryEntertainment = CategoryColorPair(Color(0xFF4FC3F7), Color(0x262BA9E8)),
        categoryCoffee = CategoryColorPair(Color(0xFFF0B84A), Color(0x29F2B33D)),
        categoryPet = CategoryColorPair(Color(0xFF5CC86A), Color(0x295CC86A)),
        categoryOther = CategoryColorPair(Color(0xFF8A97A7), Color(0xFF223140)),
        duoReports = ProDuoColors(Color(0xFF7FD0F5), Color(0xFF2B9FDB)),
        duoSplit = ProDuoColors(Color(0xFF6FD6C4), Color(0xFF2FA08F)),
        duoLoans = ProDuoColors(Color(0xFFAEB9F5), Color(0xFF7C8AE0)),
        duoFriends = ProDuoColors(Color(0xFFD9A9EC), Color(0xFFAD74C8)),
        duoCategories = ProDuoColors(Color(0xFFD9B8A8), Color(0xFFA98A7C)),
        duoSettings = ProDuoColors(Color(0xFFB4C3CE), Color(0xFF7F93A1)),
        splitTint = Color(0x294DB6A5),
    )
