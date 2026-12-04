/*
 * Copyright © Harsh Shandilya.
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package dev.msfjarvis.claw.common.comments

import com.google.common.truth.Truth.assertThat
import com.slack.eithernet.ApiResult
import dev.msfjarvis.claw.api.AuthenticatedLobstersApi
import dev.msfjarvis.claw.api.LobstersApi
import dev.msfjarvis.claw.core.NetworkState
import dev.msfjarvis.claw.core.database.CommentsStorage
import dev.msfjarvis.claw.core.network.SessionCookieStore
import dev.msfjarvis.claw.model.LobstersPost
import dev.msfjarvis.claw.model.LobstersPostDetails
import java.io.IOException
import java.lang.reflect.Proxy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CommentsViewModelTest {
  private val dispatcher = StandardTestDispatcher()
  private var result: ApiResult<LobstersPostDetails, Unit> =
    ApiResult.unknownFailure(IOException("offline"))
  private val api =
    Proxy.newProxyInstance(LobstersApi::class.java.classLoader, arrayOf(LobstersApi::class.java)) {
      _,
      method,
      _ ->
      if (method.name == "getPostDetails") result else error("Unexpected call: ${method.name}")
    } as LobstersApi
  private val storage =
    object : CommentsStorage {
      override suspend fun getSeenCommentIds(postId: String): Set<String>? = null

      override suspend fun rememberCommentIds(postId: String, commentIds: List<String>) = Unit
    }
  private val session =
    object : SessionCookieStore {
      override fun get(): String? = null

      override fun getUsername(): String? = null

      override fun set(cookie: String, username: String) = Unit

      override fun clear() = Unit

      override fun isLoggedIn() = flowOf(false)

      override fun username() = flowOf<String?>(null)
    }

  @BeforeEach
  fun setUp() {
    Dispatchers.setMain(dispatcher)
  }

  @AfterEach
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun `failed refresh preserves previous success but initial failure is shown`() =
    runTest(dispatcher) {
      val viewModel =
        CommentsViewModel(
          api,
          AuthenticatedLobstersApi(api),
          CommentsRepository(storage),
          dispatcher,
          session,
        )
      viewModel.loadPostDetails("post", "url")
      assertThat(viewModel.postDetails).isInstanceOf(NetworkState.Error::class.java)

      result = success("first")
      viewModel.loadPostDetails("post", "url")
      val loaded = viewModel.postDetails
      assertThat(loaded).isInstanceOf(NetworkState.Success::class.java)

      result = ApiResult.unknownFailure(IOException("offline"))
      viewModel.loadPostDetails("post", "url")
      assertThat(viewModel.postDetails).isSameInstanceAs(loaded)

      result = success("updated")
      viewModel.loadPostDetails("post", "url")
      assertThat(viewModel.postDetails).isNotSameInstanceAs(loaded)
      assertThat(viewModel.postDetails).isInstanceOf(NetworkState.Success::class.java)

      result = ApiResult.unknownFailure(IOException("offline"))
      viewModel.loadPostDetails("another-post", "another-url")
      assertThat(viewModel.postDetails).isInstanceOf(NetworkState.Error::class.java)
    }

  private fun success(title: String): ApiResult<LobstersPostDetails, Unit> =
    ApiResult.success(
      LobstersPostDetails(
        listOf(LobstersPost(shortId = "post", title = title, submitter = "user")),
        emptyList(),
        "url",
        0,
      )
    )
}
