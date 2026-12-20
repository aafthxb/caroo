package com.caroo.vehiclestudio.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import coil.size.Scale
import com.caroo.vehiclestudio.R

object VehicleImageResolver {

    @DrawableRes
    val wireframeMeshRes: Int = R.drawable.scan_wireframe_mesh

    @DrawableRes
    fun resolvePrimaryImage(
        vehicleId: String,
        bodyStyle: String,
        previewKey: String = ""
    ): Int {
        val key = previewKey.trim().lowercase()
        val id = vehicleId.trim().lowercase()

        return when {
            key == "swift_hybrid_plus" || id.contains("swift") -> R.drawable.car_swift_hybrid_plus
            key == "gt3_rs" || id.contains("gt3") -> R.drawable.car_gt3_rs_side
            key == "taycan_gt" || id.contains("taycan") -> R.drawable.car_taycan_gt
            key == "defender_v8" || id.contains("defender") -> R.drawable.car_suv_studio
            key == "m4_csl" || id.contains("m4") -> R.drawable.car_coupe_dark
            key == "audi_r8" || id.contains("r8") -> R.drawable.style_coupe
            key == "civic_type_r" || id.contains("civic") || id.contains("hatch") -> R.drawable.car_hatch_white
            key == "urus_performante" || id.contains("urus") -> R.drawable.car_suv_matte
            key == "amg_gt_63" || id.contains("amg") -> R.drawable.car_amg_gt
            key == "style_hatchback" -> R.drawable.style_hatchback
            key == "style_sedan" -> R.drawable.style_sedan
            key == "style_suv" -> R.drawable.style_suv
            key == "style_coupe" -> R.drawable.style_coupe
            else -> when (bodyStyle.lowercase()) {
                "hatchback" -> R.drawable.car_hatch_white
                "sedan" -> R.drawable.car_taycan_gt
                "suv" -> R.drawable.car_suv_studio
                "coupe" -> R.drawable.car_gt3_rs_side
                else -> R.drawable.car_gt3_rs_side
            }
        }
    }

    @DrawableRes
    fun resolveStyleTileImage(bodyStyle: String): Int = when (bodyStyle.lowercase()) {
        "hatchback" -> R.drawable.style_hatchback
        "sedan" -> R.drawable.style_sedan
        "suv" -> R.drawable.style_suv
        "coupe" -> R.drawable.style_coupe
        else -> R.drawable.style_coupe
    }

    fun resolveAngleGallery(
        vehicleId: String,
        bodyStyle: String,
        previewKey: String = ""
    ): List<Int> {
        val primary = resolvePrimaryImage(vehicleId, bodyStyle, previewKey)
        val alternates = when (primary) {
            R.drawable.car_swift_hybrid_plus -> listOf(
                R.drawable.car_swift_hybrid_plus,
                R.drawable.car_hatch_white,
                R.drawable.style_hatchback,
                R.drawable.car_coupe_dark
            )
            R.drawable.car_gt3_rs_side -> listOf(
                R.drawable.car_gt3_rs_side,
                R.drawable.car_coupe_dark,
                R.drawable.style_coupe,
                R.drawable.car_amg_gt
            )
            R.drawable.car_taycan_gt -> listOf(
                R.drawable.car_taycan_gt,
                R.drawable.style_sedan,
                R.drawable.car_coupe_dark,
                R.drawable.car_gt3_rs_side
            )
            R.drawable.car_suv_studio, R.drawable.car_suv_matte -> listOf(
                primary,
                R.drawable.style_suv,
                if (primary == R.drawable.car_suv_studio) R.drawable.car_suv_matte else R.drawable.car_suv_studio,
                R.drawable.car_gt3_rs_side
            )
            R.drawable.car_hatch_white -> listOf(
                R.drawable.car_hatch_white,
                R.drawable.style_hatchback,
                R.drawable.car_taycan_gt,
                R.drawable.car_coupe_dark
            )
            else -> listOf(
                primary,
                R.drawable.car_coupe_dark,
                R.drawable.car_amg_gt,
                R.drawable.car_gt3_rs_side
            )
        }
        return alternates.distinct()
    }
}

@Composable
fun CarooStudioImage(
    @DrawableRes resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alignment: Alignment = Alignment.Center,
    colorFilter: ColorFilter? = null
) {
    if (LocalInspectionMode.current) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = contentDescription,
            contentScale = contentScale,
            alignment = alignment,
            colorFilter = colorFilter,
            modifier = modifier
        )
    } else {
        val context = LocalContext.current
        val cacheKey = remember(resId) { "studio_res_$resId" }
        val request = remember(context, resId, cacheKey) {
            ImageRequest.Builder(context)
                .data(resId)
                .memoryCacheKey(cacheKey)
                .placeholderMemoryCacheKey(cacheKey)
                .precision(Precision.INEXACT)
                .scale(Scale.FIT)
                .allowHardware(true)
                .crossfade(false)
                .build()
        }
        AsyncImage(
            model = request,
            contentDescription = contentDescription,
            contentScale = contentScale,
            alignment = alignment,
            colorFilter = colorFilter,
            modifier = modifier
        )
    }
}
