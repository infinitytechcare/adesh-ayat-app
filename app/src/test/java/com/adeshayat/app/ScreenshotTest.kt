package com.adeshayat.app

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.adeshayat.app.ui.AdeshTheme
import com.adeshayat.app.ui.HomeScreen
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * ফোন ছাড়াই UI-র ছবি তোলে: `./gradlew testDebugUnitTest` চালালে
 * app/build/outputs/roborazzi/ ফোল্ডারে PNG তৈরি হয়।
 * সাধারণ (৩৬০dp), ছোট (৩২০dp) ফোন আর বড় ফন্ট (১.৩x) — তিন অবস্থাতেই দেখা হয়।
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xxhdpi")
class ScreenshotTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val vm by lazy { PlayerViewModel(ApplicationProvider.getApplicationContext<Application>()) }

    private fun show(fontScale: Float = 1f, before: (PlayerViewModel) -> Unit = {}) {
        before(vm)
        rule.setContent {
            Scaled(fontScale) { AdeshTheme { HomeScreen(vm) } }
        }
        rule.waitForIdle()
    }

    @Composable
    private fun Scaled(fontScale: Float, content: @Composable () -> Unit) {
        val d = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(d.density, d.fontScale * fontScale), content = content)
    }

    private fun shot(name: String, idle: Boolean = true) {
        if (idle) rule.waitForIdle() else { rule.mainClock.advanceTimeBy(800) }
        captureScreenRoboImage("build/outputs/roborazzi/$name.png")
    }

    private fun scrollTo(index: Int) {
        rule.onNodeWithTag("verseList").performScrollToIndex(index)
        rule.waitForIdle()
    }

    // ---------------- ৩৬০dp (সাধারণ ফোন)

    @Test fun a01_home_top() { show(); shot("a01_home_top") }

    @Test fun a02_home_cards() { show(); scrollTo(2); shot("a02_home_cards") }

    @Test fun a03_card_continuation_hadith() {
        show { it.updateSearch("৪:৩৬") }
        scrollTo(2); shot("a03_card_continuation_hadith")
    }

    @Test fun a04_copy_menu() {
        show(); scrollTo(2)
        rule.onAllNodesWithContentDescription("কপি")[0].performClick()
        shot("a04_copy_menu")
    }

    @Test fun a05_dropdown_style() {
        show { it.updateCategoryStyle(CategoryStyle.DROPDOWN) }
        scrollTo(1); shot("a05_dropdown_style")
    }

    @Test fun a06_offline_filter_empty() {
        show { it.toggleOfflineOnly() }
        shot("a06_offline_filter_empty")
    }

    @Test fun a07_settings() {
        show()
        rule.onNodeWithContentDescription("সেটিংস").performClick()
        shot("a07_settings")
    }

    @Test fun a08_reciter_dialog() {
        show()
        rule.onNodeWithContentDescription("সেটিংস").performClick()
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithText("চাপ দিয়ে অন্য ক্বারী", substring = true).performClick()
        shot("a08_reciter_dialog", idle = false)
    }

    @Test fun a09_search_results() {
        show { it.updateSearch("ধৈর্য") }
        shot("a09_search_results")
    }

    @Test fun a10_theme_selected() {
        show { it.selectCategory(101) }
        shot("a10_theme_selected")
    }

    // ---------------- বড় ফন্ট (১.৩x)

    @Test fun b01_home_top_bigfont() { show(1.3f); shot("b01_home_top_bigfont") }

    @Test fun b02_home_cards_bigfont() { show(1.3f); scrollTo(2); shot("b02_home_cards_bigfont") }

    @Test fun b03_settings_bigfont() {
        show(1.3f)
        rule.onNodeWithContentDescription("সেটিংস").performClick()
        shot("b03_settings_bigfont")
    }

    // ---------------- ছোট ফোন (৩২০dp)

    @Config(qualifiers = "w320dp-h640dp-xhdpi")
    @Test fun c01_home_top_small() { show(); shot("c01_home_top_small") }

    @Config(qualifiers = "w320dp-h640dp-xhdpi")
    @Test fun c02_home_cards_small() { show(); scrollTo(2); shot("c02_home_cards_small") }

    @Config(qualifiers = "w320dp-h640dp-xhdpi")
    @Test fun c03_continuation_small() {
        show { it.updateSearch("৪:৩৬") }
        scrollTo(2); shot("c03_continuation_small")
    }
}
