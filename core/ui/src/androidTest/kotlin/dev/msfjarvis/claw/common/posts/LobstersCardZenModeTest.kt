/*
 * Copyright © Harsh Shandilya.
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package dev.msfjarvis.claw.common.posts

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.google.common.truth.Truth.assertThat
import dev.msfjarvis.claw.model.Discussion
import dev.msfjarvis.claw.model.SourceStory
import dev.msfjarvis.claw.model.UIPost
import org.junit.Rule
import org.junit.Test

class LobstersCardZenModeTest {
  @get:Rule val compose = createComposeRule()

  @Test
  fun commentsButtonAndStoryRemainClickable() {
    val post =
      UIPost(
        discussion =
          Discussion(
            stories =
              listOf(
                SourceStory(
                  shortId = "story",
                  createdAt = "2026-01-01T00:00:00Z",
                  title = "A sample story",
                  url = "https://example.com",
                  submitter = "alice",
                  tags = listOf("kotlin"),
                )
              )
          ),
        commentCount = 42,
        commentsUrl = "https://lobste.rs/s/story/c",
        description = "",
      )
    var openedStoryId: String? = null
    var openedCommentsId: String? = null

    compose.setContent {
      LobstersCard(
        post = post,
        isSaved = false,
        isRead = false,
        onPostClick = { openedStoryId = it.shortId },
        onCommentsClick = { openedCommentsId = it.shortId },
        onSaveClick = {},
      )
    }

    compose.onNodeWithTag("comments_button").performClick()
    assertThat(openedCommentsId).isEqualTo("story")
    compose.onNodeWithText("A sample story").performClick()
    assertThat(openedStoryId).isEqualTo("story")
  }
}
