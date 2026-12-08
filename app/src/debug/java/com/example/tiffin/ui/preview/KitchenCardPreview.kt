package com.example.tiffin.ui.preview

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.tiffin.R
import com.example.tiffin.data.model.Kitchen
import com.example.tiffin.data.model.WeeklyMenu
import com.example.tiffin.ui.components.KitchenCard
import com.example.tiffin.ui.theme.TiffinTheme

private val sampleKitchen = Kitchen(
    id = "k1",
    name = "Maa Ki Rasoi",
    cuisine = "North Indian",
    pricePerTiffin = 120,
    isVeg = true,
    rating = 4.8,
    description = "Authentic home-cooked North Indian thali with ghee roti, dal tadka, and seasonal veggies.",
    weeklyMenu = WeeklyMenu(
        monday = "Paneer Butter Masala",
        tuesday = "Aloo Gobi",
        wednesday = "Rajma Masala",
        thursday = "Mix Veg Curry",
        friday = "Kadhi Pakoda",
        saturday = "Chole Masala",
        sunday = "Shahi Paneer"
    )
)

@Preview(showBackground = true, widthDp = 393, heightDp = 520)
@Composable
private fun KitchenCardLightPreview() {
    TiffinTheme(darkTheme = false) {
        KitchenCard(
            kitchen = sampleKitchen,
            onClick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(showBackground = true, widthDp = 393, heightDp = 520)
@Composable
private fun KitchenCardDarkPreview() {
    TiffinTheme(darkTheme = true) {
        KitchenCard(
            kitchen = sampleKitchen,
            onClick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(widthDp = 108, heightDp = 108)
@Composable
private fun LauncherIconPreview() {
    Box(modifier = Modifier.size(108.dp)) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_background),
            contentDescription = null,
            modifier = Modifier.fillMaxSize()
        )
        Image(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier.fillMaxSize()
        )
    }
}
