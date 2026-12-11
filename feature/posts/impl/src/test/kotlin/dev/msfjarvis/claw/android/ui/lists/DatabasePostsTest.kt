/*
 * Copyright © Harsh Shandilya.
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package dev.msfjarvis.claw.android.ui.lists

import com.google.common.truth.Truth.assertThat
import dev.msfjarvis.claw.common.posts.PostActions
import org.junit.jupiter.api.Test

class DatabasePostsTest {
  @Test
  fun `random saved post opens through the post action`() {
    val post = previewPosts(1).single()
    var openedPost: Triple<String, String, String>? = null
    val postActions =
      object : PostActions by TEST_POST_ACTIONS {
        override fun viewPost(postId: String, postUrl: String, commentsUrl: String) {
          openedPost = Triple(postId, postUrl, commentsUrl)
        }
      }

    openRandomSavedPost(listOf(post), postActions)

    assertThat(openedPost).isEqualTo(Triple(post.shortId, post.url, post.commentsUrl))
  }

  @Test
  fun `random saved post does nothing when there are no saved posts`() {
    var opened = false
    val postActions =
      object : PostActions by TEST_POST_ACTIONS {
        override fun viewPost(postId: String, postUrl: String, commentsUrl: String) {
          opened = true
        }
      }

    openRandomSavedPost(emptyList(), postActions)

    assertThat(opened).isFalse()
  }

  @Test
  fun `random saved post opens one of the available posts`() {
    val posts = previewPosts(4)
    var openedPost: Triple<String, String, String>? = null
    val postActions =
      object : PostActions by TEST_POST_ACTIONS {
        override fun viewPost(postId: String, postUrl: String, commentsUrl: String) {
          openedPost = Triple(postId, postUrl, commentsUrl)
        }
      }

    openRandomSavedPost(posts, postActions)

    assertThat(posts.map { Triple(it.shortId, it.url, it.commentsUrl) }).contains(openedPost)
  }
}
