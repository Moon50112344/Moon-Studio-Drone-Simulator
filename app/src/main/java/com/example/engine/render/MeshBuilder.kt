package com.example.engine.render

import com.example.engine.physics.TerrainHeightSampler
import com.example.model.CustomEnvironmentConfig
import com.example.model.DroneBodyShape
import com.example.model.DroneCustomization
import com.example.model.DroneModel
import com.example.model.EnvironmentType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

data class WorldMeshData(
    val staticVertices: FloatArray, // 12 floats per vertex: xyz, nxyz, rgb, rough/metal/emissive
    val staticIndices: IntArray,
    val waterVertices: FloatArray,  // 3 floats per vertex
    val waterIndices: IntArray,
    val vehicles: List<VehicleTrack>,
    val windmillCenters: List<Triple<Float, Float, Float>>,
    val hasBeacon: Boolean,
    val beaconPos: Triple<Float, Float, Float>
)

data class VehicleTrack(
    val startX: Float,
    val startZ: Float,
    val dirX: Float,
    val dirZ: Float,
    val range: Float,
    val speed: Float,
    val phase: Float,
    val colorR: Float,
    val colorG: Float,
    val colorB: Float,
    val isTruck: Boolean
)

data class DroneMeshParts(
    val bodyVertices: FloatArray,
    val bodyIndices: IntArray,
    val rotorVertices: FloatArray,
    val rotorIndices: IntArray,
    val rotorOffsets: List<Triple<Float, Float, Float>>,
    val gimbalOffset: Triple<Float, Float, Float>
)

class GeometryAccumulator {
    private val verts = FloatArrayList(65536)
    private val inds = IntArrayList(65536)

    val vertexCount: Int get() = verts.size / 12

    fun addVertex(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float,
        roughness: Float, metallic: Float, emissive: Float
    ): Int {
        val idx = vertexCount
        verts.add(x); verts.add(y); verts.add(z)
        verts.add(nx); verts.add(ny); verts.add(nz)
        verts.add(r); verts.add(g); verts.add(b)
        verts.add(roughness); verts.add(metallic); verts.add(emissive)
        return idx
    }

    fun addTriangle(a: Int, b: Int, c: Int) {
        inds.add(a); inds.add(b); inds.add(c)
    }

    fun addQuad(a: Int, b: Int, c: Int, d: Int) {
        inds.add(a); inds.add(b); inds.add(c)
        inds.add(a); inds.add(c); inds.add(d)
    }

    fun addBox(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float,
        rough: Float = 0.7f, metal: Float = 0.1f, emissive: Float = 0f,
        sideEmissive: Float = emissive
    ) {
        val hx = sx * 0.5f
        val hy = sy * 0.5f
        val hz = sz * 0.5f

        // +Z front
        addFace(
            cx - hx, cy - hy, cz + hz, cx + hx, cy - hy, cz + hz,
            cx + hx, cy + hy, cz + hz, cx - hx, cy + hy, cz + hz,
            0f, 0f, 1f, r, g, b, rough, metal, sideEmissive
        )
        // -Z back
        addFace(
            cx + hx, cy - hy, cz - hz, cx - hx, cy - hy, cz - hz,
            cx - hx, cy + hy, cz - hz, cx + hx, cy + hy, cz - hz,
            0f, 0f, -1f, r, g, b, rough, metal, sideEmissive
        )
        // +X right
        addFace(
            cx + hx, cy - hy, cz + hz, cx + hx, cy - hy, cz - hz,
            cx + hx, cy + hy, cz - hz, cx + hx, cy + hy, cz + hz,
            1f, 0f, 0f, r * 0.94f, g * 0.94f, b * 0.94f, rough, metal, sideEmissive
        )
        // -X left
        addFace(
            cx - hx, cy - hy, cz - hz, cx - hx, cy - hy, cz + hz,
            cx - hx, cy + hy, cz + hz, cx - hx, cy + hy, cz - hz,
            -1f, 0f, 0f, r * 0.94f, g * 0.94f, b * 0.94f, rough, metal, sideEmissive
        )
        // +Y top
        addFace(
            cx - hx, cy + hy, cz + hz, cx + hx, cy + hy, cz + hz,
            cx + hx, cy + hy, cz - hz, cx - hx, cy + hy, cz - hz,
            0f, 1f, 0f, r, g, b, rough, metal, emissive
        )
    }

    fun addFace(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float,
        rough: Float, metal: Float, emissive: Float
    ) {
        val i0 = addVertex(x0, y0, z0, nx, ny, nz, r, g, b, rough, metal, emissive)
        val i1 = addVertex(x1, y1, z1, nx, ny, nz, r, g, b, rough, metal, emissive)
        val i2 = addVertex(x2, y2, z2, nx, ny, nz, r, g, b, rough, metal, emissive)
        val i3 = addVertex(x3, y3, z3, nx, ny, nz, r, g, b, rough, metal, emissive)
        addQuad(i0, i1, i2, i3)
    }

    fun addCylinder(
        cx: Float, bottomY: Float, cz: Float,
        radiusBottom: Float, radiusTop: Float, height: Float, segments: Int,
        r: Float, g: Float, b: Float,
        rough: Float = 0.6f, metal: Float = 0.2f, emissive: Float = 0f
    ) {
        val topY = bottomY + height
        val step = (2.0 * PI / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val v0 = addVertex(cx + c0 * radiusBottom, bottomY, cz + s0 * radiusBottom, c0, 0.1f, s0, r, g, b, rough, metal, emissive)
            val v1 = addVertex(cx + c1 * radiusBottom, bottomY, cz + s1 * radiusBottom, c1, 0.1f, s1, r, g, b, rough, metal, emissive)
            val v2 = addVertex(cx + c1 * radiusTop, topY, cz + s1 * radiusTop, c1, 0.1f, s1, r, g, b, rough, metal, emissive)
            val v3 = addVertex(cx + c0 * radiusTop, topY, cz + s0 * radiusTop, c0, 0.1f, s0, r, g, b, rough, metal, emissive)
            addQuad(v0, v1, v2, v3)
        }
        // Top cap
        val centerTop = addVertex(cx, topY, cz, 0f, 1f, 0f, r, g, b, rough, metal, emissive)
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val p0 = addVertex(cx + cos(a0) * radiusTop, topY, cz + sin(a0) * radiusTop, 0f, 1f, 0f, r, g, b, rough, metal, emissive)
            val p1 = addVertex(cx + cos(a1) * radiusTop, topY, cz + sin(a1) * radiusTop, 0f, 1f, 0f, r, g, b, rough, metal, emissive)
            addTriangle(centerTop, p1, p0)
        }
    }

    fun addCone(
        cx: Float, bottomY: Float, cz: Float,
        radius: Float, height: Float, segments: Int,
        r: Float, g: Float, b: Float, rough: Float = 0.85f
    ) {
        val topY = bottomY + height
        val step = (2.0 * PI / segments).toFloat()
        val apex = addVertex(cx, topY, cz, 0f, 1f, 0f, r * 1.05f, g * 1.05f, b * 1.05f, rough, 0f, 0f)
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val p0 = addVertex(cx + cos(a0) * radius, bottomY, cz + sin(a0) * radius, cos(a0), 0.45f, sin(a0), r, g, b, rough, 0f, 0f)
            val p1 = addVertex(cx + cos(a1) * radius, bottomY, cz + sin(a1) * radius, cos(a1), 0.45f, sin(a1), r, g, b, rough, 0f, 0f)
            addTriangle(apex, p1, p0)
        }
    }

    fun toVertexArray(): FloatArray = verts.toArray()
    fun toIndexArray(): IntArray = inds.toArray()
}

