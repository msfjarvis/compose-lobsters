/*
 * Copyright © Harsh Shandilya.
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package dev.msfjarvis.claw.android.glance

import android.annotation.SuppressLint
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.glance.GlanceComposable
import androidx.glance.GlanceTheme
import androidx.glance.material3.ColorProviders
import dev.msfjarvis.claw.common.theme.DarkThemeColors
import dev.msfjarvis.claw.common.theme.LightThemeColors
import dev.msfjarvis.claw.model.Discussion
import dev.msfjarvis.claw.model.SourceStory
import dev.msfjarvis.claw.model.UIPost
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.toPersistentList

@Composable
fun LobstersGlanceTheme(content: @GlanceComposable @Composable () -> Unit) {
  GlanceTheme(
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) GlanceTheme.colors
    else ColorProviders(light = LightThemeColors, dark = DarkThemeColors),
    content,
  )
}

private val SamplePost =
  UIPost(
    discussion =
      Discussion(
        stories =
          listOf(
            SourceStory(
              shortId = "bdzmde",
              title = "Compose Multiplatform makes shared UI simple",
              url = "https://example.com/compose",
              createdAt = "2026-01-02T09:49:33.000-06:00",
              submitter = "alice",
              tags = listOf("android", "compose"),
            )
          )
      ),
    commentCount = 100,
    commentsUrl = "https://lobste.rs/s/bdzmde/compose_multiplatform",
    description = "",
  )

@SuppressLint("VisibleForTests")
fun samplePosts(
  count: Int = 5,
  mutator: UIPost.(idx: Int) -> UIPost = { this },
): PersistentList<UIPost> {
  return buildList(count) { repeat(count) { add(SamplePost.mutator(it)) } }.toPersistentList()
}

internal fun generatedWidgetPreviewPosts(): PersistentList<UIPost> {
  return listOf(
      SamplePost.withPrimaryStory {
          copy(
            shortId = "widget-preview-1",
            title = "Rust 2026 roadmap",
            url = "/s/widget_preview_1",
            submitter = "alice",
            tags = listOf("rust", "roadmap"),
          )
        }
        .copy(
          commentCount = 18,
          commentsUrl = "https://lobste.rs/s/widget_preview_1/rust_2026_roadmap",
          description = "",
        ),
      SamplePost.withPrimaryStory {
          copy(
            shortId = "widget-preview-2",
            title = "SQLite tips for mobile apps",
            url = "/s/widget_preview_2",
            submitter = "bob",
            tags = listOf("sqlite", "android"),
          )
        }
        .copy(
          commentCount = 7,
          commentsUrl = "https://lobste.rs/s/widget_preview_2/sqlite_tips_for_mobile_apps",
          description = "",
        ),
    )
    .toPersistentList()
}

internal fun UIPost.withPrimaryStory(update: SourceStory.() -> SourceStory): UIPost =
  copy(discussion = discussion.copy(stories = listOf(update(discussion.first))))

internal fun generatedWidgetPreviewDelayMinutes(): Long = 15L
