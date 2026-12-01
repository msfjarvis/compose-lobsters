/*
 * Copyright © Harsh Shandilya.
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package dev.msfjarvis.claw.android.ui.navigation

import android.os.Parcelable
import androidx.navigation3.runtime.NavKey
import dev.msfjarvis.claw.navigation.api.BackPaneDestination
import dev.msfjarvis.claw.navigation.api.DetailPaneDestination
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable

@Parcelize
@Serializable
data object Settings : NavKey, Parcelable, DetailPaneDestination, BackPaneDestination