private class FloatArrayList(initialCapacity: Int) {
    private var data = FloatArray(initialCapacity)
    var size = 0
        private set

    fun add(v: Float) {
        if (size == data.size) data = data.copyOf(data.size * 2)
        data[size++] = v
    }

    fun toArray(): FloatArray = data.copyOf(size)
}

private class IntArrayList(initialCapacity: Int) {
    private var data = IntArray(initialCapacity)
    var size = 0
        private set

    fun add(v: Int) {
        if (size == data.size) data = data.copyOf(data.size * 2)
        data[size++] = v
    }

    fun toArray(): IntArray = data.copyOf(size)
}

object MeshBuilder {

    fun buildWorld(env: EnvironmentType, custom: CustomEnvironmentConfig): WorldMeshData {
        val geo = GeometryAccumulator()
        val vehicles = mutableListOf<VehicleTrack>()
        val windmills = mutableListOf<Triple<Float, Float, Float>>()
        var hasBeacon = false
        var beaconPos = Triple(0f, 0f, 0f)
        val rng = Random(env.ordinal * 9973 + 42)

        // 1. Build 96x96 High-Detail Terrain Grid spanning 760m x 760m
        buildTerrain(geo, env, custom)

        // 2. Build Takeoff Helipad at Origin (0,0)
        buildHelipad(geo, TerrainHeightSampler.sampleGroundHeight(env, 0f, 0f, custom))

        // 3. Environment-specific architecture, roads, bridges, trees, traffic
        when (env) {
            EnvironmentType.MODERN_CITY -> {
                buildCityRoadGrid(geo, vehicles, rng, halfSize = 260f, step = 64f, trafficCount = 26)
                buildSkyscrapers(geo, rng, count = 68, spread = 240f, minDist = 28f, maxH = 125f)
                buildSuspensionBridge(geo, cx = -135f, cz = 0f, span = 150f, alongZ = true)
                buildTreeCluster(geo, rng, count = 45, spread = 200f, minX = -20f, palm = false, env = env, custom = custom)
            }
            EnvironmentType.URBAN_INTERSECTION -> {
                buildCityRoadGrid(geo, vehicles, rng, halfSize = 240f, step = 52f, trafficCount = 34)
                buildTrafficSignals(geo, step = 52f, halfSize = 156f)
                buildSkyscrapers(geo, rng, count = 58, spread = 220f, minDist = 26f, maxH = 95f)
                buildTreeCluster(geo, rng, count = 30, spread = 180f, minX = -200f, palm = false, env = env, custom = custom)
            }
            EnvironmentType.RESIDENTIAL -> {
                buildCityRoadGrid(geo, vehicles, rng, halfSize = 220f, step = 56f, trafficCount = 14)
                buildResidentialHouses(geo, rng, count = 85, spread = 210f, env = env, custom = custom)
                buildTreeCluster(geo, rng, count = 90, spread = 220f, minX = -220f, palm = false, env = env, custom = custom)
            }
            EnvironmentType.HIGHWAY -> {
                buildHighwayCorridor(geo, vehicles, rng)
                buildSkyscrapers(geo, rng, count = 18, spread = 230f, minDist = 65f, maxH = 55f)
                buildTreeCluster(geo, rng, count = 75, spread = 240f, minX = -240f, palm = false, env = env, custom = custom)
            }
            EnvironmentType.COASTAL -> {
                buildCoastalRoad(geo, vehicles, rng)
                beaconPos = buildLighthouse(geo, x = 42f, z = -48f, env = env, custom = custom)
                hasBeacon = true
                buildPierAndBoats(geo, rng, pierX = 18f, pierZ = 24f)
                buildTreeCluster(geo, rng, count = 70, spread = 220f, minX = 35f, palm = false, env = env, custom = custom)
            }
            EnvironmentType.BEACH -> {
                buildCoastalRoad(geo, vehicles, rng, roadX = 48f)
                buildPierAndBoats(geo, rng, pierX = 6f, pierZ = 18f)
                buildBeachProps(geo, rng)
                buildTreeCluster(geo, rng, count = 75, spread = 200f, minX = 22f, palm = true, env = env, custom = custom)
            }
            EnvironmentType.MOUNTAIN -> {
                buildSuspensionBridge(geo, cx = 0f, cz = -45f, span = 140f, alongZ = false, deckY = 14f)
                buildMountainCabins(geo, rng, env, custom)
                buildTreeCluster(geo, rng, count = 130, spread = 250f, minX = -250f, palm = false, env = env, custom = custom)
            }
            EnvironmentType.FOREST -> {
                buildDirtRoad(geo, length = 340f)
                buildMountainCabins(geo, rng, env, custom, count = 5)
                buildTreeCluster(geo, rng, count = 210, spread = 240f, minX = -240f, palm = false, env = env, custom = custom)
            }
            EnvironmentType.COUNTRYSIDE -> {
                buildDirtRoad(geo, length = 360f)
                buildCountrysideFarms(geo, rng, windmills, env, custom)
                buildTreeCluster(geo, rng, count = 80, spread = 240f, minX = -240f, palm = false, env = env, custom = custom)
            }
            EnvironmentType.INDUSTRIAL -> {
                buildCityRoadGrid(geo, vehicles, rng, halfSize = 230f, step = 76f, trafficCount = 16)
                buildIndustrialComplex(geo, rng)
                buildPierAndBoats(geo, rng, pierX = -110f, pierZ = 40f)
            }
            EnvironmentType.RIVERSIDE -> {
                buildCityRoadGrid(geo, vehicles, rng, halfSize = 230f, step = 72f, trafficCount = 16)
                buildSuspensionBridge(geo, cx = 0f, cz = -40f, span = 92f, alongZ = false, deckY = 7f)
                buildSuspensionBridge(geo, cx = 12f, cz = 75f, span = 92f, alongZ = false, deckY = 7f)
                buildSkyscrapers(geo, rng, count = 28, spread = 220f, minDist = 48f, maxH = 72f)
                buildTreeCluster(geo, rng, count = 90, spread = 220f, minX = -220f, palm = false, env = env, custom = custom)
            }
            EnvironmentType.LARGE_PARK -> {
                buildCityRoadGrid(geo, vehicles, rng, halfSize = 250f, step = 220f, trafficCount = 12)
                buildParkFeatures(geo, rng, env, custom)
                buildSkyscrapers(geo, rng, count = 36, spread = 260f, minDist = 175f, maxH = 105f)
                buildTreeCluster(geo, rng, count = 160, spread = 170f, minX = -170f, palm = false, env = env, custom = custom)
            }
            EnvironmentType.AIRPORT -> {
                buildAirportComplex(geo, vehicles, rng)
            }
            EnvironmentType.CUSTOM -> {
                if (custom.roadDensity > 0.2f) {
                    val step = (96f - custom.roadDensity * 38f).coerceIn(48f, 96f)
                    buildCityRoadGrid(geo, vehicles, rng, halfSize = 220f, step = step, trafficCount = (custom.trafficDensity * 28).toInt())
                }
                if (custom.buildingDensity > 0.1f) {
                    buildSkyscrapers(geo, rng, count = (custom.buildingDensity * 65).toInt(), spread = 220f, minDist = 28f, maxH = 95f)
                }
                repeat(custom.bridgeCount.coerceIn(0, 3)) { idx ->
                    buildSuspensionBridge(geo, cx = -90f, cz = -60f + idx * 65f, span = 110f, alongZ = false)
                }
                if (custom.forestDensity > 0.1f) {
                    buildTreeCluster(geo, rng, count = (custom.forestDensity * 150).toInt(), spread = 220f, minX = -220f, palm = false, env = env, custom = custom)
                }
            }
        }

        // 4. Water Plane if environment has water
        val waterLevel = TerrainHeightSampler.getWaterLevel(env, custom)
        val waterVerts: FloatArray
        val waterInds: IntArray
        if (waterLevel != null) {
            val (wv, wi) = buildWaterPlane(env, waterLevel)
            waterVerts = wv
            waterInds = wi
        } else {
            waterVerts = FloatArray(0)
            waterInds = IntArray(0)
        }

        return WorldMeshData(
            staticVertices = geo.toVertexArray(),
            staticIndices = geo.toIndexArray(),
            waterVertices = waterVerts,
            waterIndices = waterInds,
            vehicles = vehicles,
            windmillCenters = windmills,
            hasBeacon = hasBeacon,
            beaconPos = beaconPos
        )
    }

