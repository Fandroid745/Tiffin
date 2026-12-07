package com.example.tiffin.ui.components

import androidx.annotation.DrawableRes
import com.example.tiffin.R
import com.example.tiffin.data.model.Kitchen

/**
 * Bundled photo for each kitchen, keyed by the stable catalog id.
 * The drawable file names mirror the kitchen names.
 */
@DrawableRes
fun Kitchen.imageRes(): Int? = when (id) {
    "k1" -> R.drawable.maa_ki_rasoi
    "k2" -> R.drawable.shree_gujarati_thaili
    "k3" -> R.drawable.punjabi_tadka_kitchen
    "k4" -> R.drawable.annapurna_south_tiffin
    "k5" -> R.drawable.swad_maharashtrian_rasoi
    "k6" -> R.drawable.bong_flavours_tiffin
    "k7" -> R.drawable.rajasthani_royal_thali
    "k8" -> R.drawable.fitness_bowl_healthy_tiffins
    "k9" -> R.drawable.chettinad_spice_tiffin__chettinad_
    "k10" -> R.drawable.homely_kitchen_express
    "k11" -> R.drawable.hyderabadi_zaiqa_tiffin
    "k12" -> R.drawable.sattvik_pure_jain_tiffin
    else -> null
}
