/*
 * Copyright © Harsh Shandilya.
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package dev.msfjarvis.claw.android.paging

import androidx.paging.PagingSource
import com.google.common.truth.Truth.assertThat
import com.slack.eithernet.ApiResult
import dev.msfjarvis.claw.model.LobstersPost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class LobstersPagingSourceTest {
  @Test
  fun `empty page terminates pagination`() = runTest {
    val source =
      LobstersPagingSource(RemoteFetcher { ApiResult.success(emptyList()) }, Dispatchers.Unconfined)

    val result =
      source.load(
        PagingSource.LoadParams.Refresh(key = 1, loadSize = 25, placeholdersEnabled = false)
      )

    assertThat((result as PagingSource.LoadResult.Page).nextKey).isNull()
  }

  @Test
  fun `non-empty page has next key`() = runTest {
    val post = LobstersPost(shortId = "one", title = "One", submitter = "alice")
    val source =
      LobstersPagingSource(
        RemoteFetcher { ApiResult.success(listOf(post)) },
        Dispatchers.Unconfined,
      )

    val result =
      source.load(
        PagingSource.LoadParams.Refresh(key = 1, loadSize = 25, placeholdersEnabled = false)
      )

    assertThat((result as PagingSource.LoadResult.Page).nextKey).isEqualTo(2)
  }
}