    private fun buildTerrain(geo: GeometryAccumulator, env: EnvironmentType, custom: CustomEnvironmentConfig) {
        val grid = 92
        val half = 380f
        val step = (half * 2f) / grid
        val startIdx = geo.vertexCount

        for (iz in 0..grid) {
            val z = -half + iz * step
            for (ix in 0..grid) {
                val x = -half + ix * step
                val h = TerrainHeightSampler.sampleGroundHeight(env, x, z, custom)
                val hx = TerrainHeightSampler.sampleGroundHeight(env, x + 2f, z, custom)
                val hz = TerrainHeightSampler.sampleGroundHeight(env, x, z + 2f, custom)
                val nx = h - hx
                val nz = h - hz
                val len = kotlin.math.sqrt(nx * nx + 4f + nz * nz).coerceAtLeast(0.001f)

                val (r, g, b) = terrainColor(env, x, h, z)
                geo.addVertex(x, h, z, nx / len, 2f / len, nz / len, r, g, b, 0.92f, 0.02f, 0f)
            }
        }
        val stride = grid + 1
        for (iz in 0 until grid) {
            for (ix in 0 until grid) {
                val a = startIdx + iz * stride + ix
                val b = a + 1
                val c = a + stride + 1
                val d = a + stride
                geo.addQuad(a, d, c, b)
            }
        }
    }

    private fun terrainColor(env: EnvironmentType, x: Float, h: Float, z: Float): Triple<Float, Float, Float> {
        return when (env) {
            EnvironmentType.MODERN_CITY, EnvironmentType.URBAN_INTERSECTION, EnvironmentType.INDUSTRIAL ->
                Triple(0.18f, 0.19f, 0.21f)
            EnvironmentType.AIRPORT ->
                Triple(0.20f, 0.26f, 0.18f)
            EnvironmentType.BEACH, EnvironmentType.COASTAL ->
                when {
                    h < 1.2f -> Triple(0.76f, 0.69f, 0.52f)
                    h < 8.5f -> Triple(0.24f, 0.36f, 0.20f)
                    else -> Triple(0.38f, 0.37f, 0.35f)
                }
            EnvironmentType.MOUNTAIN ->
                when {
                    h > 34f -> Triple(0.88f, 0.91f, 0.95f) // Snow caps
                    h > 18f -> Triple(0.36f, 0.36f, 0.38f) // Alpine rock
                    else -> Triple(0.18f, 0.29f, 0.16f)
                }
            EnvironmentType.FOREST ->
                Triple(0.14f, 0.25f, 0.12f)
            EnvironmentType.COUNTRYSIDE -> {
                val patch = ((sin(x * 0.025f) * cos(z * 0.025f)) * 0.5f + 0.5f)
                Triple(0.19f + patch * 0.14f, 0.34f + patch * 0.10f, 0.14f)
            }
            else -> Triple(0.19f, 0.32f, 0.17f)
        }
    }

    private fun buildWaterPlane(env: EnvironmentType, y: Float): Pair<FloatArray, IntArray> {
        val (minX, maxX, minZ, maxZ) = when (env) {
            EnvironmentType.MODERN_CITY -> listOf(-240f, -80f, -380f, 380f)
            EnvironmentType.COASTAL -> listOf(-380f, 32f, -380f, 380f)
            EnvironmentType.BEACH -> listOf(-380f, 18f, -380f, 380f)
            EnvironmentType.RIVERSIDE -> listOf(-95f, 95f, -380f, 380f)
            EnvironmentType.LARGE_PARK -> listOf(5f, 88f, -72f, 12f)
            else -> listOf(-380f, -25f, -380f, 380f)
        }
        val verts = floatArrayOf(
            minX, y, minZ,
            maxX, y, minZ,
            maxX, y, maxZ,
            minX, y, maxZ
        )
        val inds = intArrayOf(0, 3, 2, 0, 2, 1)
        return verts to inds
    }

    private fun buildHelipad(geo: GeometryAccumulator, y: Float) {
        geo.addCylinder(0f, y, 0f, 4.5f, 4.3f, 0.18f, 20, 0.25f, 0.28f, 0.34f, 0.7f, 0.2f)
        geo.addCylinder(0f, y + 0.18f, 0f, 3.6f, 3.6f, 0.03f, 20, 0.16f, 0.18f, 0.22f, 0.8f, 0.1f)
        // Glowing blue landing ring & H mark
        geo.addBox(-1.1f, y + 0.22f, 0f, 0.35f, 0.04f, 2.4f, 0.18f, 0.55f, 1.0f, 0.3f, 0.1f, 1.4f)
        geo.addBox(1.1f, y + 0.22f, 0f, 0.35f, 0.04f, 2.4f, 0.18f, 0.55f, 1.0f, 0.3f, 0.1f, 1.4f)
        geo.addBox(0f, y + 0.22f, 0f, 2.2f, 0.04f, 0.35f, 0.18f, 0.55f, 1.0f, 0.3f, 0.1f, 1.4f)
    }

