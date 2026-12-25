/*
 * Copyright © Harsh Shandilya.
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package dev.msfjarvis.claw.android.glance

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class WidgetVariantComponentsTest {

  @Test
  fun `extractPostDomain normalizes external hosts and falls back for relative urls`() {
    assertThat(extractPostDomain("https://www.rust-lang.org/2026/roadmap"))
      .isEqualTo("rust-lang.org")
    assertThat(extractPostDomain("https://blog.SQLite.org/wal")).isEqualTo("blog.sqlite.org")
    assertThat(extractPostDomain("/s/abc123/ask_lobsters")).isEqualTo("lobste.rs")
    assertThat(extractPostDomain("")).isEqualTo("lobste.rs")
    assertThat(extractPostDomain("not a valid uri :::")).isEqualTo("lobste.rs")
  }

  @Test
  fun `formatCommentCount caps overflow above 99`() {
    assertThat(formatCommentCount(0)).isEqualTo("0")
    assertThat(formatCommentCount(42)).isEqualTo("42")
    assertThat(formatCommentCount(99)).isEqualTo("99")
    assertThat(formatCommentCount(100)).isEqualTo("99+")
    assertThat(formatCommentCount(312)).isEqualTo("99+")
  }
}
