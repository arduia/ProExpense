package com.arduia.expense.ui.events

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import com.arduia.expense.feature.plan.ui.PlanKindChooser
import com.arduia.expense.feature.plan.ui.groupcosts.GroupCreateForm
import com.arduia.expense.feature.plan.ui.groupcosts.GroupCreateSheetContent
import com.arduia.expense.feature.plan.ui.groupcosts.GroupDetailScreen
import com.arduia.expense.feature.plan.ui.groupcosts.GroupDetailUi
import com.arduia.expense.feature.plan.ui.groupcosts.GroupEditSheetContent
import com.arduia.expense.feature.plan.ui.groupcosts.GroupExpenseSheetContent
import com.arduia.expense.feature.plan.ui.groupcosts.GroupFriendOption
import com.arduia.expense.feature.plan.ui.groupcosts.GroupFundSheetContent
import com.arduia.expense.feature.plan.ui.groupcosts.GroupFundUi
import com.arduia.expense.feature.plan.ui.groupcosts.GroupPersonUi
import com.arduia.expense.feature.plan.ui.groupcosts.GroupSettleSheetContent
import com.arduia.expense.feature.plan.ui.groupcosts.previewGroupDetail
import com.arduia.expense.feature.plan.ui.groupcosts.previewGroupDetailState
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// REQ-PLN-3 — every settled state of the Group cost screens (spec 25).
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class GroupScreenshotTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val people =
        listOf(
            GroupPersonUi("me", "You", isMe = true, holdsFund = true),
            GroupPersonUi("min", "Min", inUse = true),
            GroupPersonUi("su", "Su"),
        )

    private val shortNote = "The fund is short. Add money to it, or settle the difference."
    private val shortFund = GroupFundUi("$24 short", true, 1f, shortNote)
    private val names = listOf("min" to "Min", "su" to "Su", "aye" to "Aye")
    private val suggestions = names.map { GroupFriendOption(it.first, it.second) }

    private fun capture(
        darkTheme: Boolean = false,
        content: @Composable () -> Unit,
    ) {
        composeTestRule.setContent {
            ProExpenseTheme(darkTheme = darkTheme) {
                Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) { content() }
            }
        }
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    @Composable
    private fun Detail(group: com.arduia.expense.feature.plan.ui.groupcosts.GroupDetailUi = previewGroupDetail) {
        GroupDetailScreen(previewGroupDetailState, group, {}, {}, {}, {}, {})
    }

    @Composable
    private fun Sheet(content: @Composable () -> Unit) {
        Box(Modifier.padding(ProExpenseTheme.dimensions.screenPadding)) { content() }
    }

    @Test
    fun group_detail() = capture { Detail() }

    @Test
    fun group_detail_dark() = capture(darkTheme = true) { Detail() }

    @Test
    fun group_detail_fund_short() =
        capture {
            Detail(
                previewGroupDetail.copy(
                    share = null,
                    fund = shortFund,
                ),
            )
        }

    @Test
    fun group_detail_all_settled() = capture { Detail(previewGroupDetail.copy(owes = emptyList())) }

    @Test
    fun group_create_sheet() =
        capture {
            Sheet {
                GroupCreateSheetContent(
                    form =
                        GroupCreateForm(
                            name = "Penang weekend",
                            chosen = listOf(GroupFriendOption("min", "Min"), GroupFriendOption("su", "Su")),
                            fundRaws = mapOf("me" to "100", "min" to "100", "su" to "100"),
                            limitRaw = "120",
                        ),
                    suggestions = suggestions,
                    datesLabel = "Jun 06 – Jun 08",
                    fundTotalLabel = "$300",
                    kindChooser = { PlanKindChooser(false, true, {}, {}, {}) },
                    onNameChange = {},
                    onToggleFriend = {},
                    onAddingChange = {},
                    onFundChange = { _, _ -> },
                    onLimitChange = {},
                    onPickDates = {},
                    onSave = {},
                )
            }
        }

    @Test
    fun group_add_expense_sheet() =
        capture {
            Sheet { GroupExpenseSheetContent(people, "Seafood dinner", "150", "fund", {}, {}, {}, {}) }
        }

    @Test
    fun group_add_expense_custom_split_sheet() =
        capture {
            val shares = mapOf("fund" to "0", "me" to "60", "min" to "40", "su" to "30")
            Sheet {
                GroupExpenseSheetContent(
                    people,
                    "Seafood dinner",
                    "150",
                    "fund",
                    {},
                    {},
                    {},
                    {},
                    customSplit = true,
                    shareRaws = shares,
                )
            }
        }

    @Test
    fun group_add_fund_sheet() = capture { Sheet { GroupFundSheetContent(people, "min", "50", {}, {}, {}) } }

    @Test
    fun group_settle_sheet() =
        capture {
            val owe = previewGroupDetail.owes.first()
            Sheet { GroupSettleSheetContent(owe, "", {}, {}, {}) }
        }

    @Test
    fun group_edit_sheet() =
        capture {
            val blocked = "Can't remove Min — they are in an expense."
            Sheet { GroupEditSheetContent(people, "Aye", blocked, {}, {}, {}) }
        }
}
