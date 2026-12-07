package com.example.tiffin.data.repository

import android.content.Context
import com.example.tiffin.data.model.Kitchen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class KitchenRepository(
    private val context: Context? = null,
    private val json: Json = Json { ignoreUnknownKeys = true }
) {

    suspend fun getKitchens(): Result<List<Kitchen>> = withContext(Dispatchers.IO) {
        if (context == null) {
            return@withContext Result.failure(IllegalStateException("Context is null"))
        }
        try {
            val jsonString = context.assets.open("kitchens.json").bufferedReader().use { it.readText() }
            parseKitchensJson(jsonString)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun parseKitchensJson(jsonString: String): Result<List<Kitchen>> {
        return try {
            val kitchens = json.decodeFromString<List<Kitchen>>(jsonString)
            Result.success(kitchens)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
