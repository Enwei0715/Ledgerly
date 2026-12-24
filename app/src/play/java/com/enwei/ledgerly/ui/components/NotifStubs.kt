package com.enwei.ledgerly.ui.components

import androidx.compose.runtime.Composable
import com.enwei.ledgerly.data.AppSettings
import com.enwei.ledgerly.ui.LedgerlyUiState

// Google Play 版沒有通知讀取與解除通知隱藏：只留共用程式需要的空殼，實作在 src/github。

val needsUnhide: Boolean get() = false

@Composable
fun UnhideNotificationsSheet(@Suppress("UNUSED_PARAMETER") onDismiss: () -> Unit) = Unit

@Composable
fun unhidePrompt(settings: AppSettings, canShow: Boolean, onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit): Boolean = false

@Composable
fun NotifManageSheet(state: LedgerlyUiState, onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit, onDismiss: () -> Unit) = Unit
