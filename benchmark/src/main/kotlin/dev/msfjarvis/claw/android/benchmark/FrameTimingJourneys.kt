/*
 * Copyright © Harsh Shandilya.
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package dev.msfjarvis.claw.android.benchmark

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import androidx.test.uiautomator.type
import java.util.regex.Pattern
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
    measureJourney(prepare = { requireObject(By.res("comments_button")) }) {
      val feed = requireObject(By.res("feed_list"))
      check(feed.fling(Direction.DOWN)) { "Live feed was exhausted by the first fling" }
      // A false return at the top is expected: the result means "can still scroll."
      feed.fling(Direction.UP)
    }
  }

  @Test
  fun discussionScrollAndCollapseReexpand() {
    measureJourney(
      prepare = {
        requireObject(By.res("comments_button")).click()
        requireObject(By.res("comments_header"))
        requireObject(By.res(Pattern.compile("comment_entry(_with_replies)?")))
      }
    ) {
      val comments = requireObject(By.res("comments_list"))
      repeat(3) {
        check(comments.scroll(Direction.DOWN, 0.8f)) {
          "Live discussion is too short for the scrolling workload"
        }
      }
      repeat(3) { comments.scroll(Direction.UP, 0.8f) }
      requireObject(By.res("comment_entry_with_replies")).longClick()
      requireObject(By.res("comment_entry_collapsed")).click()
      check(wait(Until.gone(By.res("comment_entry_collapsed")), 5_000L)) {
        "The collapsed comment did not re-expand"
      }
    }
  }

  @Test
  fun searchTyping() {
    measureJourney(
      prepare = {
        requireObject(By.desc("Search posts")).click()
        requireObject(By.clazz("android.widget.EditText").focused(true))
      }
    ) {
      type("compose performance")
      requireObject(By.clazz("android.widget.EditText").text("compose performance"))
    }
  }

  private fun measureJourney(prepare: UiDevice.() -> Unit, journey: UiDevice.() -> Unit) {
    benchmarkRule.measureRepeated(
      packageName = PACKAGE_NAME,
      metrics = listOf(FrameTimingMetric()),
      compilationMode = CompilationMode.None(),
      // These are interaction benchmarks: Cold mode kills the app after setupBlock.
      startupMode = null,
      iterations = 10,
      setupBlock = {
        device.executeShellCommand("pm clear $PACKAGE_NAME")
        startActivityAndWait()
        device.prepare()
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
