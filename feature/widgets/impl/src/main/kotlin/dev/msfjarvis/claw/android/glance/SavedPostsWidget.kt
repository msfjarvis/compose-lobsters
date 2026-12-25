/*
 * Copyright © Harsh Shandilya.
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package dev.msfjarvis.claw.android.glance

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceComposable
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.preview.ExperimentalGlancePreviewApi
import androidx.glance.preview.Preview
import dev.msfjarvis.claw.feature.widgets.impl.R
import dev.msfjarvis.claw.feature.widgets.impl.widgetDependencies
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

class SavedPostsWidget : GlanceAppWidget() {

  override val sizeMode: SizeMode = SizeMode.Exact

  override val previewSizeMode =
    SizeMode.Responsive(setOf(DpSize(256.dp, 185.dp), DpSize(360.dp, 340.dp)))

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val dependencies = widgetDependencies(context)
    val posts = dependencies.savedPostsRepository.getRecentPosts(50)
    val widgetItems = posts.map { it.toWidgetPostItem() }.toImmutableList()
    provideContent { LobstersGlanceTheme { Content(widgetItems) } }
  }

  override suspend fun providePreview(context: Context, widgetCategory: Int) {
    val previewItems = generatedWidgetPreviewPosts().map { it.toWidgetPostItem() }.toImmutableList()
    provideContent { LobstersGlanceTheme { PreviewContent(previewItems) } }
  }

  @SuppressLint("ComposeUnstableReceiver")
  @Composable
  @NonRestartableComposable
  private fun Content(
    posts: ImmutableList<WidgetPostItem>,
    modifier: GlanceModifier = GlanceModifier,
    actionsEnabled: Boolean = true,
    showFooterAction: Boolean = true,
  ) {
    val context = LocalContext.current
    SavedPostsTonalCardsContent(
      title = context.getString(R.string.saved_posts),
      posts = posts,
      modifier = modifier,
      actionsEnabled = actionsEnabled,
      showFooterAction = showFooterAction,
      refreshAction = if (actionsEnabled) actionRunCallback<RefreshSavedPostsAction>() else null,
    )
  }

  @SuppressLint("ComposeUnstableReceiver")
  @Composable
  @NonRestartableComposable
  private fun PreviewContent(
    posts: ImmutableList<WidgetPostItem>,
    modifier: GlanceModifier = GlanceModifier,
  ) {
    Content(
      posts = posts,
      modifier = modifier,
      actionsEnabled = false,
      showFooterAction = false,
    )
  }

  @SuppressLint("ComposeUnstableReceiver")
  @OptIn(ExperimentalGlancePreviewApi::class)
  @Preview(widthDp = 360, heightDp = 340)
  @Preview(widthDp = 360, heightDp = 224)
  @GlanceComposable
  @Composable
  private fun Preview() {
    LobstersGlanceTheme {
      SavedPostsTonalCardsContent(
        title = "Saved posts",
        posts = richPreviewPosts(),
        actionsEnabled = false,
        showFooterAction = false,
      )
    }
  }
}
