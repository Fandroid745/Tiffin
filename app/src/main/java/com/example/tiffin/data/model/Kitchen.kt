package com.example.tiffin.data.model

import kotlinx.serialization.Serializable

@Serializable
data class Kitchen(
    val id: String,
    val name: String,
    val cuisine: String,
    val pricePerTiffin: Int,
    val isVeg: Boolean,
    val rating: Double,
    val description: String,
    val weeklyMenu: WeeklyMenu
)