    private fun buildCityRoadGrid(
        geo: GeometryAccumulator,
        vehicles: MutableList<VehicleTrack>,
        rng: Random,
        halfSize: Float,
        step: Float,
        trafficCount: Int
    ) {
        val roadWidth = 11f
        var coord = -halfSize
        val roadCoords = mutableListOf<Float>()
        while (coord <= halfSize) {
            roadCoords.add(coord)
            // North-South asphalt road
            geo.addBox(coord, 0.04f, 0f, roadWidth, 0.08f, halfSize * 2f, 0.12f, 0.13f, 0.15f, 0.72f, 0.05f)
            // Sidewalks
            geo.addBox(coord - roadWidth * 0.5f - 1.4f, 0.10f, 0f, 2.4f, 0.18f, halfSize * 2f, 0.44f, 0.46f, 0.50f, 0.88f, 0.02f)
            geo.addBox(coord + roadWidth * 0.5f + 1.4f, 0.10f, 0f, 2.4f, 0.18f, halfSize * 2f, 0.44f, 0.46f, 0.50f, 0.88f, 0.02f)

            // East-West asphalt road
            geo.addBox(0f, 0.05f, coord, halfSize * 2f, 0.08f, roadWidth, 0.12f, 0.13f, 0.15f, 0.72f, 0.05f)

            // Dashed center lines
            var d = -halfSize + 6f
            while (d < halfSize) {
                geo.addBox(coord, 0.09f, d, 0.28f, 0.02f, 3.2f, 0.90f, 0.85f, 0.55f, 0.6f, 0f)
                geo.addBox(d, 0.10f, coord, 3.2f, 0.02f, 0.28f, 0.90f, 0.85f, 0.55f, 0.6f, 0f)
                // Streetlights every 36m
                if (abs(d % 36f) < 9f) {
                    addStreetLight(geo, coord + roadWidth * 0.5f + 0.8f, 0f, d, -1f)
                }
                d += 10f
            }
            coord += step
        }

        // Spawn moving vehicles along road corridors
        repeat(trafficCount) { i ->
            val rc = roadCoords[i % roadCoords.size]
            val alongZ = i % 2 == 0
            val laneOffset = if (rng.nextBoolean()) 2.4f else -2.4f
            val dir = if (laneOffset > 0f) 1f else -1f
            vehicles.add(
                VehicleTrack(
                    startX = if (alongZ) rc + laneOffset else 0f,
                    startZ = if (alongZ) 0f else rc + laneOffset,
                    dirX = if (alongZ) 0f else dir,
                    dirZ = if (alongZ) dir else 0f,
                    range = halfSize * 0.9f,
                    speed = 11f + rng.nextFloat() * 11f,
                    phase = rng.nextFloat() * halfSize * 1.8f,
                    colorR = 0.2f + rng.nextFloat() * 0.65f,
                    colorG = 0.2f + rng.nextFloat() * 0.65f,
                    colorB = 0.25f + rng.nextFloat() * 0.65f,
                    isTruck = i % 5 == 0
                )
            )
        }
    }

    private fun addStreetLight(geo: GeometryAccumulator, x: Float, y: Float, z: Float, armDirX: Float) {
        geo.addCylinder(x, y, z, 0.14f, 0.10f, 6.2f, 6, 0.28f, 0.30f, 0.34f, 0.5f, 0.7f)
        geo.addBox(x + armDirX * 0.9f, y + 6.1f, z, 1.8f, 0.14f, 0.18f, 0.28f, 0.30f, 0.34f, 0.5f, 0.7f)
        geo.addBox(x + armDirX * 1.5f, y + 5.95f, z, 0.55f, 0.12f, 0.32f, 1.0f, 0.85f, 0.55f, 0.2f, 0f, 2.4f)
    }

    private fun buildTrafficSignals(geo: GeometryAccumulator, step: Float, halfSize: Float) {
        var x = -halfSize
        while (x <= halfSize) {
            var z = -halfSize
            while (z <= halfSize) {
                geo.addCylinder(x + 7f, 0f, z + 7f, 0.18f, 0.14f, 5.5f, 6, 0.20f, 0.22f, 0.24f, 0.5f, 0.8f)
                geo.addBox(x + 4.5f, 5.4f, z + 7f, 5.0f, 0.18f, 0.18f, 0.20f, 0.22f, 0.24f, 0.5f, 0.8f)
                geo.addBox(x + 3.8f, 5.1f, z + 7f, 0.45f, 0.9f, 0.35f, 0.10f, 0.10f, 0.12f, 0.6f, 0.2f)
                geo.addBox(x + 3.8f, 4.9f, z + 7.2f, 0.22f, 0.22f, 0.08f, 0.2f, 1.0f, 0.4f, 0.2f, 0f, 2.5f)
                geo.addBox(x + 3.8f, 5.3f, z + 7.2f, 0.22f, 0.22f, 0.08f, 1.0f, 0.25f, 0.2f, 0.2f, 0f, 1.8f)
                z += step
            }
            x += step
        }
    }

    private fun buildSkyscrapers(
        geo: GeometryAccumulator,
        rng: Random,
        count: Int,
        spread: Float,
        minDist: Float,
        maxH: Float
    ) {
        repeat(count) {
            val x = (rng.nextFloat() * 2f - 1f) * spread
            val z = (rng.nextFloat() * 2f - 1f) * spread
            if (abs(x) < minDist && abs(z) < minDist) return@repeat
            // Keep clear of main grid road bands
            if (abs(x % 64f) < 11f || abs(z % 64f) < 11f) return@repeat

            val w = 13f + rng.nextFloat() * 14f
            val d = 13f + rng.nextFloat() * 14f
            val h = 22f + rng.nextFloat() * (maxH - 22f)
            val isGlass = rng.nextFloat() > 0.32f
            val r = if (isGlass) 0.22f + rng.nextFloat() * 0.14f else 0.44f + rng.nextFloat() * 0.16f
            val g = if (isGlass) 0.28f + rng.nextFloat() * 0.16f else 0.43f + rng.nextFloat() * 0.15f
            val b = if (isGlass) 0.38f + rng.nextFloat() * 0.20f else 0.42f + rng.nextFloat() * 0.14f

            // Main tower shaft (emissive=1.0 enables dynamic window grid glow at night!)
            geo.addBox(
                x, h * 0.5f, z, w, h, d, r, g, b,
                rough = if (isGlass) 0.15f else 0.72f,
                metal = if (isGlass) 0.75f else 0.12f,
                emissive = 0f,
                sideEmissive = 1.0f
            )

            // Stepped crown + rooftop mechanical unit + spire
            if (h > 48f) {
                val crownH = 7f + rng.nextFloat() * 8f
                geo.addBox(x, h + crownH * 0.5f, z, w * 0.68f, crownH, d * 0.68f, r * 0.9f, g * 0.9f, b * 0.95f, 0.25f, 0.7f, 0f, 1.0f)
                geo.addCylinder(x, h + crownH, z, 0.35f, 0.12f, 11f, 6, 0.75f, 0.78f, 0.82f, 0.3f, 0.8f)
                // Aviation warning beacon on skyscraper spire
                geo.addBox(x, h + crownH + 11.2f, z, 0.55f, 0.55f, 0.55f, 1.0f, 0.18f, 0.15f, 0.2f, 0f, 3.0f)
            } else {
                // Rooftop HVAC box
                geo.addBox(x + w * 0.18f, h + 1.0f, z - d * 0.15f, 2.8f, 2.0f, 2.8f, 0.55f, 0.57f, 0.60f, 0.6f, 0.4f)
            }
        }
    }

    private fun buildResidentialHouses(
        geo: GeometryAccumulator,
        rng: Random,
        count: Int,
        spread: Float,
        env: EnvironmentType,
        custom: CustomEnvironmentConfig
    ) {
        repeat(count) {
            val x = (rng.nextFloat() * 2f - 1f) * spread
            val z = (rng.nextFloat() * 2f - 1f) * spread
            if (abs(x) < 18f && abs(z) < 18f) return@repeat
            if (abs(x % 56f) < 11f || abs(z % 56f) < 11f) return@repeat

            val gy = TerrainHeightSampler.sampleGroundHeight(env, x, z, custom)
            val w = 8f + rng.nextFloat() * 4.5f
            val d = 7f + rng.nextFloat() * 4.0f
            val h = 4.2f + rng.nextFloat() * 2.5f
            val wallR = 0.72f + rng.nextFloat() * 0.18f
            val wallG = 0.68f + rng.nextFloat() * 0.16f
            val wallB = 0.62f + rng.nextFloat() * 0.16f
            geo.addBox(x, gy + h * 0.5f, z, w, h, d, wallR, wallG, wallB, 0.82f, 0.05f, 0f, 0.85f)
            // Pitched roof
            val roofR = if (rng.nextBoolean()) 0.54f else 0.28f
            val roofG = if (roofR > 0.4f) 0.26f else 0.30f
            val roofB = 0.24f
            geo.addCone(x, gy + h, z, max(w, d) * 0.68f, 2.8f, 4, roofR, roofG, roofB, 0.86f)
        }
    }

