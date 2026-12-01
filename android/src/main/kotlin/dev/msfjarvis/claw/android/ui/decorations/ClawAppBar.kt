/*
 * Copyright © Harsh Shandilya.
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package dev.msfjarvis.claw.android.ui.decorations

import android.app.Activity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AppBarWithSearch
import androidx.compose.material3.ExpandedDockedSearchBar
import androidx.compose.material3.ExpandedFullScreenContainedSearchBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import dev.msfjarvis.claw.android.R
import dev.msfjarvis.claw.android.ui.navigation.Settings
import dev.msfjarvis.claw.common.theme.LobstersTheme
import dev.msfjarvis.claw.common.ui.preview.DevicePreviews
import dev.msfjarvis.claw.common.ui.preview.ThemePreviews

sealed interface ClawTopBarMode {
  data object Browsing : ClawTopBarMode

  class Searching(
    val query: String,
    val requestFocus: Boolean = true,
  ) : ClawTopBarMode
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClawAppBar(
  activity: Activity?,
  isTopLevelVisible: Boolean,
  mode: ClawTopBarMode,
  navigateTo: (NavKey) -> Unit,
  popBackStack: () -> NavKey?,
  onStartSearch: () -> Unit,
  onDismissSearch: () -> Unit,
  onQueryChange: (String) -> Unit,
  onSearch: (String) -> Unit,
  modifier: Modifier = Modifier,
  useDockedSearch: Boolean = false,
  onBackPane: (() -> Unit)? = null,
  onNavigateBack: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  when {
    !isTopLevelVisible -> {
      TopAppBar(
        modifier = modifier.shadow(8.dp),
        navigationIcon = {
          IconButton(
            onClick = {
              if (onNavigateBack != null) onNavigateBack()
              else if (popBackStack() == null) activity?.finish()
            }
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = stringResource(R.string.go_back_to_previous_screen),
            )
          }
        },
        title = {},
      )
    }
    mode is ClawTopBarMode.Searching -> {
      val textFieldState = rememberTextFieldState(initialText = mode.query)
      LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }.collect(onQueryChange)
      }
      val searchBarState = rememberSearchBarState()
      val appBarWithSearchColors =
        SearchBarDefaults.appBarWithSearchColors(
          searchBarColors = SearchBarDefaults.containedColors(state = searchBarState)
        )

      val inputField =
        @Composable {
          SearchBarDefaults.InputField(
            textFieldState = textFieldState,
            searchBarState = searchBarState,
            onSearch = onSearch,
            colors = appBarWithSearchColors.searchBarColors.inputFieldColors,
            leadingIcon = {
              Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
              )
            },
            trailingIcon = {
              IconButton(
                onClick = {
                  if (textFieldState.text.isNotEmpty()) {
                    textFieldState.clearText()
                  } else {
                    onDismissSearch()
                  }
                }
              ) {
                Icon(
                  imageVector = Icons.Filled.Close,
                  contentDescription = stringResource(R.string.close_search),
                )
              }
            },
          )
        }

      Box(modifier = modifier) {
        AppBarWithSearch(
          state = searchBarState,
          colors = appBarWithSearchColors,
          inputField = inputField,
        )
        if (useDockedSearch) {
          ExpandedDockedSearchBar(
            state = searchBarState,
            inputField = inputField,
            colors = appBarWithSearchColors.searchBarColors,
            modifier = Modifier.widthIn(max = 720.dp).heightIn(max = 600.dp),
            content = content,
          )
        } else {
          ExpandedFullScreenContainedSearchBar(
            state = searchBarState,
            inputField = inputField,
            colors = appBarWithSearchColors.searchBarColors,
            content = content,
          )
        }
        LaunchedEffect(searchBarState, useDockedSearch) {
          if (useDockedSearch) {
            var expanded = false
            snapshotFlow { searchBarState.targetValue }
              .collect { value ->
                if (value == SearchBarValue.Expanded) expanded = true
                else if (expanded) onDismissSearch()
              }
          }
        }
        LaunchedEffect(searchBarState, mode.requestFocus) {
          if (mode.requestFocus) {
            searchBarState.animateToExpanded()
          }
        }
      }
    }
    else -> {
      TopAppBar(
        modifier = modifier.shadow(8.dp),
        navigationIcon = {
          if (onBackPane != null) {
            IconButton(onClick = onBackPane) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.go_back_to_previous_screen),
              )
            }
          } else {
            Icon(
              painter = painterResource(id = R.drawable.ic_launcher_foreground),
              contentDescription = stringResource(R.string.the_app_icon_for_claw),
              modifier = Modifier.size(48.dp),
            )
          }
        },
        title = {
          Text(text = stringResource(R.string.app_name), fontWeight = FontWeight.Bold)
        },
        actions = {
          IconButton(onClick = onStartSearch) {
            Icon(
              imageVector = Icons.Filled.Search,
              contentDescription = stringResource(R.string.search_posts),
            )
          }
          IconButton(onClick = { navigateTo(Settings) }) {
            Icon(
              imageVector = Icons.Filled.Tune,
              contentDescription = stringResource(R.string.settings),
            )
          }
        },
      )
    }
  }
}

@Composable
@NonRestartableComposable
private fun FakeSearchResults() {
  Text(text = "Fake result content")
}

@ThemePreviews
@DevicePreviews
@Composable
private fun ClawAppBarBrowsingPreview() {
  LobstersTheme {
    ClawAppBar(
      activity = null,
      isTopLevelVisible = true,
      mode = ClawTopBarMode.Browsing,
      navigateTo = {},
      popBackStack = { null },
      onStartSearch = {},
      onDismissSearch = {},
      onQueryChange = {},
      onSearch = {},
      content = { FakeSearchResults() },
    )
  }
}

@ThemePreviews
@DevicePreviews
@Composable
private fun ClawAppBarSearchingPreview() {
  LobstersTheme {
    ClawAppBar(
      activity = null,
      isTopLevelVisible = true,
      mode = ClawTopBarMode.Searching(query = "compose", requestFocus = false),
      navigateTo = {},
      popBackStack = { null },
      onStartSearch = {},
      onDismissSearch = {},
      onQueryChange = {},
      onSearch = {},
      content = { FakeSearchResults() },
    )
  }
}
