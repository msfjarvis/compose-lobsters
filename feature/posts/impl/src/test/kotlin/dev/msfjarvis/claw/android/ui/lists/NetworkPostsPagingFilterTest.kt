/*
 * Copyright © Harsh Shandilya.
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package dev.msfjarvis.claw.android.ui.lists

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.testing.asPagingSourceFactory
import androidx.paging.testing.asSnapshot
import com.google.common.truth.Truth.assertThat
import dev.msfjarvis.claw.model.Discussion
import dev.msfjarvis.claw.model.SourceStory
import dev.msfjarvis.claw.model.UIPost
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class NetworkPostsPagingFilterTest {
  @Test
  fun `filters blocked posts before they become list slots`() = runTest {
    val visible = post("visible", tags = listOf("kotlin"))
    val blocked = post("blocked", tags = listOf("blocked"))
    val result =
      flowOf(PagingData.from(listOf(visible, blocked)))
        .filterBlockedPosts(persistentSetOf("blocked"))
        .asSnapshot()

    assertThat(result.map(UIPost::shortId)).containsExactly("visible")
  }

  @Test
  fun `new blocked tag generation updates the filtered posts`() = runTest {
    val first = post("first", tags = listOf("one"))
    val second = post("second", tags = listOf("two"))
    val data = flowOf(PagingData.from(listOf(first, second)))

    val onlyFirst = data.filterBlockedPosts(persistentSetOf("two")).asSnapshot()
    val onlySecond = data.filterBlockedPosts(persistentSetOf("one")).asSnapshot()

    assertThat(onlyFirst.map(UIPost::shortId)).containsExactly("first")
    assertThat(onlySecond.map(UIPost::shortId)).containsExactly("second")
  }

  @Test
  fun `reaches posts after an entirely blocked initial page`() = runTest {
    val posts =
      List(4) { post("blocked-$it", tags = listOf("blocked")) } +
        post("visible", tags = listOf("kotlin"))
    val data =
      Pager(
          PagingConfig(pageSize = 2, initialLoadSize = 2, enablePlaceholders = false),
          pagingSourceFactory = posts.asPagingSourceFactory(),
        )
        .flow

    val filtered =
      data.filterBlockedPosts(persistentSetOf("blocked")).asSnapshot {
        appendScrollWhile { true }
      }

    assertThat(filtered.map(UIPost::shortId)).containsExactly("visible")
  }

  private fun post(shortId: String, tags: List<String>) =
    UIPost(
      discussion =
        Discussion(
          listOf(
            SourceStory(
              shortId = shortId,
              createdAt = "2025-01-01T00:00:00Z",
              title = shortId,
              url = "https://example.com/$shortId",
              submitter = "alice",
              tags = tags,
            )
          )
        ),
      description = "",
      commentCount = 0,
      commentsUrl = "https://example.com/$shortId/comments",
    )
}
