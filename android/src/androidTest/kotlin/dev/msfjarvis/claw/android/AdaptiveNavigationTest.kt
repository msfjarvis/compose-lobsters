/*
 * Copyright © Harsh Shandilya.
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package dev.msfjarvis.claw.android

import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.core.net.toUri
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

class AdaptiveNavigationTest {
  @get:Rule val compose = createEmptyComposeRule()

  @Test
  fun compactCommentsShowBackWithoutFeedNavigation() {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    assumeTrue(context.resources.configuration.screenWidthDp < 600)
    val intent =
      Intent(context, MainActivity::class.java).apply {
        data = "${BuildConfig.DEEPLINK_SCHEME}://comments/ktew3s".toUri()
      }
    ActivityScenario.launch<MainActivity>(intent).use { scenario ->
      compose.waitUntil(timeoutMillis = 10_000) {
        var uri: String? = null
        scenario.onActivity { uri = it.webUri }
        uri == "https://lobste.rs/s/ktew3s/c"
      }
      compose.onNodeWithContentDescription("Go back to previous screen").assertIsDisplayed()
      compose.onNodeWithTag("HOTTEST").assertDoesNotExist()
    }
  }

  @Test
  fun threePaneSettingsAndTagFilteringKeepTheirParentsAndBackStack() {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    assumeTrue(context.resources.configuration.screenWidthDp >= 1200)
    ActivityScenario.launch<MainActivity>(Intent(context, MainActivity::class.java)).use { scenario
      ->
      compose.onNodeWithContentDescription("Settings").performClick()
      compose.onNodeWithText("Data Management").assertIsDisplayed()
      compose.onNodeWithTag("HOTTEST").assertIsDisplayed()
      compose.onNodeWithContentDescription("Close detail").assertDoesNotExist()
      compose.onNodeWithText("Tag filtering").performClick()
      compose.waitUntil(timeoutMillis = 30_000) {
        compose
          .onAllNodes(hasText("Posts with selected tags", substring = true))
          .fetchSemanticsNodes()
          .isNotEmpty()
      }
      val settings = compose.onNodeWithText("Data Management").getUnclippedBoundsInRoot()
      val tags =
        compose
          .onNodeWithText("Posts with selected tags", substring = true)
          .getUnclippedBoundsInRoot()
      check(settings.right < tags.left)
      scenario.recreate()
      compose.onNodeWithText("Data Management").assertIsDisplayed()
      compose.onNodeWithText("Posts with selected tags", substring = true).assertIsDisplayed()
      compose.onNodeWithContentDescription("Go back to previous screen").performClick()
      compose.onNodeWithText("Data Management").assertIsDisplayed()
      compose.onNodeWithText("Posts with selected tags", substring = true).assertDoesNotExist()
      compose.onNodeWithContentDescription("Go back to previous screen").performClick()
      compose.onNodeWithText("Data Management").assertDoesNotExist()
      compose.onNodeWithTag("HOTTEST").assertIsDisplayed()
    }
  }

  @Test
  fun twoPaneSettingsAndTagFilteringKeepTheirParentsAndBackStack() {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    val width = context.resources.configuration.screenWidthDp
    assumeTrue(width in 600..1199)
    ActivityScenario.launch<MainActivity>(Intent(context, MainActivity::class.java)).use { scenario
      ->
      val logo =
        compose.onNodeWithContentDescription("The app icon for Claw").getUnclippedBoundsInRoot()
      compose.onNodeWithContentDescription("Settings").performClick()
      compose.onNodeWithText("Data Management").assertIsDisplayed()
      compose.onNodeWithTag("HOTTEST").assertIsDisplayed()
      compose.onNodeWithContentDescription("Close detail").assertDoesNotExist()
      compose.onNodeWithContentDescription("The app icon for Claw").assertDoesNotExist()
      val back =
        compose
          .onNodeWithContentDescription("Go back to previous screen")
          .assertIsDisplayed()
          .getUnclippedBoundsInRoot()
      check(back.left + back.right == logo.left + logo.right)
      val title =
        compose.onNodeWithText(context.getString(R.string.app_name)).getUnclippedBoundsInRoot()
      check(back.right <= title.left)
      compose.onNodeWithText("Tag filtering").performClick()
      compose.waitUntil(timeoutMillis = 30_000) {
        compose
          .onAllNodes(hasText("Posts with selected tags", substring = true))
          .fetchSemanticsNodes()
          .isNotEmpty()
      }
      val settings = compose.onNodeWithText("Data Management").getUnclippedBoundsInRoot()
      val tags =
        compose
          .onNodeWithText("Posts with selected tags", substring = true)
          .getUnclippedBoundsInRoot()
      check(settings.right < tags.left)
      scenario.recreate()
      compose.onNodeWithText("Data Management").assertIsDisplayed()
      compose.onNodeWithText("Posts with selected tags", substring = true).assertIsDisplayed()
      compose.onNodeWithContentDescription("Go back to previous screen").performClick()
      compose.onNodeWithText("Data Management").assertIsDisplayed()
      compose.onNodeWithContentDescription("Go back to previous screen").performClick()
      compose.onNodeWithText("Data Management").assertDoesNotExist()
      compose.onNodeWithTag("HOTTEST").assertIsDisplayed()
      compose.onNodeWithContentDescription("The app icon for Claw").assertIsDisplayed()
      compose.onNodeWithContentDescription("Go back to previous screen").assertDoesNotExist()
    }
  }

  @Test
  fun expandedSearchRetainsNavigationAndAcceptsQuery() {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    assumeTrue(context.resources.configuration.screenWidthDp >= 840)
    ActivityScenario.launch<MainActivity>(Intent(context, MainActivity::class.java)).use { scenario
      ->
      compose.onNodeWithContentDescription("Search posts").performClick()
      compose.onAllNodes(hasSetTextAction())[0].performTextReplacement("compose")
      compose.onAllNodes(hasSetTextAction())[0].assertTextContains("compose")
      compose.onNodeWithTag("HOTTEST").assertIsDisplayed()
      scenario.recreate()
      compose.onAllNodes(hasSetTextAction())[0].assertTextContains("compose")
      compose.onNodeWithTag("HOTTEST").assertIsDisplayed()
    }
  }

  @Test
  fun expandedCommentsKeepFeedNavigationWithBackArrow() {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    assumeTrue(context.resources.configuration.screenWidthDp >= 840)
    val intent =
      Intent(context, MainActivity::class.java).apply {
        data = "${BuildConfig.DEEPLINK_SCHEME}://comments/ktew3s".toUri()
      }
    ActivityScenario.launch<MainActivity>(intent).use { scenario ->
      compose.waitUntil(timeoutMillis = 10_000) {
        var uri: String? = null
        scenario.onActivity { uri = it.webUri }
        uri == "https://lobste.rs/s/ktew3s/c"
      }
      compose.onNodeWithTag("HOTTEST").assertIsDisplayed()
      compose.onNodeWithContentDescription("Close detail").assertDoesNotExist()
      val back =
        compose
          .onNodeWithContentDescription("Go back to previous screen")
          .getUnclippedBoundsInRoot()
      val search = compose.onNodeWithContentDescription("Search posts").getUnclippedBoundsInRoot()
      check(back.right < search.left)
      compose.onNodeWithContentDescription("Settings").performClick()
      compose.onNodeWithText("Data Management").assertIsDisplayed()
      compose.onNodeWithContentDescription("Close detail").assertDoesNotExist()
      compose.onNodeWithContentDescription("Go back to previous screen").performClick()
      compose.onNodeWithContentDescription("Close detail").assertDoesNotExist()
      compose.onNodeWithContentDescription("Go back to previous screen").performClick()
      compose.waitUntil(timeoutMillis = 10_000) {
        var uri: String? = null
        scenario.onActivity { uri = it.webUri }
        uri == "https://lobste.rs/"
      }
    }
  }
}
