/*
 * Copyright © Harsh Shandilya.
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package dev.msfjarvis.claw.common.comments

import dev.msfjarvis.claw.model.Comment

/** A projected discussion row; its count and topology are precomputed by [CommentsHandler]. */
internal data class CommentNode(
  val comment: Comment,
  val isPostAuthor: Boolean,
  val isUnread: Boolean = false,
  val indentLevel: Int,
  val isExpanded: Boolean = true,
  val descendantCount: Int = 0,
)
