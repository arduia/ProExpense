package com.arduia.expense.ui.design

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.arduia.expense.shared.R
import com.arduia.expense.ui.theme.ProExpenseTheme

enum class ProIconGlyph(
    @DrawableRes val resId: Int,
) : ProGlyph {
    Home(R.drawable.ic_home),
    Budget(R.drawable.ic_budget),
    Journal(R.drawable.ic_journal),
    More(R.drawable.ic_more),
    Plus(R.drawable.ic_plus),
    DragHandle(R.drawable.ic_drag_handle),
    Minus(R.drawable.ic_minus),
    Back(R.drawable.ic_back),
    Backspace(R.drawable.ic_backspace),
    Close(R.drawable.ic_close),
    ChevronDown(R.drawable.ic_chevron_down),
    ChevronRight(R.drawable.ic_chevron_right),
    Search(R.drawable.ic_search),
    Bell(R.drawable.ic_bell),
    Check(R.drawable.ic_check),
    Warning(R.drawable.ic_warning),
    Sparkle(R.drawable.ic_sparkle),
    At(R.drawable.ic_at),
    Calendar(R.drawable.ic_calendar),
    Clock(R.drawable.ic_clock),
    Note(R.drawable.ic_note),
    Cloud(R.drawable.ic_cloud),
    Edit(R.drawable.ic_edit),
    Archive(R.drawable.ic_archive),
    Trash(R.drawable.ic_trash),
    Repeat(R.drawable.ic_repeat),
    Refresh(R.drawable.ic_refresh),
    Lock(R.drawable.ic_lock),
    User(R.drawable.ic_user),
    UserPlus(R.drawable.ic_user_plus),
    UserCheck(R.drawable.ic_user_check),
    Eye(R.drawable.ic_eye),
    EyeOff(R.drawable.ic_eye_off),
    Fingerprint(R.drawable.ic_fingerprint),
    FeatReports(R.drawable.ic_feat_reports),
    FeatLoan(R.drawable.ic_feat_loan),
    FeatSplit(R.drawable.ic_feat_split),
    FeatEvents(R.drawable.ic_feat_events),
    CatFood(R.drawable.ic_cat_food),
    CatTransport(R.drawable.ic_cat_transport),
    CatShopping(R.drawable.ic_cat_shopping),
    CatBills(R.drawable.ic_cat_bills),
    CatHealth(R.drawable.ic_cat_health),
    CatEntertainment(R.drawable.ic_cat_entertainment),
    CatCoffee(R.drawable.ic_cat_coffee),
    CatPet(R.drawable.ic_cat_pet),
    CatHome(R.drawable.ic_cat_home),
    CatEducation(R.drawable.ic_cat_education),
    CatTravel(R.drawable.ic_cat_travel),
    CatFitness(R.drawable.ic_cat_fitness),
    CatSubscription(R.drawable.ic_cat_subscription),
    CatGift(R.drawable.ic_cat_gift),
    CatInsurance(R.drawable.ic_cat_insurance),
    CatUtilities(R.drawable.ic_cat_utilities),
    CatFamily(R.drawable.ic_cat_family),
    CatSalary(R.drawable.ic_cat_salary),
    CatSavings(R.drawable.ic_cat_savings),
    CatBeauty(R.drawable.ic_cat_beauty),
    CatDefault(R.drawable.ic_cat_default),
    Camera(R.drawable.ic_camera),
    Download(R.drawable.ic_download),
    Upload(R.drawable.ic_upload),
    People(R.drawable.ic_people),
    Share(R.drawable.ic_share),
    Globe(R.drawable.ic_globe),
    Sun(R.drawable.ic_sun),
    Moon(R.drawable.ic_moon),
    Monitor(R.drawable.ic_monitor),
    Phone(R.drawable.ic_phone),
    Device(R.drawable.ic_device),
    Info(R.drawable.ic_info),
    Alert(R.drawable.ic_alert),
    InfoOutline(R.drawable.ic_info_outline),
    Mail(R.drawable.ic_mail),
    Plane(R.drawable.ic_plane),
    Wallet(R.drawable.ic_wallet),
    Undo(R.drawable.ic_undo),
    Filter(R.drawable.ic_sliders),
    Swap(R.drawable.ic_swap),
    ArrowOut(R.drawable.ic_arrow_out),
    Tag(R.drawable.ic_tag),
    Percent(R.drawable.ic_percent),
    Copy(R.drawable.ic_copy),
    Exclaim(R.drawable.ic_exclaim),
    Qr(R.drawable.ic_qr),
    File(R.drawable.ic_file),
    Heart(R.drawable.ic_heart),
    Link(R.drawable.ic_link),
}

private val categoryIconByCatalogueId: Map<String, ProIconGlyph> =
    mapOf(
        "food" to ProIconGlyph.CatFood,
        "transport" to ProIconGlyph.CatTransport,
        "shopping" to ProIconGlyph.CatShopping,
        "bills" to ProIconGlyph.CatBills,
        "health" to ProIconGlyph.CatHealth,
        "entertainment" to ProIconGlyph.CatEntertainment,
        "coffee" to ProIconGlyph.CatCoffee,
        "pet" to ProIconGlyph.CatPet,
        "home" to ProIconGlyph.CatHome,
        "education" to ProIconGlyph.CatEducation,
        "travel" to ProIconGlyph.CatTravel,
        "fitness" to ProIconGlyph.CatFitness,
        "subscription" to ProIconGlyph.CatSubscription,
        "gift" to ProIconGlyph.CatGift,
        "insurance" to ProIconGlyph.CatInsurance,
        "utilities" to ProIconGlyph.CatUtilities,
        "family" to ProIconGlyph.CatFamily,
        "salary" to ProIconGlyph.CatSalary,
        "savings" to ProIconGlyph.CatSavings,
        "beauty" to ProIconGlyph.CatBeauty,
    )

fun categoryIcon(categoryId: String): ProIconGlyph = categoryIconByCatalogueId[categoryId] ?: ProIconGlyph.CatDefault

@Composable
fun ProIcon(
    glyph: ProIconGlyph,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
    size: Dp = ProExpenseTheme.dimensions.iconNav,
) {
    Icon(
        painter = painterResource(glyph.resId),
        contentDescription = contentDescription,
        modifier = modifier.size(size),
        tint = tint,
    )
}
