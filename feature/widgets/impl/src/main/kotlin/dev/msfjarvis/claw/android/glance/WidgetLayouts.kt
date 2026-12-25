/*
 * Copyright © Harsh Shandilya.
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package dev.msfjarvis.claw.android.glance

import android.annotation.SuppressLint
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ButtonDefaults
import androidx.glance.ColorFilter
import androidx.glance.GlanceComposable
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.appwidget.components.CircleIconButton
import androidx.glance.appwidget.components.FilledButton
import androidx.glance.appwidget.components.Scaffold
import androidx.glance.appwidget.components.TitleBar
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.lazy.itemsIndexed
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import dev.msfjarvis.claw.feature.widgets.impl.R
import kotlinx.collections.immutable.ImmutableList

/**
 * Material 3 Hero Spotlight layout used by [HottestPostsWidget].
 *
 * Elevates the #1 post into an expressive [GlanceTheme.colors.primaryContainer] spotlight card with
 * tag chips, bold headline, submitter/domain byline, and a [GlanceTheme.colors.primary] comment
 * pill, followed by compact scannable [GlanceTheme.colors.surface] rows for remaining stories.
 */
@SuppressLint("ArgInFormattedQuantityStringRes")
@Composable
@GlanceComposable
internal fun HottestPostsHeroSpotlightContent(
  title: String,
  posts: ImmutableList<WidgetPostItem>,
  modifier: GlanceModifier = GlanceModifier,
  actionsEnabled: Boolean = true,
  showFooterAction: Boolean = true,
  refreshAction: Action? = null,
) {
  val context = LocalContext.current
  val size = LocalSize.current
  val isCompactWidth = size.width < 240.dp
  val showTitleBar = size.height >= 160.dp
  val openFeedAction = feedDeeplinkAction(WidgetFeedKind.Hottest, actionsEnabled)

  Scaffold(
    modifier = modifier.padding(top = if (showTitleBar) 0.dp else 12.dp, bottom = 12.dp),
    backgroundColor = GlanceTheme.colors.widgetBackground,
    horizontalPadding = 12.dp,
    titleBar =
      if (showTitleBar) {
        {
          TitleBar(
            startIcon = ImageProvider(R.drawable.ic_claw_logo),
            title = if (isCompactWidth) "" else title,
            iconColor = GlanceTheme.colors.primary,
            textColor = GlanceTheme.colors.onSurface,
            modifier = GlanceModifier.maybeClickable(openFeedAction),
            actions = {
              val action = if (actionsEnabled) refreshAction ?: openFeedAction else null
              CircleIconButton(
                imageProvider = ImageProvider(R.drawable.ic_refresh),
                contentDescription = context.getString(R.string.refresh_widget),
                contentColor = GlanceTheme.colors.primary,
                backgroundColor = null,
                enabled = action != null,
                onClick = action ?: feedDeeplinkAction(WidgetFeedKind.Hottest),
              )
            },
          )
        }
      } else {
        null
      },
  ) {
    if (posts.isEmpty()) {
      WidgetEmptyState(
        kind = WidgetFeedKind.Hottest,
        context = context,
        actionsEnabled = actionsEnabled,
      )
    } else {
      RoundedScrollingLazyColumn {
        itemsIndexed(posts, itemId = { _, post -> widgetPostItemId(post.shortId) }) { index, post ->
          Column(GlanceModifier.fillMaxWidth()) {
            if (index == 0) {
              HeroPostCard(post = post, actionsEnabled = actionsEnabled)
              Spacer(GlanceModifier.height(8.dp))
            } else {
              CompactSecondaryPostRow(post = post, actionsEnabled = actionsEnabled)
              Spacer(GlanceModifier.height(5.dp))
            }
          }
        }
        if (showFooterAction && openFeedAction != null) {
          item(itemId = WidgetFooterItemId) {
            Box(
              contentAlignment = Alignment.Center,
              modifier = GlanceModifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp),
            ) {
              FilledButton(
                text = context.getString(R.string.see_more_posts),
                icon = ImageProvider(R.drawable.ic_open_in_new),
                colors =
                  ButtonDefaults.buttonColors(
                    backgroundColor = GlanceTheme.colors.secondaryContainer,
                    contentColor = GlanceTheme.colors.onSecondaryContainer,
                  ),
                onClick = openFeedAction,
              )
            }
          }
        }
      }
    }
  }
}

/**
 * Material 3 Tonal Cards layout used by [SavedPostsWidget].
 *
 * Uses Glance's Material 3 [Scaffold], [TitleBar] with Claw's brand mark and refresh action, and
 * [RoundedScrollingLazyColumn] containing surface-elevated rounded cards with a tag chip, domain
 * subtitle, and a tonal comment-count pill.
 */
