/*
 * Copyright © Harsh Shandilya.
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package dev.msfjarvis.claw.android.glance

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback

/** Zero-argument [ActionCallback] to refresh a [HottestPostsWidget] instance in place. */
class RefreshHottestPostsAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    HottestPostsWidget().update(context, glanceId)
  }
}

/** Zero-argument [ActionCallback] to refresh a [SavedPostsWidget] instance in place. */
class RefreshSavedPostsAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    SavedPostsWidget().update(context, glanceId)
  }
}
