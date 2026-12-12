/*
 * Copyright © Harsh Shandilya.
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package dev.msfjarvis.claw.android

import androidx.test.platform.app.InstrumentationRegistry
import dev.msfjarvis.claw.android.zipline.AndroidZiplineParserClient
import dev.msfjarvis.claw.api.ParserRuntimeConfig
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertTrue
import org.junit.Test

class ZiplineRegressionTest {
  @Test
  fun parsesCommentContainingTableLink(): Unit = runBlocking {
    val client =
      AndroidZiplineParserClient(
        InstrumentationRegistry.getInstrumentation().targetContext.applicationContext,
        OkHttpClient(),
        ParserRuntimeConfig(manifestUrl = "", verifySignatures = false),
      )
    try {
      val details =
        client
          .service()
          .parsePostDetails(
            """
            <ol class="stories"><li class="story" data-shortid="story1">
              <div class="details"><span class="link h-cite"><a href="/s/story1/test">Test</a></span></div>
            </li></ol>
            <ol class="comments"><li class="comments_subtree"><div class="comment" data-shortid="comment1">
              <div class="comment_text"><table><tr><td><a href="https://example.com">Link</a></td></tr></table></div>
            </div></li></ol>
            """
              .trimIndent()
          )
      assertTrue(details.comments.single().comment.contains("Link"))
    } finally {
      client.close()
    }
  }

  @Test
  fun loadsEmbeddedParser(): Unit = runBlocking {
    val client =
      AndroidZiplineParserClient(
        InstrumentationRegistry.getInstrumentation().targetContext.applicationContext,
        OkHttpClient(),
        ParserRuntimeConfig(manifestUrl = "", verifySignatures = false),
      )
    try {
      client.service().parseCsrfToken("<meta name=\"csrf-token\" content=\"test\">")
    } finally {
      client.close()
    }
  }
}
