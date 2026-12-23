/*
 * Copyright © Harsh Shandilya.
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package dev.msfjarvis.claw.android.benchmark

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Frame journeys use the installed app's live Lobsters data; they are not fixture-backed. */
class FrameTimingJourneys {
  @get:Rule val benchmarkRule = MacrobenchmarkRule()
  private lateinit var device: UiDevice

  @Before
  fun setUp() {
    device =
      UiDevice.getInstance(androidx.test.platform.app.InstrumentationRegistry.getInstrumentation())
  }

  @Test
  fun feedFling_includingSharedBoundsRegistration() {
    measureJourney {
      val feed = requireObject(By.res("feed_list"))
      check(feed.fling(Direction.DOWN)) { "Feed did not scroll down; live feed is too short" }
      check(feed.fling(Direction.UP)) { "Feed did not scroll back up; live feed is too short" }
    }
  }

  @Test
  fun discussionScrollAndCollapseReexpand() {
    measureJourney {
      requireObject(By.res("comments_button")).click()
      requireObject(By.res("comments_header"))
      requireObject(By.res("comment_entry"))
      val comments = requireObject(By.res("comments_list"))
      repeat(3) {
        check(comments.scroll(Direction.DOWN, 0.8f)) {
          "Discussion did not scroll down; live discussion is too short"
        }
        check(comments.scroll(Direction.UP, 0.8f)) {
          "Discussion did not scroll back up; live discussion is too short"
        }
      }
      requireObject(By.res("comment_entry")).longClick()
      device.waitForIdle()
      requireObject(By.res("comment_entry")).click()
      device.pressBack()
    }
  }

  @Test
  fun searchTyping() {
    measureJourney {
      requireObject(By.desc("Search posts")).click()
      val searchField = requireObject(By.clazz("android.widget.EditText"))
      searchField.setText("compose")
      searchField.setText("compose performance")
      device.waitForIdle()
    }
  }

  private fun measureJourney(journey: UiDevice.() -> Unit) {
    benchmarkRule.measureRepeated(
      packageName = PACKAGE_NAME,
      metrics = listOf(FrameTimingMetric()),
      compilationMode = CompilationMode.None(),
      startupMode = StartupMode.COLD,
      iterations = 10,
      setupBlock = {
        device.executeShellCommand("pm clear $PACKAGE_NAME")
        startActivityAndWait()
        device.waitForIdle()
      },
    ) {
      device.journey()
    }
  }

  private fun UiDevice.requireObject(selector: BySelector): UiObject2 {
    check(wait(Until.hasObject(selector), 15_000L)) {
      "Benchmark workload prerequisite not present: $selector"
    }
    return checkNotNull(findObject(selector))
  }
}
