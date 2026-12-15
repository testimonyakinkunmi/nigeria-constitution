package com.example.navigation

import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data class BrowseChapterRoute(val chapter: String)

@Serializable
data class ReaderRoute(val sectionNumber: String)

@Serializable
data object RightsRoute

@Serializable
data object SearchRoute

@Serializable
data object SavedRoute

@Serializable
data object TimelineRoute

@Serializable
data object SettingsRoute

@Serializable
data object AboutRoute
