package com.example.engine.physics

import com.example.model.CustomEnvironmentConfig
import com.example.model.EnvironmentType
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Deterministic terrain & surface height sampler shared between the 3D mesh generator
 * and the physics engine so drone collisions and ground elevation match rendered geometry.
 */
object TerrainHeightSampler {

    fun sampleGroundHeight(
        env: EnvironmentType,
        x: Float,
        z: Float,
        custom: CustomEnvironmentConfig = CustomEnvironmentConfig()
    ): Float {
        val distFromOrigin = sqrt(x * x + z * z)
        // Keep a flat takeoff helipad near origin (radius 8m)
        val padFlatten = ((distFromOrigin - 6f) / 10f).coerceIn(0f, 1f)

        val raw = when (env) {
            EnvironmentType.MODERN_CITY,
            EnvironmentType.URBAN_INTERSECTION,
            EnvironmentType.INDUSTRIAL,
            EnvironmentType.AIRPORT -> 0f

            EnvironmentType.RESIDENTIAL -> {
                (sin(x * 0.015f) * cos(z * 0.015f) * 2.5f).coerceAtLeast(0f) * padFlatten
            }

            EnvironmentType.HIGHWAY -> {
                val roadMask = (kotlin.math.abs(x) - 18f).coerceIn(0f, 12f) / 12f
                val hills = (sin(x * 0.012f + 0.5f) * 6f + cos(z * 0.01f) * 5f).coerceAtLeast(0f)
                hills * roadMask * padFlatten
            }

            EnvironmentType.COASTAL -> {
                if (x > 25f) {
                    val cliff = ((x - 25f) * 0.35f).coerceAtMost(24f)
                    val ridge = sin(z * 0.025f) * 4.5f + cos(x * 0.03f) * 3.0f
                    max(0f, cliff + ridge) * padFlatten
                } else {
                    0f // Ocean side
                }
            }

            EnvironmentType.BEACH -> {
                if (x > 12f) {
                    ((x - 12f) * 0.08f).coerceAtMost(5.5f) * padFlatten
                } else {
                    0f
                }
            }

            EnvironmentType.MOUNTAIN -> {
                val m1 = sin(x * 0.012f) * cos(z * 0.012f) * 36f
                val m2 = sin(x * 0.031f + 1.2f) * sin(z * 0.027f) * 16f
                val m3 = cos((x + z) * 0.008f) * 22f
                val valley = (distFromOrigin / 45f).coerceIn(0f, 1f)
                max(0f, (m1 + m2 + m3 + 18f) * valley * padFlatten)
            }

            EnvironmentType.FOREST -> {
                val roll = sin(x * 0.02f) * cos(z * 0.018f) * 6.5f + sin(z * 0.04f) * 2.5f
                max(0f, (roll + 2.0f) * padFlatten)
            }

            EnvironmentType.COUNTRYSIDE -> {
                val roll = sin(x * 0.014f) * cos(z * 0.014f) * 9.0f + cos(x * 0.007f) * 5.0f
                max(0f, (roll + 3.0f) * padFlatten)
            }

            EnvironmentType.RIVERSIDE -> {
                val riverDist = kotlin.math.abs(x - sin(z * 0.015f) * 26f)
                if (riverDist < 22f) 0f else ((riverDist - 22f) * 0.14f).coerceAtMost(8f) * padFlatten
            }

            EnvironmentType.LARGE_PARK -> {
                val lakeDist = sqrt((x - 45f) * (x - 45f) + (z + 30f) * (z + 30f))
                if (lakeDist < 36f) 0f else (sin(x * 0.02f) * cos(z * 0.02f) * 3.0f + 1.5f) * padFlatten
            }

            EnvironmentType.CUSTOM -> {
                val relief = custom.terrainRelief * 42f
                val hills = (sin(x * 0.014f) * cos(z * 0.014f) + 0.5f * sin(x * 0.035f + z * 0.025f)) * relief
                val waterFloor = if (custom.waterLevel > 0.2f && x < -30f) 0f else max(0f, hills)
                waterFloor * padFlatten
            }
        }
        return raw
    }

    fun getWaterLevel(env: EnvironmentType, custom: CustomEnvironmentConfig): Float? {
        return when (env) {
            EnvironmentType.MODERN_CITY,
            EnvironmentType.COASTAL,
            EnvironmentType.BEACH,
            EnvironmentType.FOREST,
            EnvironmentType.INDUSTRIAL,
            EnvironmentType.RIVERSIDE,
            EnvironmentType.LARGE_PARK -> 0.0f
            EnvironmentType.CUSTOM -> if (custom.waterLevel > 0.15f) 0.0f else null
            else -> null
        }
    }
}
