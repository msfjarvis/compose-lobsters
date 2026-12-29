/*
 * Copyright © Harsh Shandilya.
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package dev.msfjarvis.claw.android.ui.lists

import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.filter
import dev.msfjarvis.claw.common.posts.PostActions
import dev.msfjarvis.claw.common.theme.LobstersTheme
import dev.msfjarvis.claw.common.ui.NetworkError
import dev.msfjarvis.claw.common.ui.ProgressBar
import dev.msfjarvis.claw.common.ui.preview.DevicePreviews
import dev.msfjarvis.claw.feature.posts.impl.R
import dev.msfjarvis.claw.model.UIPost
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

internal val FeedMaxWidth = 720.dp

/** Removes blocked posts from PagingData so filtered entries do not occupy lazy-list slots. */
internal fun Flow<PagingData<UIPost>>.filterBlockedPosts(
  filteredTags: ImmutableSet<String>
): Flow<PagingData<UIPost>> = map { pagingData ->
  if (filteredTags.isEmpty()) pagingData
  else
    pagingData.filter { post ->
      post.tags.none(filteredTags::contains)
    }
}

/**
 * [lazyPagingItems] is the data being displayed, containing filtered posts after applying tag
 * blocks. [sourcePagingItems] is unfiltered, and is used to cross-check whether filtering is making
 * [lazyPagingItems] empty.
 */
@Composable
fun NetworkPosts(
  lazyPagingItems: LazyPagingItems<UIPost>,
  sourcePagingItems: LazyPagingItems<UIPost>,
  listState: LazyListState,
  postActions: PostActions,
  contentPadding: PaddingValues,
  filteredTags: ImmutableSet<String>,
  modifier: Modifier = Modifier,
  isZenModeEnabled: Boolean = false,
) {
  ReportDrawnWhen {
    val loadState = lazyPagingItems.loadState
    sourcePagingItems.itemCount > 0 ||
      loadState.refresh is LoadState.Error ||
      (loadState.refresh is LoadState.NotLoading && loadState.append.endOfPaginationReached)
  }
  val refreshLoadState by rememberUpdatedState(lazyPagingItems.loadState.refresh)
  val state = rememberPullToRefreshState()
  PullToRefreshBox(
    modifier = modifier.fillMaxSize(),
    isRefreshing = refreshLoadState == LoadState.Loading,
    state = state,
    onRefresh = { lazyPagingItems.refresh() },
    indicator = {
      PullToRefreshDefaults.Indicator(
        state = state,
        isRefreshing = refreshLoadState == LoadState.Loading,
        modifier = Modifier.align(Alignment.TopCenter).padding(contentPadding),
      )
    },
  ) {
    // Measuring an empty list resets the retained scroll position while filtered pages reload.
    if (lazyPagingItems.itemCount == 0 && refreshLoadState is LoadState.Loading) {
      return@PullToRefreshBox
    }
    if (lazyPagingItems.itemCount == 0 && refreshLoadState is LoadState.Error) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          NetworkError(
            label = stringResource(R.string.failed_to_load_posts),
            error = (refreshLoadState as LoadState.Error).error,
          )
          Button(onClick = { lazyPagingItems.retry() }) { Text(stringResource(R.string.retry)) }
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("feed_list"),
        contentPadding = contentPadding,
        state = listState,
      ) {
        // Search persists raw Paging positions; don't insert chrome ahead of its rows.
        if (lazyPagingItems.loadState.prepend is LoadState.Error) {
          item(key = "prepend_error", contentType = "load-error") {
            Column(
              Modifier.fillMaxWidth().padding(16.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(stringResource(R.string.failed_to_load_more_posts))
              Button(onClick = { lazyPagingItems.retry() }) { Text(stringResource(R.string.retry)) }
            }
          }
        }
        if (lazyPagingItems.loadState.prepend == LoadState.Loading) {
          item(key = "prepend_progressbar", contentType = "loading") {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
              ProgressBar(
                modifier =
                  Modifier.widthIn(max = FeedMaxWidth)
                    .fillMaxWidth()
                    .wrapContentWidth(Alignment.CenterHorizontally)
                    .padding(vertical = 16.dp)
              )
            }
          }
        }
        items(
          count = lazyPagingItems.itemCount,
          // Intentionally keyed on just the index to avoid crashes
          key = { index -> index },
          contentType = lazyPagingItems.itemContentType { "LobstersItem" },
        ) { index ->
          val item = lazyPagingItems[index]
          if (item != null) {
            val isSaved by
              remember(postActions, item) {
                derivedStateOf(structuralEqualityPolicy()) { postActions.isPostSaved(item) }
              }
            val isRead by
              remember(postActions, item) {
                derivedStateOf(structuralEqualityPolicy()) { postActions.isPostRead(item) }
              }
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
              Column(Modifier.widthIn(max = FeedMaxWidth).fillMaxWidth()) {
                LobstersListItem(
                  item = item,
                  isSaved = isSaved,
                  isRead = isRead,
                  postActions = postActions,
                  isZenModeEnabled = isZenModeEnabled,
                )
                HorizontalDivider()
              }
            }
          }
        }
        if (
          filteredTags.isNotEmpty() &&
            sourcePagingItems.itemSnapshotList.items.isNotEmpty() &&
            lazyPagingItems.loadState.append.endOfPaginationReached &&
            sourcePagingItems.itemSnapshotList.items.all { post ->
              post.tags.any(filteredTags::contains)
            }
        ) {
          item(key = "all_posts_filtered", contentType = "empty") {
            Box(Modifier.fillParentMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
              Text(stringResource(R.string.all_posts_filtered))
            }
          }
        }
        if (
          lazyPagingItems.itemCount == 0 &&
            refreshLoadState is LoadState.NotLoading &&
            lazyPagingItems.loadState.append.endOfPaginationReached &&
            (filteredTags.isEmpty() || sourcePagingItems.itemSnapshotList.items.isEmpty())
        ) {
          item(key = "no_posts", contentType = "empty") {
            Box(Modifier.fillParentMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
              Text(stringResource(R.string.no_posts))
            }
          }
        }
        if (lazyPagingItems.loadState.append is LoadState.Error) {
          item(key = "append_error", contentType = "load-error") {
            Column(
              Modifier.fillMaxWidth().padding(16.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(stringResource(R.string.failed_to_load_more_posts))
              Button(onClick = { lazyPagingItems.retry() }) { Text(stringResource(R.string.retry)) }
            }
          }
        }
        if (lazyPagingItems.loadState.append == LoadState.Loading) {
          item(key = "progressbar", contentType = "loading") {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
              ProgressBar(
                modifier =
                  Modifier.widthIn(max = FeedMaxWidth)
                    .fillMaxWidth()
                    .wrapContentWidth(Alignment.CenterHorizontally)
                    .padding(vertical = 16.dp)
              )
            }
          }
        }
      }
    }
  }
}

@DevicePreviews
@Composable
private fun ListPreview() {
  val items = previewPosts(20)
  val flow = MutableStateFlow(PagingData.from(items))
  LobstersTheme {
    NetworkPosts(
      lazyPagingItems = flow.collectAsLazyPagingItems(),
      sourcePagingItems = flow.collectAsLazyPagingItems(),
      listState = rememberLazyListState(),
      postActions = TEST_POST_ACTIONS,
      contentPadding = PaddingValues(),
      filteredTags = persistentSetOf(),
    )
  }
}
