/*
 * Copyright © Harsh Shandilya.
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package dev.msfjarvis.claw.android.glance

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.glance.ColorFilter
import androidx.glance.GlanceComposable
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.components.FilledButton
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.LazyListScope
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import dev.msfjarvis.claw.feature.widgets.impl.BuildConfig
import dev.msfjarvis.claw.feature.widgets.impl.R
import dev.msfjarvis.claw.model.UIPost
import java.net.URI
import java.nio.ByteBuffer
import java.security.MessageDigest
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toPersistentList

enum class WidgetFeedKind(val deeplinkHost: String) {
  Hottest("hottest"),
  Saved("saved"),
}

data class WidgetPostItem(
  val shortId: String,
  val title: String,
  val url: String,
  val submitter: String,
  val tags: ImmutableList<String>,
  val commentCount: Int,
  val userIsAuthor: Boolean = false,
) {
  val domain: String
    get() = extractPostDomain(url)

  val formattedComments: String
    get() = formatCommentCount(commentCount)
}

internal fun UIPost.toWidgetPostItem(): WidgetPostItem =
  WidgetPostItem(
    shortId = shortId,
    title = title,
    url = url,
    submitter = submitter,
    tags = tags.toImmutableList(),
    commentCount = commentCount,
    userIsAuthor = userIsAuthor,
  )

internal fun extractPostDomain(url: String): String {
  if (url.isBlank() || url.startsWith('/')) return "lobste.rs"
  return try {
    val host = URI(url).host?.lowercase()?.removePrefix("www.")
    if (host.isNullOrBlank()) "lobste.rs" else host
  } catch (_: Exception) {
    "lobste.rs"
  }
}

internal fun formatCommentCount(count: Int): String = if (count > 99) "99+" else count.toString()

internal const val WidgetFooterItemId: Long = 4_611_686_018_427_387_904L

private const val MAX_WIDGET_POST_ITEM_ID = 4_611_686_018_427_387_903L

internal fun widgetPostItemId(shortId: String): Long {
  val digest = MessageDigest.getInstance("SHA-256").digest(shortId.toByteArray(Charsets.UTF_8))
  return ByteBuffer.wrap(digest).long and MAX_WIDGET_POST_ITEM_ID
}

internal fun postCommentsAction(
  context: Context,
  post: WidgetPostItem,
  actionsEnabled: Boolean,
): Action? {
  if (!actionsEnabled) return null
  return actionStartActivity(
    Intent(context, WidgetClickActivity::class.java).apply {
      action = WidgetClickActivity.ACTION_OPEN_COMMENTS
      putExtra(WidgetClickActivity.EXTRA_SHORT_ID, post.shortId)
    }
  )
}

internal fun postLinkAction(
  context: Context,
  post: WidgetPostItem,
  actionsEnabled: Boolean,
): Action? {
  if (!actionsEnabled) return null
  if (post.url.startsWith('/') || post.url.isEmpty()) {
    return postCommentsAction(context, post, actionsEnabled = true)
  }
  return actionStartActivity(
    Intent(context, WidgetClickActivity::class.java).apply {
      putExtra(WidgetClickActivity.EXTRA_URL, post.url)
      putExtra(WidgetClickActivity.EXTRA_SHORT_ID, post.shortId)
    }
  )
}

internal fun feedDeeplinkAction(kind: WidgetFeedKind): Action =
  actionStartActivity(
    Intent(Intent.ACTION_VIEW, "${BuildConfig.DEEPLINK_SCHEME}://${kind.deeplinkHost}".toUri())
      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  )

internal fun feedDeeplinkAction(kind: WidgetFeedKind, actionsEnabled: Boolean): Action? =
  if (actionsEnabled) feedDeeplinkAction(kind) else null

internal fun GlanceModifier.maybeClickable(action: Action?): GlanceModifier =
  if (action != null) clickable(action) else this

@Composable
@GlanceComposable
internal fun RoundedScrollingLazyColumn(
  modifier: GlanceModifier = GlanceModifier,
  horizontalAlignment: Alignment.Horizontal = Alignment.Start,
  content: LazyListScope.() -> Unit,
) {
  Box(modifier = modifier.fillMaxSize().cornerRadius(16.dp)) {
    LazyColumn(
      modifier = GlanceModifier.fillMaxSize(),
      horizontalAlignment = horizontalAlignment,
      content = content,
    )
  }
}

@Composable
@GlanceComposable
internal fun WidgetEmptyState(
  kind: WidgetFeedKind,
  context: Context,
  actionsEnabled: Boolean,
) {
  val message =
    when (kind) {
      WidgetFeedKind.Hottest -> context.getString(R.string.no_hottest_posts)
      WidgetFeedKind.Saved -> context.getString(R.string.no_saved_posts)
    }
  val iconRes =
    when (kind) {
      WidgetFeedKind.Hottest -> R.drawable.ic_claw_logo
      WidgetFeedKind.Saved -> R.drawable.ic_bookmark
    }
  val openAction = feedDeeplinkAction(kind, actionsEnabled)

  Column(
    verticalAlignment = Alignment.CenterVertically,
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = GlanceModifier.fillMaxSize(),
  ) {
    if (LocalSize.current.height >= 180.dp) {
      Image(
        provider = ImageProvider(iconRes),
        contentDescription = null,
        colorFilter = ColorFilter.tint(GlanceTheme.colors.secondary),
        modifier = GlanceModifier.size(28.dp),
      )
      Spacer(GlanceModifier.height(8.dp))
    }
    Text(
      text = message,
      style =
        TextStyle(
          fontWeight = FontWeight.Medium,
          color = GlanceTheme.colors.onSurface,
          fontSize = 15.sp,
        ),
    )
    if (openAction != null) {
      Spacer(GlanceModifier.height(10.dp))
      FilledButton(
        text = context.getString(R.string.open_in_claw),
        icon = ImageProvider(R.drawable.ic_open_in_new),
        onClick = openAction,
      )
    }
  }
}

internal fun richPreviewPosts(): PersistentList<WidgetPostItem> {
  return listOf(
      WidgetPostItem(
        shortId = "p1",
        title = "One Number I Trust: Plain-Text Accounting for a Multi-Currency Household",
        url = "https://plaintextaccounting.org/multi-currency",
        submitter = "alice",
        tags = listOf("finance", "cli").toImmutableList(),
        commentCount = 42,
        userIsAuthor = true,
      ),
      WidgetPostItem(
        shortId = "p2",
        title = "Rust 2026 roadmap and compiler parallel frontend",
        url = "https://blog.rust-lang.org/2026/roadmap",
        submitter = "kprotty",
        tags = listOf("rust", "compilers").toImmutableList(),
        commentCount = 118,
      ),
      WidgetPostItem(
        shortId = "p3",
        title = "SQLite WAL tuning tips for mobile apps",
        url = "https://sqlite.org/wal-mobile",
        submitter = "bob",
        tags = listOf("sqlite", "android").toImmutableList(),
        commentCount = 19,
      ),
      WidgetPostItem(
        shortId = "p4",
        title = "Ask Lobsters: What terminal multiplexer setup stuck with you?",
        url = "/s/p4/terminal_multiplexer",
        submitter = "carol",
        tags = listOf("ask", "unix").toImmutableList(),
        commentCount = 64,
      ),
      WidgetPostItem(
        shortId = "p5",
        title = "Writing Windows 95 software in 2026 with modern toolchains",
        url = "https://retro.dev/win95-modern",
        submitter = "dave",
        tags = listOf("retrocomputing", "c").toImmutableList(),
        commentCount = 7,
      ),
    )
    .toPersistentList()
}