    private fun buildSuspensionBridge(
        geo: GeometryAccumulator,
        cx: Float,
        cz: Float,
        span: Float,
        alongZ: Boolean,
        deckY: Float = 9.0f
    ) {
        val deckW = 13f
        if (alongZ) {
            geo.addBox(cx, deckY, cz, deckW, 1.2f, span, 0.24f, 0.25f, 0.28f, 0.75f, 0.2f)
            geo.addBox(cx - deckW * 0.48f, deckY + 1.0f, cz, 0.4f, 1.0f, span, 0.65f, 0.68f, 0.72f, 0.4f, 0.7f)
            geo.addBox(cx + deckW * 0.48f, deckY + 1.0f, cz, 0.4f, 1.0f, span, 0.65f, 0.68f, 0.72f, 0.4f, 0.7f)
            for (t in listOf(-span * 0.26f, span * 0.26f)) {
                geo.addBox(cx - deckW * 0.45f, deckY + 12f, cz + t, 1.8f, 34f, 1.8f, 0.78f, 0.28f, 0.22f, 0.4f, 0.6f)
                geo.addBox(cx + deckW * 0.45f, deckY + 12f, cz + t, 1.8f, 34f, 1.8f, 0.78f, 0.28f, 0.22f, 0.4f, 0.6f)
                geo.addBox(cx, deckY + 26f, cz + t, deckW, 1.4f, 1.4f, 0.78f, 0.28f, 0.22f, 0.4f, 0.6f)
                geo.addBox(cx, deckY + 29.2f, cz + t, 0.5f, 0.5f, 0.5f, 1.0f, 0.2f, 0.2f, 0.2f, 0f, 2.8f)
            }
        } else {
            geo.addBox(cx, deckY, cz, span, 1.2f, deckW, 0.24f, 0.25f, 0.28f, 0.75f, 0.2f)
            geo.addBox(cx, deckY + 1.0f, cz - deckW * 0.48f, span, 1.0f, 0.4f, 0.65f, 0.68f, 0.72f, 0.4f, 0.7f)
            geo.addBox(cx, deckY + 1.0f, cz + deckW * 0.48f, span, 1.0f, 0.4f, 0.65f, 0.68f, 0.72f, 0.4f, 0.7f)
            for (t in listOf(-span * 0.26f, span * 0.26f)) {
                geo.addBox(cx + t, deckY + 12f, cz - deckW * 0.45f, 1.8f, 34f, 1.8f, 0.68f, 0.72f, 0.78f, 0.4f, 0.6f)
                geo.addBox(cx + t, deckY + 12f, cz + deckW * 0.45f, 1.8f, 34f, 1.8f, 0.68f, 0.72f, 0.78f, 0.4f, 0.6f)
                geo.addBox(cx + t, deckY + 26f, cz, 1.4f, 1.4f, deckW, 0.68f, 0.72f, 0.78f, 0.4f, 0.6f)
            }
        }
    }

    private fun buildHighwayCorridor(geo: GeometryAccumulator, vehicles: MutableList<VehicleTrack>, rng: Random) {
        // Ground 6-lane highway + elevated overpass
        geo.addBox(0f, 0.06f, 0f, 24f, 0.12f, 680f, 0.13f, 0.14f, 0.16f, 0.7f, 0.05f)
        geo.addBox(-12.2f, 0.55f, 0f, 0.5f, 1.0f, 680f, 0.62f, 0.64f, 0.68f, 0.7f, 0.2f)
        geo.addBox(12.2f, 0.55f, 0f, 0.5f, 1.0f, 680f, 0.62f, 0.64f, 0.68f, 0.7f, 0.2f)
        geo.addBox(0f, 0.45f, 0f, 0.6f, 0.8f, 680f, 0.72f, 0.74f, 0.76f, 0.7f, 0.1f)

        // Elevated cross overpass
        geo.addBox(0f, 9.5f, -45f, 440f, 1.2f, 15f, 0.22f, 0.23f, 0.26f, 0.72f, 0.1f)
        for (px in listOf(-120f, -60f, -20f, 20f, 60f, 120f)) {
            geo.addCylinder(px, 0f, -45f, 1.4f, 1.2f, 9.5f, 10, 0.52f, 0.54f, 0.58f, 0.85f, 0.05f)
        }
        // Overhead highway gantries
        for (gz in listOf(-140f, -20f, 90f, 200f)) {
            geo.addBox(0f, 7.5f, gz, 25f, 0.5f, 0.5f, 0.65f, 0.68f, 0.72f, 0.4f, 0.8f)
            geo.addBox(-5.5f, 7.6f, gz, 6.0f, 2.2f, 0.2f, 0.08f, 0.45f, 0.24f, 0.5f, 0.1f, 0.35f)
            geo.addBox(5.5f, 7.6f, gz, 6.0f, 2.2f, 0.2f, 0.08f, 0.45f, 0.24f, 0.5f, 0.1f, 0.35f)
            addStreetLight(geo, -11.5f, 0f, gz, 1f)
            addStreetLight(geo, 11.5f, 0f, gz, -1f)
        }

        // Fast highway traffic
        repeat(28) { i ->
            val lane = listOf(-8.5f, -5.0f, -2.2f, 2.2f, 5.0f, 8.5f)[i % 6]
            val dir = if (lane > 0f) 1f else -1f
            vehicles.add(
                VehicleTrack(
                    startX = lane,
                    startZ = 0f,
                    dirX = 0f,
                    dirZ = dir,
                    range = 310f,
                    speed = 22f + rng.nextFloat() * 14f,
                    phase = rng.nextFloat() * 600f,
                    colorR = 0.2f + rng.nextFloat() * 0.7f,
                    colorG = 0.2f + rng.nextFloat() * 0.7f,
                    colorB = 0.2f + rng.nextFloat() * 0.7f,
                    isTruck = i % 4 == 0
                )
            )
        }
    }

    private fun buildCoastalRoad(
        geo: GeometryAccumulator,
        vehicles: MutableList<VehicleTrack>,
        rng: Random,
        roadX: Float = 32f
    ) {
        geo.addBox(roadX, 0.12f, 0f, 9f, 0.18f, 620f, 0.16f, 0.17f, 0.19f, 0.75f, 0.05f)
        repeat(10) { i ->
            val lane = if (i % 2 == 0) roadX + 2.1f else roadX - 2.1f
            vehicles.add(
                VehicleTrack(
                    startX = lane,
                    startZ = 0f,
                    dirX = 0f,
                    dirZ = if (lane > roadX) 1f else -1f,
                    range = 280f,
                    speed = 14f + rng.nextFloat() * 8f,
                    phase = rng.nextFloat() * 520f,
                    colorR = 0.3f + rng.nextFloat() * 0.6f,
                    colorG = 0.3f + rng.nextFloat() * 0.6f,
                    colorB = 0.3f + rng.nextFloat() * 0.6f,
                    isTruck = false
                )
            )
        }
    }

