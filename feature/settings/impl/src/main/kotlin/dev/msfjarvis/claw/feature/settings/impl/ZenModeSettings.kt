/*
 * Copyright © Harsh Shandilya.
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package dev.msfjarvis.claw.feature.settings.impl

import android.content.Context
import androidx.core.content.edit
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

interface ZenModeSettings {
  val enabled: StateFlow<Boolean>

  fun setEnabled(enabled: Boolean)
}

@Inject
@ContributesBinding(AppScope::class, binding = binding<ZenModeSettings>())
@SingleIn(AppScope::class)
class SharedPreferencesZenModeSettings(context: Context) : ZenModeSettings {
  private val preferences = context.getSharedPreferences("zen_mode", Context.MODE_PRIVATE)
  private val state = MutableStateFlow(preferences.getBoolean("enabled", false))

  override val enabled: StateFlow<Boolean> = state

  override fun setEnabled(enabled: Boolean) {
    preferences.edit { putBoolean("enabled", enabled) }
    state.value = enabled
  }
}
