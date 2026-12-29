/*
 * Copyright © Harsh Shandilya.
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package dev.msfjarvis.claw.android.ui.lists

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImagePainter
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import com.google.common.truth.Truth.assertThat
import dev.msfjarvis.claw.common.theme.LobstersTheme
import dev.msfjarvis.claw.model.UIPost
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoilApi::class)
class NetworkPostsScrollTest {
  @get:Rule val compose = createComposeRule()

  @Test
  fun returningToFilteredFeedKeepsPositionWhilePagesReload() {
    val posts = previewPosts(30)
    val source = MutableStateFlow(PagingData.from(posts))
    val filtered = MutableSharedFlow<PagingData<UIPost>>(extraBufferCapacity = 1)
    var showFeed by mutableStateOf(true)
    lateinit var listState: LazyListState

    compose.setContent {
      listState = rememberLazyListState()
      if (showFeed) {
        CompositionLocalProvider(
          LocalInspectionMode provides true,
          LocalAsyncImagePreviewHandler provides
            AsyncImagePreviewHandler { _, _ -> AsyncImagePainter.State.Loading(null) },
        ) {
          LobstersTheme {
            NetworkPosts(
              lazyPagingItems = filtered.collectAsLazyPagingItems(),
              sourcePagingItems = source.collectAsLazyPagingItems(),
              listState = listState,
              postActions = TEST_POST_ACTIONS,
              contentPadding = PaddingValues(),
              filteredTags = persistentSetOf("blocked"),
            )
          }
        }
      }
    }

    compose.runOnIdle { filtered.tryEmit(PagingData.from(posts)) }
    compose.runOnIdle { runBlocking { listState.scrollToItem(10, 7) } }
    compose.runOnIdle { showFeed = false }
    compose.runOnIdle { showFeed = true }
    // Let the returning feed lay out before the filtered collector receives its first page.
    compose.runOnIdle { filtered.tryEmit(PagingData.from(posts)) }
    compose.runOnIdle {
      assertThat(listState.layoutInfo.totalItemsCount).isEqualTo(posts.size)
      assertThat(listState.firstVisibleItemIndex).isEqualTo(10)
      assertThat(listState.firstVisibleItemScrollOffset).isEqualTo(7)
    }
  }
}