    private fun buildLighthouse(
        geo: GeometryAccumulator,
        x: Float,
        z: Float,
        env: EnvironmentType,
        custom: CustomEnvironmentConfig
    ): Triple<Float, Float, Float> {
        val gy = TerrainHeightSampler.sampleGroundHeight(env, x, z, custom)
        geo.addCylinder(x, gy, z, 3.8f, 2.9f, 12f, 12, 0.92f, 0.92f, 0.94f, 0.7f, 0.1f)
        geo.addCylinder(x, gy + 12f, z, 2.9f, 2.2f, 10f, 12, 0.85f, 0.20f, 0.18f, 0.7f, 0.1f)
        geo.addCylinder(x, gy + 22f, z, 2.5f, 2.5f, 3.2f, 12, 1.0f, 0.92f, 0.65f, 0.2f, 0.2f, 3.2f)
        geo.addCone(x, gy + 25.2f, z, 2.8f, 2.5f, 12, 0.18f, 0.20f, 0.24f, 0.5f)
        return Triple(x, gy + 23.6f, z)
    }

    private fun buildPierAndBoats(geo: GeometryAccumulator, rng: Random, pierX: Float, pierZ: Float) {
        geo.addBox(pierX - 18f, 1.3f, pierZ, 44f, 0.45f, 6.5f, 0.45f, 0.34f, 0.22f, 0.85f, 0.02f)
        for (px in listOf(pierX - 36f, pierX - 26f, pierX - 16f, pierX - 6f)) {
            geo.addCylinder(px, -1.5f, pierZ - 2.6f, 0.3f, 0.3f, 3.0f, 6, 0.32f, 0.24f, 0.16f, 0.9f)
            geo.addCylinder(px, -1.5f, pierZ + 2.6f, 0.3f, 0.3f, 3.0f, 6, 0.32f, 0.24f, 0.16f, 0.9f)
        }
        // Docked yachts/boats
        repeat(5) { idx ->
            val bx = pierX - 24f - rng.nextFloat() * 45f
            val bz = pierZ + (idx - 2) * 18f
            geo.addBox(bx, 0.45f, bz, 8.5f, 1.4f, 3.2f, 0.92f, 0.93f, 0.96f, 0.25f, 0.2f)
            geo.addBox(bx + 0.5f, 1.6f, bz, 3.8f, 1.2f, 2.4f, 0.22f, 0.28f, 0.38f, 0.2f, 0.6f, 0f, 0.8f)
        }
    }

    private fun buildBeachProps(geo: GeometryAccumulator, rng: Random) {
        repeat(24) {
            val ux = 12f + rng.nextFloat() * 20f
            val uz = (rng.nextFloat() * 2f - 1f) * 150f
            geo.addCylinder(ux, 0.2f, uz, 0.08f, 0.08f, 2.4f, 6, 0.8f, 0.8f, 0.8f)
            val col = listOf(
                Triple(0.95f, 0.30f, 0.25f),
                Triple(0.18f, 0.58f, 0.95f),
                Triple(0.95f, 0.78f, 0.20f)
            )[it % 3]
            geo.addCone(ux, 2.4f, uz, 1.8f, 0.8f, 8, col.first, col.second, col.third, 0.75f)
        }
    }

    private fun buildDirtRoad(geo: GeometryAccumulator, length: Float) {
        geo.addBox(0f, 0.04f, 0f, 6.5f, 0.08f, length * 2f, 0.46f, 0.37f, 0.27f, 0.95f, 0f)
    }

    private fun buildMountainCabins(
        geo: GeometryAccumulator,
        rng: Random,
        env: EnvironmentType,
        custom: CustomEnvironmentConfig,
        count: Int = 12
    ) {
        repeat(count) {
            val x = (rng.nextFloat() * 2f - 1f) * 160f
            val z = (rng.nextFloat() * 2f - 1f) * 160f
            if (abs(x) < 16f && abs(z) < 16f) return@repeat
            val gy = TerrainHeightSampler.sampleGroundHeight(env, x, z, custom)
            if (gy > 26f) return@repeat
            geo.addBox(x, gy + 2.2f, z, 7.5f, 4.4f, 6.2f, 0.46f, 0.30f, 0.18f, 0.88f, 0.02f, 0f, 1.1f)
            geo.addCone(x, gy + 4.4f, z, 5.4f, 3.0f, 4, 0.26f, 0.22f, 0.20f, 0.85f)
        }
    }

    private fun buildCountrysideFarms(
        geo: GeometryAccumulator,
        rng: Random,
        windmills: MutableList<Triple<Float, Float, Float>>,
        env: EnvironmentType,
        custom: CustomEnvironmentConfig
    ) {
        repeat(8) {
            val x = (rng.nextFloat() * 2f - 1f) * 190f
            val z = (rng.nextFloat() * 2f - 1f) * 190f
            if (abs(x) < 24f && abs(z) < 24f) return@repeat
            val gy = TerrainHeightSampler.sampleGroundHeight(env, x, z, custom)
            // Red barn + silver silo
            geo.addBox(x, gy + 3.5f, z, 12f, 7f, 9f, 0.72f, 0.18f, 0.15f, 0.85f, 0.05f)
            geo.addCone(x, gy + 7f, z, 8.2f, 3.8f, 4, 0.30f, 0.30f, 0.32f, 0.7f)
            geo.addCylinder(x + 8.5f, gy, z, 2.2f, 2.2f, 13f, 10, 0.76f, 0.78f, 0.82f, 0.35f, 0.75f)
            geo.addCone(x + 8.5f, gy + 13f, z, 2.3f, 1.8f, 10, 0.78f, 0.80f, 0.84f, 0.35f)
        }
        // Wind turbines (animated spinning blades!)
        val turbineCoords = listOf(-85f to -70f, 75f to -110f, -120f to 85f, 110f to 65f)
        for ((tx, tz) in turbineCoords) {
            val gy = TerrainHeightSampler.sampleGroundHeight(env, tx, tz, custom)
            geo.addCylinder(tx, gy, tz, 1.6f, 0.9f, 36f, 10, 0.92f, 0.93f, 0.95f, 0.4f, 0.3f)
            geo.addBox(tx, gy + 36.2f, tz, 2.2f, 2.2f, 4.5f, 0.92f, 0.93f, 0.95f, 0.4f, 0.3f)
            windmills.add(Triple(tx, gy + 36.2f, tz + 2.4f))
        }
    }