@SuppressLint("ArgInFormattedQuantityStringRes")
@Composable
@GlanceComposable
internal fun SavedPostsTonalCardsContent(
  title: String,
  posts: ImmutableList<WidgetPostItem>,
  modifier: GlanceModifier = GlanceModifier,
  actionsEnabled: Boolean = true,
  showFooterAction: Boolean = true,
  refreshAction: Action? = null,
) {
  val context = LocalContext.current
  val size = LocalSize.current
  val isCompactWidth = size.width < 240.dp
  val showTitleBar = size.height >= 160.dp
  val openFeedAction = feedDeeplinkAction(WidgetFeedKind.Saved, actionsEnabled)

  Scaffold(
    modifier = modifier.padding(top = if (showTitleBar) 0.dp else 12.dp, bottom = 12.dp),
    backgroundColor = GlanceTheme.colors.widgetBackground,
    horizontalPadding = 12.dp,
    titleBar =
      if (showTitleBar) {
        {
          TitleBar(
            startIcon = ImageProvider(R.drawable.ic_claw_logo),
            title = if (isCompactWidth) "" else title,
            iconColor = GlanceTheme.colors.primary,
            textColor = GlanceTheme.colors.onSurface,
            modifier = GlanceModifier.maybeClickable(openFeedAction),
            actions = {
              val action = if (actionsEnabled) refreshAction ?: openFeedAction else null
              CircleIconButton(
                imageProvider = ImageProvider(R.drawable.ic_refresh),
                contentDescription = context.getString(R.string.refresh_widget),
                contentColor = GlanceTheme.colors.onSurfaceVariant,
                backgroundColor = null,
                enabled = action != null,
                onClick = action ?: feedDeeplinkAction(WidgetFeedKind.Saved),
              )
            },
          )
        }
      } else {
        null
      },
  ) {
    if (posts.isEmpty()) {
      WidgetEmptyState(
        kind = WidgetFeedKind.Saved,
        context = context,
        actionsEnabled = actionsEnabled,
      )
    } else {
      RoundedScrollingLazyColumn {
        items(posts, itemId = { post -> widgetPostItemId(post.shortId) }) { post ->
          Column(GlanceModifier.fillMaxWidth()) {
            TonalCardPostRow(
              post = post,
              isCompactWidth = isCompactWidth,
              actionsEnabled = actionsEnabled,
            )
            Spacer(GlanceModifier.height(6.dp))
          }
        }
        if (showFooterAction && openFeedAction != null) {
          item(itemId = WidgetFooterItemId) {
            Box(
              contentAlignment = Alignment.Center,
              modifier = GlanceModifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp),
            ) {
              FilledButton(
                text = context.getString(R.string.see_more_posts),
                icon = ImageProvider(R.drawable.ic_open_in_new),
                onClick = openFeedAction,
              )
            }
          }
        }
      }
    }
  }
}

@SuppressLint("ArgInFormattedQuantityStringRes")
@Composable
@GlanceComposable
private fun HeroPostCard(
  post: WidgetPostItem,
  actionsEnabled: Boolean,
) {
  val context = LocalContext.current
  val postAction = postLinkAction(context, post, actionsEnabled)
  val commentsAction = postCommentsAction(context, post, actionsEnabled)
  val domain = post.domain
  val bylinePrefix = if (post.userIsAuthor) "by" else "via"

  Column(
    modifier =
      GlanceModifier.fillMaxWidth()
        .cornerRadius(20.dp)
        .background(GlanceTheme.colors.primaryContainer)
        .padding(14.dp)
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = GlanceModifier.fillMaxWidth(),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = GlanceModifier.defaultWeight(),
      ) {
        post.tags.take(2).forEachIndexed { idx, tag ->
          if (idx > 0) Spacer(GlanceModifier.width(4.dp))
          Box(
            modifier =
              GlanceModifier.cornerRadius(8.dp)
                .background(GlanceTheme.colors.surface)
                .padding(horizontal = 7.dp, vertical = 2.dp)
          ) {
            Text(
              text = tag,
              maxLines = 1,
              style =
                TextStyle(
                  color = GlanceTheme.colors.onSurface,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Medium,
                ),
            )
          }
        }
      }
      Spacer(GlanceModifier.width(8.dp))
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
          GlanceModifier.cornerRadius(12.dp)
            .background(GlanceTheme.colors.primary)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .maybeClickable(commentsAction),
      ) {
        Image(
          provider = ImageProvider(R.drawable.ic_comment),
          contentDescription =
            context.resources.getQuantityString(
              R.plurals.comments,
              post.commentCount,
              post.commentCount,
            ),
          colorFilter = ColorFilter.tint(GlanceTheme.colors.onPrimary),
          modifier = GlanceModifier.size(13.dp),
        )
        Spacer(GlanceModifier.width(4.dp))
        Text(
          text = post.formattedComments,
          maxLines = 1,
          style =
            TextStyle(
              color = GlanceTheme.colors.onPrimary,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
            ),
        )
      }
    }

    Spacer(GlanceModifier.height(8.dp))

    Column(modifier = GlanceModifier.fillMaxWidth().maybeClickable(postAction)) {
      Text(
        text = post.title,
        maxLines = 2,
        style =
          TextStyle(
            color = GlanceTheme.colors.onPrimaryContainer,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
          ),
      )
      Spacer(GlanceModifier.height(4.dp))
      Text(
        text = "$bylinePrefix ${post.submitter} · $domain",
        maxLines = 1,
        style =
          TextStyle(
            color = GlanceTheme.colors.onPrimaryContainer,
            fontSize = 11.sp,
          ),
      )
    }
  }
}

