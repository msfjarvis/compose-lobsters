/*
 * Copyright © Harsh Shandilya.
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package dev.msfjarvis.claw.common.comments

import dev.msfjarvis.claw.model.Comment
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

internal class CommentsHandler {

  private data class CommentTreeEntry(
    val comment: Comment,
    val isPostAuthor: Boolean,
    val indentLevel: Int,
    val parentIndex: Int,
    val descendantCount: Int,
  ) {
    fun matches(node: CommentNode, isExpanded: Boolean, isUnread: Boolean): Boolean =
      node.comment == comment &&
        node.isPostAuthor == isPostAuthor &&
        node.indentLevel == indentLevel &&
        node.descendantCount == descendantCount &&
        node.isExpanded == isExpanded &&
        node.isUnread == isUnread
  }

  // Store the tree in traversal order so collapsed subtrees can be skipped by descendant count.
  private var entries = emptyList<CommentTreeEntry>()
  // Cheaply check a comment's existence without walking the whole comment tree.
  private var entryIndexById = emptyMap<String, Int>()
  // Track expansion state separately from the comment node so the UI model isn't rebuilt.
  private val expandedById = mutableMapOf<String, Boolean>()
  // Same for unread state.
  private val unreadById = mutableMapOf<String, Boolean>()
  // Reuse unchanged nodes to avoid allocations and help Compose skip work.
  private val nodeCache = mutableMapOf<String, CommentNode>()

  val listItems: StateFlow<List<CommentNode>>
    field = MutableStateFlow(emptyList())

  private fun updateVisibleNodes() {
    val visible = mutableListOf<CommentNode>()
    var index = 0
    while (index < entries.size) {
      val entry = entries[index]
      val id = entry.comment.shortId
      val isExpanded = expandedById[id] ?: true
      val isUnread = unreadById[id] ?: false
      val cached = nodeCache[id]
      if (cached != null && entry.matches(cached, isExpanded, isUnread)) {
        visible += cached
      } else {
        val projected =
          CommentNode(
            comment = entry.comment,
            isPostAuthor = entry.isPostAuthor,
            isUnread = isUnread,
            indentLevel = entry.indentLevel,
            isExpanded = isExpanded,
            descendantCount = entry.descendantCount,
          )
        nodeCache[id] = projected
        visible += projected
      }
      // Each comment is immediately followed by all of its descendants.
      index += if (isExpanded) 1 else 1 + entry.descendantCount
    }

    listItems.value = visible
  }

  private fun isUnread(commentId: String, seenCommentsState: SeenCommentsState) =
    when (seenCommentsState) {
      SeenCommentsState.Loading -> false
      SeenCommentsState.NoBaseline -> false
      is SeenCommentsState.BaselineLoaded -> commentId !in seenCommentsState.seenCommentIds
    }

  fun createListNode(
    comments: List<Comment>,
    seenCommentsState: SeenCommentsState,
    isPostAuthor: (Comment) -> Boolean,
  ) {
    val newEntries = mutableListOf<CommentTreeEntry>()

    // Comments are ordered, the parent is always first and all following comments are
    // either its children or parents themselves.
    comments.forEach { comment ->
      // Short circuit: first comment cannot be a reply.
      if (comment.parentComment != null && newEntries.isEmpty()) return@forEach
      var parentIndex = -1
      if (comment.parentComment != null) {
        // Walk the latest comment's ancestor chain to find a parent in the current thread.
        var candidate = newEntries.lastIndex
        while (candidate >= 0 && newEntries[candidate].parentIndex != -1) {
          if (newEntries[candidate].comment.shortId == comment.parentComment) break
          candidate = newEntries[candidate].parentIndex
        }
        parentIndex =
          if (candidate >= 0 && newEntries[candidate].comment.shortId == comment.parentComment) {
            candidate
          } else {
            // Existing responses attach comments with missing/out-of-path parents below the latest
            // thread's deepest trailing descendant. Keep that ordering and depth behavior.
            newEntries.lastIndex
          }
      }
      val indentLevel = if (parentIndex == -1) 1 else newEntries[parentIndex].indentLevel + 1
      newEntries +=
        CommentTreeEntry(
          comment = comment,
          isPostAuthor = isPostAuthor(comment),
          indentLevel = indentLevel,
          parentIndex = parentIndex,
          descendantCount = 0,
        )
      // All comments are expanded by default
      expandedById.putIfAbsent(comment.shortId, true)
      unreadById[comment.shortId] = isUnread(comment.shortId, seenCommentsState)
    }

    // Walk the newly added comments in reverse so that children are processed before parents, and
    // parents can get the full descendant count cheaply.
    val descendantCounts = IntArray(newEntries.size)
    newEntries.indices.reversed().forEach { index ->
      val parentIndex = newEntries[index].parentIndex
      if (parentIndex != -1) descendantCounts[parentIndex] += descendantCounts[index] + 1
    }
    entries = newEntries.mapIndexed { index, entry ->
      entry.copy(descendantCount = descendantCounts[index])
    }
    entryIndexById = entries.mapIndexed { index, entry -> entry.comment.shortId to index }.toMap()
    // Retain state and cached nodes only for comments still present in the discussion.
    expandedById.keys.retainAll(entryIndexById.keys)
    unreadById.keys.retainAll(expandedById.keys)
    nodeCache.keys.retainAll(expandedById.keys)
    updateVisibleNodes()
  }

  fun updateListNode(shortId: String, isExpanded: Boolean) {
    if (shortId !in entryIndexById || expandedById[shortId] == isExpanded) return
    expandedById[shortId] = isExpanded
    updateVisibleNodes()
  }

  fun updateUnreadStatus(seenCommentsState: SeenCommentsState) {
    if (seenCommentsState == SeenCommentsState.Loading) return
    entries.forEach { entry ->
      unreadById[entry.comment.shortId] = isUnread(entry.comment.shortId, seenCommentsState)
    }
    updateVisibleNodes()
  }
}