    private fun buildIndustrialComplex(geo: GeometryAccumulator, rng: Random) {
        repeat(24) {
            val x = (rng.nextFloat() * 2f - 1f) * 200f
            val z = (rng.nextFloat() * 2f - 1f) * 200f
            if (abs(x) < 25f && abs(z) < 25f) return@repeat
            if (abs(x % 76f) < 12f || abs(z % 76f) < 12f) return@repeat
            if (it % 3 == 0) {
                // Storage tanks
                geo.addCylinder(x, 0f, z, 6.5f, 6.5f, 14f, 14, 0.74f, 0.76f, 0.78f, 0.4f, 0.7f)
            } else {
                // Warehouse + smokestack
                geo.addBox(x, 6f, z, 22f, 12f, 15f, 0.34f, 0.38f, 0.44f, 0.65f, 0.45f, 0f, 0.6f)
                if (it % 4 == 1) {
                    geo.addCylinder(x + 9f, 0f, z + 6f, 1.8f, 1.2f, 38f, 10, 0.42f, 0.40f, 0.38f, 0.8f, 0.2f)
                    geo.addBox(x + 9f, 38.2f, z + 6f, 0.8f, 0.8f, 0.8f, 1.0f, 0.3f, 0.2f, 0.2f, 0f, 2.8f)
                }
            }
        }
        // Container cranes
        for (cz in listOf(-40f, 40f)) {
            geo.addBox(-88f, 14f, cz, 4f, 28f, 4f, 0.88f, 0.52f, 0.14f, 0.45f, 0.65f)
            geo.addBox(-98f, 27f, cz, 32f, 2.2f, 2.5f, 0.88f, 0.52f, 0.14f, 0.45f, 0.65f)
        }
    }

    private fun buildParkFeatures(
        geo: GeometryAccumulator,
        rng: Random,
        env: EnvironmentType,
        custom: CustomEnvironmentConfig
    ) {
        // Paved walkways & central fountain plaza
        geo.addBox(0f, 0.06f, 0f, 4.5f, 0.1f, 280f, 0.60f, 0.58f, 0.54f, 0.85f)
        geo.addBox(0f, 0.06f, 0f, 280f, 0.1f, 4.5f, 0.60f, 0.58f, 0.54f, 0.85f)
        geo.addCylinder(0f, 0.1f, -35f, 7.5f, 7.5f, 1.2f, 16, 0.68f, 0.68f, 0.70f, 0.7f, 0.1f)
        geo.addCylinder(0f, 1.2f, -35f, 1.2f, 0.6f, 3.8f, 10, 0.82f, 0.86f, 0.92f, 0.3f, 0.2f, 0.5f)
        // Gazebo
        val gz = TerrainHeightSampler.sampleGroundHeight(env, -42f, 24f, custom)
        geo.addCylinder(-42f, gz, 24f, 5f, 5f, 0.5f, 8, 0.62f, 0.58f, 0.52f, 0.8f)
        geo.addCone(-42f, gz + 4.2f, 24f, 5.5f, 3.0f, 8, 0.34f, 0.24f, 0.18f, 0.8f)
    }

    private fun buildAirportComplex(geo: GeometryAccumulator, vehicles: MutableList<VehicleTrack>, rng: Random) {
        // Main 480m Runway along Z
        geo.addBox(-36f, 0.05f, 0f, 34f, 0.10f, 480f, 0.11f, 0.12f, 0.14f, 0.70f, 0.08f)
        // Parallel Taxiway
        geo.addBox(8f, 0.05f, 0f, 16f, 0.10f, 460f, 0.14f, 0.15f, 0.17f, 0.72f, 0.06f)
        // Connectors
        for (cz in listOf(-160f, 0f, 160f)) {
            geo.addBox(-14f, 0.05f, cz, 40f, 0.10f, 14f, 0.13f, 0.14f, 0.16f, 0.72f, 0.06f)
        }
        // Centerline & edge runway lights
        var rz = -225f
        while (rz <= 225f) {
            geo.addBox(-36f, 0.12f, rz, 0.5f, 0.04f, 6.5f, 0.95f, 0.95f, 0.95f, 0.4f, 0f, 1.1f)
            geo.addBox(-52.5f, 0.25f, rz, 0.45f, 0.45f, 0.45f, 1.0f, 0.90f, 0.60f, 0.2f, 0f, 2.8f)
            geo.addBox(-19.5f, 0.25f, rz, 0.45f, 0.45f, 0.45f, 1.0f, 0.90f, 0.60f, 0.2f, 0f, 2.8f)
            // Blue taxiway lights
            geo.addBox(15.5f, 0.25f, rz, 0.35f, 0.35f, 0.35f, 0.20f, 0.55f, 1.0f, 0.2f, 0f, 2.8f)
            rz += 18f
        }
        // Terminal & Hangars
        geo.addBox(55f, 8f, -20f, 34f, 16f, 110f, 0.42f, 0.48f, 0.58f, 0.22f, 0.75f, 0f, 1.2f)
        for (hz in listOf(-130f, 80f, 135f)) {
            geo.addBox(58f, 9f, hz, 36f, 18f, 32f, 0.55f, 0.58f, 0.62f, 0.45f, 0.65f)
        }
        // Air Traffic Control Tower
        geo.addCylinder(48f, 0f, 32f, 4.2f, 3.2f, 44f, 10, 0.72f, 0.74f, 0.78f, 0.65f, 0.2f)
        geo.addCylinder(48f, 44f, 32f, 5.8f, 7.2f, 6.5f, 10, 0.30f, 0.55f, 0.75f, 0.15f, 0.8f, 1.6f)
        geo.addCylinder(48f, 50.5f, 32f, 7.4f, 2.5f, 2.2f, 10, 0.25f, 0.28f, 0.32f, 0.5f, 0.5f)
        geo.addBox(48f, 54.5f, 32f, 0.6f, 4f, 0.6f, 0.9f, 0.2f, 0.2f, 0.2f, 0f, 3.0f)

        // Parked airliners & service trucks
        for (az in listOf(-55f, -15f, 25f)) {
            geo.addCylinder(24f, 2.2f, az, 2.4f, 2.4f, 26f, 10, 0.94f, 0.95f, 0.97f, 0.25f, 0.45f)
            geo.addBox(24f, 2.6f, az + 12f, 28f, 0.4f, 4.5f, 0.88f, 0.90f, 0.94f, 0.25f, 0.55f)
            geo.addBox(24f, 6.2f, az + 24f, 0.5f, 6.5f, 4.5f, 0.18f, 0.52f, 0.95f, 0.3f, 0.3f)
        }
        repeat(8) { i ->
            vehicles.add(
                VehicleTrack(
                    startX = 24f + (i % 2) * 8f,
                    startZ = 0f,
                    dirX = 0f,
                    dirZ = if (i % 2 == 0) 1f else -1f,
                    range = 190f,
                    speed = 9f + rng.nextFloat() * 5f,
                    phase = rng.nextFloat() * 350f,
                    colorR = 0.95f, colorG = 0.75f, colorB = 0.15f,
                    isTruck = true
                )
            )
        }
    }