@SuppressLint("ArgInFormattedQuantityStringRes")
@Composable
@GlanceComposable
private fun CompactSecondaryPostRow(
  post: WidgetPostItem,
  actionsEnabled: Boolean,
) {
  val context = LocalContext.current
  val postAction = postLinkAction(context, post, actionsEnabled)
  val commentsAction = postCommentsAction(context, post, actionsEnabled)
  val domain = post.domain
  val tag = post.tags.firstOrNull()

  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier =
      GlanceModifier.fillMaxWidth()
        .cornerRadius(14.dp)
        .background(GlanceTheme.colors.surface)
        .padding(horizontal = 12.dp, vertical = 9.dp),
  ) {
    Column(modifier = GlanceModifier.defaultWeight().maybeClickable(postAction)) {
      Text(
        text = post.title,
        maxLines = 1,
        style =
          TextStyle(
            color = GlanceTheme.colors.onSurface,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
          ),
      )
      Spacer(GlanceModifier.height(2.dp))
      Text(
        text = if (tag != null) "$domain · #$tag" else domain,
        maxLines = 1,
        style =
          TextStyle(
            color = GlanceTheme.colors.onSurfaceVariant,
            fontSize = 11.sp,
          ),
      )
    }
    Spacer(GlanceModifier.width(8.dp))
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier =
        GlanceModifier.cornerRadius(10.dp)
          .background(GlanceTheme.colors.surfaceVariant)
          .padding(horizontal = 7.dp, vertical = 5.dp)
          .maybeClickable(commentsAction),
    ) {
      Image(
        provider = ImageProvider(R.drawable.ic_comment),
        contentDescription =
          context.resources.getQuantityString(
            R.plurals.comments,
            post.commentCount,
            post.commentCount,
          ),
        colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurfaceVariant),
        modifier = GlanceModifier.size(12.dp),
      )
      Spacer(GlanceModifier.width(3.dp))
      Text(
        text = post.formattedComments,
        maxLines = 1,
        style =
          TextStyle(
            color = GlanceTheme.colors.onSurfaceVariant,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
          ),
      )
    }
  }
}

@SuppressLint("ArgInFormattedQuantityStringRes")
@Composable
@GlanceComposable
private fun TonalCardPostRow(
  post: WidgetPostItem,
  isCompactWidth: Boolean,
  actionsEnabled: Boolean,
) {
  val context = LocalContext.current
  val postAction = postLinkAction(context, post, actionsEnabled)
  val commentsAction = postCommentsAction(context, post, actionsEnabled)
  val domain = post.domain
  val primaryTag = post.tags.firstOrNull()

  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier =
      GlanceModifier.fillMaxWidth()
        .cornerRadius(16.dp)
        .background(GlanceTheme.colors.surface)
        .padding(horizontal = 12.dp, vertical = 10.dp),
  ) {
    Column(modifier = GlanceModifier.defaultWeight().maybeClickable(postAction)) {
      Text(
        text = post.title,
        maxLines = 2,
        style =
          TextStyle(
            color = GlanceTheme.colors.onSurface,
            fontSize = if (isCompactWidth) 13.sp else 14.sp,
            fontWeight = FontWeight.Medium,
          ),
      )
      Spacer(GlanceModifier.height(5.dp))
      Row(verticalAlignment = Alignment.CenterVertically) {
        if (primaryTag != null) {
          Box(
            modifier =
              GlanceModifier.cornerRadius(8.dp)
                .background(GlanceTheme.colors.tertiaryContainer)
                .padding(horizontal = 6.dp, vertical = 2.dp)
          ) {
            Text(
              text = primaryTag,
              maxLines = 1,
              style =
                TextStyle(
                  color = GlanceTheme.colors.onTertiaryContainer,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Medium,
                ),
            )
          }
          Spacer(GlanceModifier.width(6.dp))
        }
        Text(
          text = domain,
          maxLines = 1,
          style =
            TextStyle(
              color = GlanceTheme.colors.onSurfaceVariant,
              fontSize = 11.sp,
            ),
        )
      }
    }
    Spacer(GlanceModifier.width(10.dp))
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier =
        GlanceModifier.cornerRadius(12.dp)
          .background(GlanceTheme.colors.secondaryContainer)
          .padding(horizontal = 8.dp, vertical = 6.dp)
          .maybeClickable(commentsAction),
    ) {
      Image(
        provider = ImageProvider(R.drawable.ic_comment),
        contentDescription =
          context.resources.getQuantityString(
            R.plurals.comments,
            post.commentCount,
            post.commentCount,
          ),
        colorFilter = ColorFilter.tint(GlanceTheme.colors.onSecondaryContainer),
        modifier = GlanceModifier.size(14.dp),
      )
      Spacer(GlanceModifier.width(4.dp))
      Text(
        text = post.formattedComments,
        maxLines = 1,
        style =
          TextStyle(
            color = GlanceTheme.colors.onSecondaryContainer,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
          ),
      )
    }
  }
}
