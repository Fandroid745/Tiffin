package com.example.tiffin.data.model

import kotlinx.serialization.Serializable

@Serializable
data class WeeklyMenu(
    val monday: String,
    val tuesday: String,
    val wednesday: String,
    val thursday: String,
    val friday: String,
    val saturday: String,
    val sunday: String
)