    private fun buildTreeCluster(
        geo: GeometryAccumulator,
        rng: Random,
        count: Int,
        spread: Float,
        minX: Float,
        palm: Boolean,
        env: EnvironmentType,
        custom: CustomEnvironmentConfig
    ) {
        repeat(count) {
            val x = (rng.nextFloat() * 2f - 1f) * spread
            val z = (rng.nextFloat() * 2f - 1f) * spread
            if (x < minX) return@repeat
            if (abs(x) < 12f && abs(z) < 12f) return@repeat
            val gy = TerrainHeightSampler.sampleGroundHeight(env, x, z, custom)
            if (TerrainHeightSampler.getWaterLevel(env, custom) != null && gy <= 0.3f) return@repeat
            if (env == EnvironmentType.MOUNTAIN && gy > 28f) return@repeat

            val scale = 0.75f + rng.nextFloat() * 0.85f
            if (palm) {
                geo.addCylinder(x, gy, z, 0.26f * scale, 0.16f * scale, 7.5f * scale, 6, 0.44f, 0.34f, 0.24f, 0.9f)
                geo.addCone(x, gy + 7.0f * scale, z, 2.8f * scale, 1.4f * scale, 7, 0.16f, 0.44f, 0.16f, 0.8f)
            } else {
                geo.addCylinder(x, gy, z, 0.32f * scale, 0.20f * scale, 3.2f * scale, 6, 0.34f, 0.23f, 0.15f, 0.92f)
                geo.addCone(x, gy + 2.8f * scale, z, 2.6f * scale, 4.2f * scale, 7, 0.12f, 0.30f + rng.nextFloat() * 0.1f, 0.13f, 0.86f)
                geo.addCone(x, gy + 5.2f * scale, z, 1.9f * scale, 3.5f * scale, 7, 0.14f, 0.34f + rng.nextFloat() * 0.1f, 0.14f, 0.86f)
            }
        }
    }

    /**
     * Builds the 3D quadcopter geometry for both Chase Camera & 3D Drone Collection Preview.
     */
    fun buildDroneModel(model: DroneModel, custom: DroneCustomization): DroneMeshParts {
        val bodyGeo = GeometryAccumulator()
        val br = ((custom.bodyColorHex shr 16) and 0xFF) / 255f
        val bg = ((custom.bodyColorHex shr 8) and 0xFF) / 255f
        val bb = (custom.bodyColorHex and 0xFF) / 255f

        val ar = ((custom.accentColorHex shr 16) and 0xFF) / 255f
        val ag = ((custom.accentColorHex shr 8) and 0xFF) / 255f
        val ab = (custom.accentColorHex and 0xFF) / 255f

        val scale = when (model.bodyShape) {
            DroneBodyShape.COMPACT_FOLDABLE -> 0.85f
            DroneBodyShape.PRO_QUAD -> 1.0f
            DroneBodyShape.FPV_RACER -> 0.90f
            DroneBodyShape.CINEMA_HEAVY -> 1.32f
            DroneBodyShape.INDUSTRIAL_SURVEY -> 1.24f
        }

        // Central fuselage & canopy
        bodyGeo.addBox(0f, 0f, 0f, 0.38f * scale, 0.14f * scale, 0.72f * scale, br, bg, bb, 0.32f, 0.45f)
        bodyGeo.addBox(0f, 0.08f * scale, -0.04f * scale, 0.28f * scale, 0.09f * scale, 0.46f * scale, br * 1.15f, bg * 1.15f, bb * 1.15f, 0.24f, 0.55f)
        // Accent stripe + battery indicator LED
        bodyGeo.addBox(0f, 0.13f * scale, 0.02f * scale, 0.08f * scale, 0.02f * scale, 0.28f * scale, ar, ag, ab, 0.2f, 0.2f, 2.2f)

        // Gimbal & Camera pod under nose
        val gx = 0f
        val gy = -0.10f * scale
        val gz = -0.32f * scale
        bodyGeo.addBox(gx, gy, gz, 0.14f * scale, 0.12f * scale, 0.16f * scale, 0.12f, 0.14f, 0.17f, 0.3f, 0.7f)
        bodyGeo.addCylinder(gx, gy - 0.03f * scale, gz - 0.06f * scale, 0.055f * scale, 0.055f * scale, 0.06f * scale, 12, 0.08f, 0.10f, 0.14f, 0.12f, 0.9f)

        // 4 Arms, Motor Bells & Navigation LEDs
        val armX = 0.48f * scale
        val armZ = 0.44f * scale
        val offsets = listOf(
            Triple(-armX, 0.04f * scale, -armZ),
            Triple(armX, 0.04f * scale, -armZ),
            Triple(-armX, 0.02f * scale, armZ),
            Triple(armX, 0.02f * scale, armZ)
        )
        offsets.forEachIndexed { idx, (mx, my, mz) ->
            // Diagonal arm beam approximated with stepped segments
            val steps = 5
            for (s in 1..steps) {
                val t = s / steps.toFloat()
                bodyGeo.addBox(mx * t, my * t, mz * t, 0.09f * scale, 0.045f * scale, 0.09f * scale, br * 0.9f, bg * 0.9f, bb * 0.9f, 0.35f, 0.5f)
            }
            // Motor bell
            bodyGeo.addCylinder(mx, my - 0.02f * scale, mz, 0.065f * scale, 0.065f * scale, 0.09f * scale, 12, 0.18f, 0.20f, 0.24f, 0.22f, 0.85f)
            // Front red/blue, rear green nav LED
            val isFront = idx < 2
            bodyGeo.addBox(
                mx, my - 0.03f * scale, mz,
                0.05f * scale, 0.025f * scale, 0.05f * scale,
                if (isFront) ar else 0.18f,
                if (isFront) ag else 0.95f,
                if (isFront) ab else 0.38f,
                0.2f, 0f, 2.8f
            )
        }

        // Landing skids for heavy cinema & industrial drones
        if (model.bodyShape == DroneBodyShape.CINEMA_HEAVY || model.bodyShape == DroneBodyShape.INDUSTRIAL_SURVEY) {
            bodyGeo.addBox(-0.24f * scale, -0.22f * scale, 0f, 0.03f * scale, 0.03f * scale, 0.62f * scale, 0.18f, 0.20f, 0.24f, 0.4f, 0.7f)
            bodyGeo.addBox(0.24f * scale, -0.22f * scale, 0f, 0.03f * scale, 0.03f * scale, 0.62f * scale, 0.18f, 0.20f, 0.24f, 0.4f, 0.7f)
            bodyGeo.addBox(-0.22f * scale, -0.11f * scale, 0f, 0.03f * scale, 0.22f * scale, 0.04f * scale, 0.18f, 0.20f, 0.24f, 0.4f, 0.7f)
            bodyGeo.addBox(0.22f * scale, -0.11f * scale, 0f, 0.03f * scale, 0.22f * scale, 0.04f * scale, 0.18f, 0.20f, 0.24f, 0.4f, 0.7f)
        }

        // Single Rotor Blade Pair centered at (0,0,0) (instanced/drawn at each motorOffset with rotation!)
        val rotorGeo = GeometryAccumulator()
        val bladeLen = 0.36f * scale
        rotorGeo.addBox(0f, 0f, 0f, bladeLen * 2f, 0.01f * scale, 0.045f * scale, 0.12f, 0.14f, 0.18f, 0.25f, 0.4f)
        rotorGeo.addBox(bladeLen * 0.94f, 0f, 0f, 0.045f * scale, 0.012f * scale, 0.045f * scale, ar, ag, ab, 0.2f, 0.1f, 1.5f)
        rotorGeo.addBox(-bladeLen * 0.94f, 0f, 0f, 0.045f * scale, 0.012f * scale, 0.045f * scale, ar, ag, ab, 0.2f, 0.1f, 1.5f)

        return DroneMeshParts(
            bodyVertices = bodyGeo.toVertexArray(),
            bodyIndices = bodyGeo.toIndexArray(),
            rotorVertices = rotorGeo.toVertexArray(),
            rotorIndices = rotorGeo.toIndexArray(),
            rotorOffsets = offsets.map { Triple(it.first, it.second + 0.08f * scale, it.third) },
            gimbalOffset = Triple(gx, gy, gz)
        )
    }
}
