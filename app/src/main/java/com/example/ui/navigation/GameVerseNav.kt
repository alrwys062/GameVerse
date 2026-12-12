package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data class PlayerLaunchArgs(
    val itemId: String,
    val itemType: String, // "SITE" or "OFFLINE"
    val title: String,
    val subtitle: String,
    val url: String,
    val requiresPcControls: Boolean = false
)
