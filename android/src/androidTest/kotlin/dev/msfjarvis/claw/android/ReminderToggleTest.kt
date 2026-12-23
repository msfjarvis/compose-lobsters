/*
 * Copyright © Harsh Shandilya.
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package dev.msfjarvis.claw.android

import android.Manifest
import android.app.UiAutomation
import android.content.Intent
import android.os.Build
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isOff
import androidx.compose.ui.test.isOn
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test

class ReminderToggleTest {
  @get:Rule val compose = createEmptyComposeRule()

  @Test
  fun reminderSwitchUpdatesWithoutLeavingSettings() {
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    val context = instrumentation.targetContext
    // Permission prompts are an OS interaction, not the settings toggle behavior under test.
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      instrumentation
        .getUiAutomation(UiAutomation.FLAG_DONT_USE_ACCESSIBILITY)
        .grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
    }
    ActivityScenario.launch<MainActivity>(Intent(context, MainActivity::class.java)).use {
      compose.onNodeWithContentDescription("Settings").performClick()
      val tag = "daily_saved_post_reminder_switch"
      val toggle = compose.onNodeWithTag(tag).performScrollTo()
      toggle.assertIsOff()
      toggle.performClick()
      compose.waitUntil(5_000) {
        compose.onAllNodes(hasTestTag(tag) and isOn()).fetchSemanticsNodes().isNotEmpty()
      }
      toggle.assertIsOn()
      toggle.performClick()
      compose.waitUntil(5_000) {
        compose.onAllNodes(hasTestTag(tag) and isOff()).fetchSemanticsNodes().isNotEmpty()
      }
      toggle.assertIsOff()
    }
  }
}
