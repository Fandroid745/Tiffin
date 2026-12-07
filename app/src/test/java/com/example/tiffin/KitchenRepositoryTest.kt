package com.example.tiffin

import com.example.tiffin.data.repository.KitchenRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class KitchenRepositoryTest {

    private lateinit var repository: KitchenRepository

    @Before
    fun setUp() {
        repository = KitchenRepository()
    }

    @Test
    fun parseKitchensJson_validJson_returnsKitchensList() {
        val jsonString = """
            [
              {
                "id": "k1",
                "name": "Maa Ki Rasoi",
                "cuisine": "North Indian",
                "pricePerTiffin": 120,
                "isVeg": true,
                "rating": 4.8,
                "description": "Delicious thali",
                "weeklyMenu": {
                  "monday": "Paneer",
                  "tuesday": "Aloo",
                  "wednesday": "Rajma",
                  "thursday": "Dal",
                  "friday": "Kadhi",
                  "saturday": "Chole",
                  "sunday": "Shahi Paneer"
                }
              }
            ]
        """.trimIndent()

        val result = repository.parseKitchensJson(jsonString)

        assertTrue(result.isSuccess)
        val kitchens = result.getOrNull()
        assertEquals(1, kitchens?.size)
        assertEquals("k1", kitchens?.first()?.id)
        assertEquals("Maa Ki Rasoi", kitchens?.first()?.name)
        assertEquals(120, kitchens?.first()?.pricePerTiffin)
        assertTrue(kitchens?.first()?.isVeg == true)
        assertEquals("Paneer", kitchens?.first()?.weeklyMenu?.monday)
    }

    @Test
    fun parseKitchensJson_emptyList_returnsEmptyList() {
        val jsonString = "[]"
        val result = repository.parseKitchensJson(jsonString)

        assertTrue(result.isSuccess)
        val kitchens = result.getOrNull()
        assertEquals(0, kitchens?.size)
    }

    @Test
    fun parseKitchensJson_malformedJson_returnsFailure() {
        val jsonString = "{ invalid json }"
        val result = repository.parseKitchensJson(jsonString)

        assertTrue(result.isFailure)
    }
}
