package com.example.ui.gl

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.core.AsteroidBody
import com.example.core.BattleFleet
import com.example.core.BattleVisualEvent
import com.example.core.ExoplanetPreset
import com.example.core.ExplorationStatus
import com.example.core.GraphicsQuality
import com.example.core.PlanetData
import com.example.core.SpaceProbe
import com.example.core.SpaceStation
import com.example.core.StarData
import com.example.core.StarPreset
import com.example.core.StationModuleType
import com.example.core.WeatherState
import com.example.ui.components.ProceduralGlobeRenderer
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class SpaceRenderSnapshot(
    val star: StarData = StarData(),
    val planets: List<PlanetData> = emptyList(),
    val asteroids: List<AsteroidBody> = emptyList(),
    val stations: List<SpaceStation> = emptyList(),
    val probes: List<SpaceProbe> = emptyList(),
    val fleets: List<BattleFleet> = emptyList(),
    val battleEvents: List<BattleVisualEvent> = emptyList(),
    val dysonSegments: Int = 0,
    val selectedBodyId: String = "",
    val selectedAsteroidId: String? = null,
    val selectedFleetId: String? = null,
    val weather: WeatherState = WeatherState(0.35f, 0f, 0, 0f, 0f, 0f, 0f, 0f, 0.2f, "Calma", 0),
    val graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM,
    val revision: Int = 0,
    val isPaused: Boolean = false,
    val simSpeedMultiplier: Float = 1f,
    val cameraZoom: Float = 1.0f,
    val cameraYawDeg: Float = -18f,
    val cameraPitchDeg: Float = 18f,
    val panWorldX: Float = 0f,
    val panWorldZ: Float = 0f,
    val safeNdcCenterX: Float = 0.16f,
    val safeNdcCenterY: Float = 0.0f
)

data class ProjectedBodyTarget(
    val id: String,
    val kind: String, // "PLANET", "ASTEROID", "FLEET"
    val label: String,
    val subLabel: String,
    val screenX: Float,
    val screenY: Float,
    val radiusPx: Float,
    val isSelected: Boolean,
    val isHostile: Boolean,
    val isSignalOnly: Boolean,
    val isUnknown: Boolean,
    val isPlayerControlled: Boolean
)

private class PendingPlanetTextures(
    val signature: String,
    val albedoRgba: ByteBuffer,
    val nightCloudRgba: ByteBuffer,
    val atmPresence: Float,
    val sunIntensity: Float,
    val frozen: Float,
    val atmR: Float,
    val atmG: Float,
    val atmB: Float,
    val starR: Float,
    val starG: Float,
    val starB: Float,
    val cloudR: Float,
    val cloudG: Float,
    val cloudB: Float,
    val hasClouds: Boolean
)

private class GlPlanetTextureHandle(
    var signature: String = "",
    var albedoTexId: Int = 0,
    var nightTexId: Int = 0,
    var atmPresence: Float = 0.25f,
    var sunIntensity: Float = 1f,
    var frozen: Float = 0f,
    var atmR: Float = 0.22f,
    var atmG: Float = 0.74f,
    var atmB: Float = 0.97f,
    var starR: Float = 1f,
    var starG: Float = 0.95f,
    var starB: Float = 0.88f,
    var cloudR: Float = 0.98f,
    var cloudG: Float = 0.99f,
    var cloudB: Float = 1f,
    var hasClouds: Boolean = true
)

/**
 * Renderizador 3D real en OpenGL ES 2.0 para todo Astra Imperium:
 * - Planetas 3D esféricos con texturas procedurales, océano especular, luces nocturnas, nubes 3D y atmósfera Fresnel.
 * - Anillos 3D con sombra cónica planetaria, lunas naturales/sintéticas y estaciones modulares 3D.
 * - Asteroides rocosos 3D, estrella central turbulenta, Anillo de Dyson de 12 arcos 3D y combates entre flotas 3D.
 */
class SpaceGlRenderer(
    private val onProjectedTargets: (List<ProjectedBodyTarget>) -> Unit
) : GLSurfaceView.Renderer {

    @Volatile
    private var snapshot = SpaceRenderSnapshot()

    fun updateSnapshot(newSnapshot: SpaceRenderSnapshot) {
        snapshot = newSnapshot
        scheduleMissingPlanetTextures(newSnapshot)
    }

    private val texExecutor = Executors.newSingleThreadExecutor()
    private val pendingTextures = ConcurrentHashMap<String, PendingPlanetTextures>()
    private val requestedSigs = ConcurrentHashMap<String, String>()
    private val glPlanetTextures = HashMap<String, GlPlanetTextureHandle>()

    private lateinit var shaders: SpaceGlShaders
    private lateinit var sphereHi: GlMesh
    private lateinit var sphereLo: GlMesh
    private lateinit var ringMesh: GlMesh
    private lateinit var torusArcMesh: GlMesh
    private lateinit var fullTorusMesh: GlMesh
    private lateinit var boxMesh: GlMesh
    private lateinit var hullSmall: GlMesh
    private lateinit var hullCapital: GlMesh
    private lateinit var orbitLines: GlMesh
    private val asteroidMeshes = mutableListOf<GlMesh>()

    private var starfieldBuf: FloatBuffer? = null
    private var starfieldCount = 0
    private val beltRocks: List<Triple<Float, Float, Float>> = buildBeltRocks()
    private var lineVertBuf: FloatBuffer = ByteBuffer.allocateDirect(6 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val tempVec4 = FloatArray(4)
    private val outVec4 = FloatArray(4)

    private var viewportW = 1
    private var viewportH = 1
    private var lastFrameNanos = 0L
    private var simTimeSec = 0f
    private var spinTimeSec = 0f
    private var frameCounter = 0

    private var maxPointSize = 3.0f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.015f, 0.031f, 0.070f, 1.0f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        val range = FloatArray(2)
        GLES20.glGetFloatv(GLES20.GL_ALIASED_POINT_SIZE_RANGE, range, 0)
        maxPointSize = range[1].coerceIn(1.0f, 4.0f)

        shaders = SpaceGlShaders()
        sphereHi = SpaceGlMeshes.createUvSphere(stacks = 38, slices = 56)
        sphereLo = SpaceGlMeshes.createUvSphere(stacks = 18, slices = 26)
        ringMesh = SpaceGlMeshes.createAnnulus(innerR = 1.22f, outerR = 2.24f, segments = 96)
        torusArcMesh = SpaceGlMeshes.createTorusArc(majorR = 1.0f, tubeR = 0.042f, tubularSegs = 28, radialSegs = 8, sweepRad = (PI / 7.2).toFloat())
        fullTorusMesh = SpaceGlMeshes.createTorusArc(majorR = 1.0f, tubeR = 0.036f, tubularSegs = 48, radialSegs = 8, sweepRad = (2.0 * PI).toFloat())
        boxMesh = SpaceGlMeshes.createUnitBox()
        hullSmall = SpaceGlMeshes.createSpacecraftHull(isCapital = false)
        hullCapital = SpaceGlMeshes.createSpacecraftHull(isCapital = true)
        orbitLines = SpaceGlMeshes.createOrbitRingLines(96)
        asteroidMeshes.clear()
        for (i in 0 until 6) asteroidMeshes.add(SpaceGlMeshes.createAsteroid(i + 1))

        buildStarfield()
        glPlanetTextures.clear()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportW = width.coerceAtLeast(1)
        viewportH = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewportW, viewportH)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        if (lastFrameNanos != 0L) {
            val dt = ((now - lastFrameNanos) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.05f)
            simTimeSec += dt
            val speedFactor = if (snapshot.isPaused) 0.16f else (0.55f + snapshot.simSpeedMultiplier * 0.45f)
            spinTimeSec += dt * speedFactor
        }
        lastFrameNanos = now
        frameCounter++

        drainPendingTextures()
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val snap = snapshot
        val planets = snap.planets
        val zoom = snap.cameraZoom.coerceIn(0.20f, 2.20f)
        val starPos = floatArrayOf(0f, 0f, 0f)
        val (starR, starG, starB) = starRgb(snap.star)

        // Posiciones 3D deterministas de los planetas en sus órbitas
        val planetWorldPos = HashMap<String, FloatArray>(planets.size)
        planets.forEachIndexed { idx, p ->
            val orbitR = planetOrbitRadius(idx, planets.size)
            val ang = planetOrbitAngle(idx, planets.size)
            val y = sin(idx * 1.15f) * 0.25f
            planetWorldPos[p.id] = floatArrayOf(cos(ang) * orbitR, y, sin(ang) * orbitR)
        }
        val beltRadius = planetOrbitRadius(maxOf(2, planets.size - 1), planets.size) + 4.4f
        val asteroidWorldPos = HashMap<String, FloatArray>(snap.asteroids.size)
        snap.asteroids.forEach { ast ->
            val ang = ast.angleRad.toFloat()
            asteroidWorldPos[ast.id] = floatArrayOf(cos(ang) * beltRadius, sin(ang * 2f) * 0.28f, sin(ang) * beltRadius)
        }

        // Cámara 3D continua: interpola objetivo hacia planeta enfocado al acercar zoom
        val focusBlend = ((zoom - 0.38f) / 0.34f).coerceIn(0f, 1f)
        val selPlanet = planets.firstOrNull { it.id == snap.selectedBodyId } ?: planets.firstOrNull()
        val selPPos = selPlanet?.let { planetWorldPos[it.id] } ?: floatArrayOf(0f, 0f, 0f)
        val selAstPos = snap.selectedAsteroidId?.let { asteroidWorldPos[it] }
        val focusPt = if (selAstPos != null && zoom > 0.6f) selAstPos else selPPos

        val targetX = focusPt[0] * focusBlend + snap.panWorldX * (1f - focusBlend * 0.6f)
        val targetY = focusPt[1] * focusBlend
        val targetZ = focusPt[2] * focusBlend + snap.panWorldZ * (1f - focusBlend * 0.6f)

        val focusR = selPlanet?.let { planetRadius(it) } ?: 1.3f
        val closeDist = focusR * 3.35f / zoom.coerceAtLeast(0.55f)
        val systemDist = 11.2f / zoom.coerceAtLeast(0.20f)
        val camDist = (systemDist * (1f - focusBlend) + closeDist * focusBlend).coerceIn(2.6f, 68f)

        val yawRad = Math.toRadians(snap.cameraYawDeg.toDouble()).toFloat()
        val pitchRad = Math.toRadians(snap.cameraPitchDeg.coerceIn(4f, 68f).toDouble()).toFloat()
        val camX = targetX + camDist * cos(pitchRad) * sin(yawRad)
        val camY = targetY + camDist * sin(pitchRad)
        val camZ = targetZ + camDist * cos(pitchRad) * cos(yawRad)

        val aspect = viewportW.toFloat() / viewportH.toFloat()
        Matrix.perspectiveM(projMatrix, 0, 42f, aspect, 0.25f, 260f)
        // Centrado seguro para no quedar oculto bajo el panel izquierdo ni el banner superior
        projMatrix[8] = -snap.safeNdcCenterX
        projMatrix[9] = -snap.safeNdcCenterY

        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, targetX, targetY, targetZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        // 1. Campo estelar 3D profundo
        drawStarfield(camX, camY, camZ)

        // 2. Órbitas 3D del sistema y cinturón de asteroides
        if (zoom < 0.92f) {
            val orbAlpha = ((0.92f - zoom) / 0.5f).coerceIn(0.08f, 0.30f)
            planets.forEachIndexed { idx, _ ->
                val r = planetOrbitRadius(idx, planets.size)
                drawOrbitCircle(0f, sin(idx * 1.15f) * 0.25f, 0f, r, 0.22f, 0.74f, 0.97f, orbAlpha)
            }
            drawOrbitCircle(0f, 0f, 0f, beltRadius, 0.96f, 0.62f, 0.04f, orbAlpha * 0.85f)
        }

        // 3. Estrella central 3D + Anillo de Dyson 3D de 12 segmentos
        drawCentralStarAndDyson(snap.star, snap.dysonSegments, starR, starG, starB, camX, camY, camZ)

        // 4. Cinturón decorativo de rocas espaciales + asteroides colonizables 3D
        drawDecorativeBelt(beltRadius, starPos, camX, camY, camZ)
        val targets = ArrayList<ProjectedBodyTarget>(planets.size + snap.asteroids.size + snap.fleets.size)
        for (ast in snap.asteroids) {
            val pos = asteroidWorldPos[ast.id] ?: continue
            val isSel = ast.id == snap.selectedAsteroidId
            drawAsteroid3D(ast, pos, isSel, starPos, camX, camY, camZ)
            val explored = ast.explorationStatus == ExplorationStatus.EXPLORED.id
            projectPoint(pos[0], pos[1], pos[2])?.let { (sx, sy) ->
                val sub = if (ast.colonyLevel > 0) "Mina Nv.${ast.colonyLevel} · Bat.${ast.defenseBatteries}" else "Asteroide"
                targets.add(
                    ProjectedBodyTarget(
                        id = ast.id,
                        kind = "ASTEROID",
                        label = if (explored) ast.name else "? Asteroide",
                        subLabel = sub,
                        screenX = sx,
                        screenY = sy,
                        radiusPx = 28f,
                        isSelected = isSel,
                        isHostile = ast.ownerPlanetId.isNotBlank() && planets.none { it.id == ast.ownerPlanetId && it.isPlayerControlled },
                        isSignalOnly = ast.explorationStatus == ExplorationStatus.RADIO_SIGNAL.id,
                        isUnknown = ast.explorationStatus == ExplorationStatus.UNKNOWN.id,
                        isPlayerControlled = ast.ownerPlanetId.isNotBlank() && planets.any { it.id == ast.ownerPlanetId && it.isPlayerControlled }
                    )
                )
            }
        }

        // 5. Planetas 3D, nubes, atmósferas, anillos, lunas y estaciones modulares
        for (p in planets) {
            val pos = planetWorldPos[p.id] ?: continue
            val isSel = p.id == snap.selectedBodyId
            val pRadius = planetRadius(p)
            val exp = ExplorationStatus.fromId(p.explorationStatus)
            val isFogged = exp == ExplorationStatus.UNKNOWN && !p.isPlayerControlled

            drawPlanet3D(p, pos, pRadius, isSel, isFogged, exp, starPos, camX, camY, camZ)

            if (!isFogged) {
                drawMoons3D(p, pos, pRadius, starPos, camX, camY, camZ)
                drawStations3D(p, snap.stations.filter { it.hostBodyId == p.id }, pos, pRadius, starPos, camX, camY, camZ)
            }

            projectPoint(pos[0], pos[1], pos[2])?.let { (sx, sy) ->
                val edgePt = projectPoint(pos[0] + pRadius, pos[1], pos[2])
                val rPx = if (edgePt != null) sqrt((edgePt.first - sx) * (edgePt.first - sx) + (edgePt.second - sy) * (edgePt.second - sy)).coerceIn(20f, 340f) else 40f
                val sub = when {
                    isFogged -> "Sector sin explorar"
                    exp == ExplorationStatus.RADIO_SIGNAL -> "Señal detectada"
                    p.diplomacyState == "WAR" -> "En guerra · Ép.${p.civRank}"
                    else -> "Época ${p.civRank}"
                }
                targets.add(
                    ProjectedBodyTarget(
                        id = p.id,
                        kind = "PLANET",
                        label = if (isFogged) "? Desconocido" else p.name,
                        subLabel = sub,
                        screenX = sx,
                        screenY = sy,
                        radiusPx = rPx,
                        isSelected = isSel,
                        isHostile = p.diplomacyState == "WAR",
                        isSignalOnly = exp == ExplorationStatus.RADIO_SIGNAL,
                        isUnknown = isFogged,
                        isPlayerControlled = p.isPlayerControlled
                    )
                )
            }
        }

        // 6. Sondas físicas 3D y flotas 3D en combate en vivo
        drawProbes3D(snap.probes, planetWorldPos, asteroidWorldPos, starPos, camX, camY, camZ)
        drawFleetsAndCombat3D(snap.fleets, snap.battleEvents, planets, planetWorldPos, snap.selectedFleetId, starPos, camX, camY, camZ, targets)

        if (frameCounter % 2 == 0) {
            onProjectedTargets(targets)
        }
    }

    private fun drawStarfield(camX: Float, camY: Float, camZ: Float) {
        val buf = starfieldBuf ?: return
        shaders.starfieldProgram.use()
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, camX, camY, camZ)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(shaders.starfieldProgram.loc("uMvp"), 1, false, mvpMatrix, 0)
        GLES20.glUniform1f(shaders.starfieldProgram.loc("uPointSize"), maxPointSize.coerceAtMost(2.6f))
        GLES20.glUniform4f(shaders.starfieldProgram.loc("uColor"), 0.85f, 0.92f, 1.0f, 0.82f)
        buf.position(0)
        GLES20.glEnableVertexAttribArray(shaders.starfieldProgram.aPos)
        GLES20.glVertexAttribPointer(shaders.starfieldProgram.aPos, 3, GLES20.GL_FLOAT, false, 12, buf)
        GLES20.glDepthMask(false)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, starfieldCount)
        GLES20.glDepthMask(true)
        GLES20.glDisableVertexAttribArray(shaders.starfieldProgram.aPos)
    }

    private fun drawCentralStarAndDyson(
        star: StarData,
        dysonSegments: Int,
        sr: Float,
        sg: Float,
        sb: Float,
        camX: Float,
        camY: Float,
        camZ: Float
    ) {
        val sRad = when (star.starType) {
            StarPreset.BLUE.id -> 2.85f
            StarPreset.RED.id -> 2.35f
            StarPreset.OFF.id -> 1.45f
            else -> 2.55f
        }
        shaders.starProgram.use()
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.scaleM(modelMatrix, 0, sRad, sRad, sRad)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(shaders.starProgram.loc("uMvp"), 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(shaders.starProgram.loc("uModel"), 1, false, modelMatrix, 0)
        GLES20.glUniform3f(shaders.starProgram.loc("uCamPos"), camX, camY, camZ)
        GLES20.glUniform3f(shaders.starProgram.loc("uStarColor"), sr, sg, sb)
        GLES20.glUniform3f(shaders.starProgram.loc("uCoreColor"), 1.0f, 0.98f, 0.90f)
        GLES20.glUniform1f(shaders.starProgram.loc("uTime"), simTimeSec)
        sphereHi.bindAttributes(shaders.starProgram.aPos, shaders.starProgram.aNormal, shaders.starProgram.aUv)
        sphereHi.draw()
        sphereHi.unbindAttributes(shaders.starProgram.aPos, shaders.starProgram.aNormal, shaders.starProgram.aUv)

        // Corona solar aditiva
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        GLES20.glDepthMask(false)
        shaders.atmosphereProgram.use()
        Matrix.setIdentityM(modelMatrix, 0)
        val glowR = sRad * (1.28f + 0.04f * sin(simTimeSec * 2.1f))
        Matrix.scaleM(modelMatrix, 0, glowR, glowR, glowR)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(shaders.atmosphereProgram.loc("uMvp"), 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(shaders.atmosphereProgram.loc("uModel"), 1, false, modelMatrix, 0)
        GLES20.glUniform3f(shaders.atmosphereProgram.loc("uCamPos"), camX, camY, camZ)
        GLES20.glUniform3f(shaders.atmosphereProgram.loc("uAtmColor"), sr, sg * 0.85f, sb * 0.72f)
        GLES20.glUniform1f(shaders.atmosphereProgram.loc("uAlphaScale"), 0.58f)
        sphereLo.bindAttributes(shaders.atmosphereProgram.aPos, shaders.atmosphereProgram.aNormal, -1)
        sphereLo.draw()
        sphereLo.unbindAttributes(shaders.atmosphereProgram.aPos, shaders.atmosphereProgram.aNormal, -1)
        GLES20.glDepthMask(true)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        // Anillo de Dyson 3D progresivo (1..12 tramos)
        if (dysonSegments > 0) {
            val dysonR = sRad * 1.48f
            val count = dysonSegments.coerceIn(1, 12)
            for (seg in 0 until count) {
                val deg = seg * 30f + spinTimeSec * 9f
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.rotateM(modelMatrix, 0, 14f, 1f, 0f, 0.3f)
                Matrix.rotateM(modelMatrix, 0, deg, 0f, 1f, 0f)
                Matrix.scaleM(modelMatrix, 0, dysonR, dysonR * 1.8f, dysonR)
                drawLitSolid(
                    torusArcMesh,
                    starPos = floatArrayOf(0f, 0f, 0f),
                    camX = camX, camY = camY, camZ = camZ,
                    r = 0.96f, g = 0.72f, b = 0.24f,
                    er = 0.14f, eg = 0.52f, eb = 0.68f,
                    metallic = 0.9f
                )
            }
        }
    }

    private fun drawPlanet3D(
        p: PlanetData,
        pos: FloatArray,
        radius: Float,
        isSelected: Boolean,
        isFogged: Boolean,
        exp: ExplorationStatus,
        starPos: FloatArray,
        camX: Float,
        camY: Float,
        camZ: Float
    ) {
        val handle = ensureGlTextureHandle(p.id)
        val spinDeg = ((spinTimeSec * 14f) + (p.id.hashCode() % 360)) % 360f

        // 1. Esfera planetaria 3D
        shaders.planetProgram.use()
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, pos[0], pos[1], pos[2])
        Matrix.rotateM(modelMatrix, 0, 8f, 0f, 0f, 1f)
        Matrix.rotateM(modelMatrix, 0, spinDeg, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, radius, radius, radius)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(shaders.planetProgram.loc("uMvp"), 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(shaders.planetProgram.loc("uModel"), 1, false, modelMatrix, 0)
        GLES20.glUniform3f(shaders.planetProgram.loc("uStarPos"), starPos[0], starPos[1], starPos[2])
        GLES20.glUniform3f(shaders.planetProgram.loc("uCamPos"), camX, camY, camZ)
        GLES20.glUniform3f(shaders.planetProgram.loc("uStarColor"), handle.starR, handle.starG, handle.starB)
        GLES20.glUniform3f(shaders.planetProgram.loc("uAtmColor"), handle.atmR, handle.atmG, handle.atmB)
        GLES20.glUniform1f(shaders.planetProgram.loc("uAtmPresence"), handle.atmPresence)
        GLES20.glUniform1f(shaders.planetProgram.loc("uSunIntensity"), handle.sunIntensity)
        GLES20.glUniform1f(shaders.planetProgram.loc("uFrozen"), handle.frozen)
        GLES20.glUniform1f(shaders.planetProgram.loc("uUnknownFog"), if (isFogged) 1f else 0f)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, handle.albedoTexId)
        GLES20.glUniform1i(shaders.planetProgram.loc("uAlbedoTex"), 0)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, handle.nightTexId)
        GLES20.glUniform1i(shaders.planetProgram.loc("uNightTex"), 1)

        sphereHi.bindAttributes(shaders.planetProgram.aPos, shaders.planetProgram.aNormal, shaders.planetProgram.aUv)
        sphereHi.draw()
        sphereHi.unbindAttributes(shaders.planetProgram.aPos, shaders.planetProgram.aNormal, shaders.planetProgram.aUv)

        if (!isFogged) {
            // 2. Capa 3D independiente de nubes
            if (handle.hasClouds) {
                shaders.cloudProgram.use()
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, pos[0], pos[1], pos[2])
                Matrix.rotateM(modelMatrix, 0, 8f, 0f, 0f, 1f)
                Matrix.rotateM(modelMatrix, 0, spinDeg, 0f, 1f, 0f)
                val clR = radius * 1.022f
                Matrix.scaleM(modelMatrix, 0, clR, clR, clR)
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

                GLES20.glUniformMatrix4fv(shaders.cloudProgram.loc("uMvp"), 1, false, mvpMatrix, 0)
                GLES20.glUniformMatrix4fv(shaders.cloudProgram.loc("uModel"), 1, false, modelMatrix, 0)
                GLES20.glUniform3f(shaders.cloudProgram.loc("uStarPos"), starPos[0], starPos[1], starPos[2])
                GLES20.glUniform3f(shaders.cloudProgram.loc("uCamPos"), camX, camY, camZ)
                GLES20.glUniform3f(shaders.cloudProgram.loc("uStarColor"), handle.starR, handle.starG, handle.starB)
                GLES20.glUniform3f(shaders.cloudProgram.loc("uCloudTint"), handle.cloudR, handle.cloudG, handle.cloudB)
                GLES20.glUniform1f(shaders.cloudProgram.loc("uSunIntensity"), handle.sunIntensity)
                GLES20.glUniform1f(shaders.cloudProgram.loc("uCloudSpin"), (spinTimeSec * 0.012f) % 1f)

                GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, handle.nightTexId)
                GLES20.glUniform1i(shaders.cloudProgram.loc("uNightTex"), 1)

                sphereHi.bindAttributes(shaders.cloudProgram.aPos, shaders.cloudProgram.aNormal, shaders.cloudProgram.aUv)
                sphereHi.draw()
                sphereHi.unbindAttributes(shaders.cloudProgram.aPos, shaders.cloudProgram.aNormal, shaders.cloudProgram.aUv)
            }

            // 3. Halo atmosférico Fresnel en 3D
            if (handle.atmPresence > 0.08f) {
                GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
                GLES20.glDepthMask(false)
                shaders.atmosphereProgram.use()
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, pos[0], pos[1], pos[2])
                val atmR = radius * 1.12f
                Matrix.scaleM(modelMatrix, 0, atmR, atmR, atmR)
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                GLES20.glUniformMatrix4fv(shaders.atmosphereProgram.loc("uMvp"), 1, false, mvpMatrix, 0)
                GLES20.glUniformMatrix4fv(shaders.atmosphereProgram.loc("uModel"), 1, false, modelMatrix, 0)
                GLES20.glUniform3f(shaders.atmosphereProgram.loc("uCamPos"), camX, camY, camZ)
                GLES20.glUniform3f(shaders.atmosphereProgram.loc("uAtmColor"), handle.atmR, handle.atmG, handle.atmB)
                GLES20.glUniform1f(shaders.atmosphereProgram.loc("uAlphaScale"), handle.atmPresence * 0.55f)
                sphereLo.bindAttributes(shaders.atmosphereProgram.aPos, shaders.atmosphereProgram.aNormal, -1)
                sphereLo.draw()
                sphereLo.unbindAttributes(shaders.atmosphereProgram.aPos, shaders.atmosphereProgram.aNormal, -1)
                GLES20.glDepthMask(true)
                GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            }

            // 4. Anillos planetarios 3D con División de Cassini y sombra real del planeta
            if (p.hasRings) {
                shaders.ringProgram.use()
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, pos[0], pos[1], pos[2])
                Matrix.rotateM(modelMatrix, 0, -16f, 0f, 0f, 1f)
                Matrix.rotateM(modelMatrix, 0, 12f, 1f, 0f, 0f)
                Matrix.scaleM(modelMatrix, 0, radius, radius, radius)
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

                val isIce = p.exoplanetType == ExoplanetPreset.ICE.id
                GLES20.glUniformMatrix4fv(shaders.ringProgram.loc("uMvp"), 1, false, mvpMatrix, 0)
                GLES20.glUniformMatrix4fv(shaders.ringProgram.loc("uModel"), 1, false, modelMatrix, 0)
                GLES20.glUniform3f(shaders.ringProgram.loc("uPlanetCenter"), pos[0], pos[1], pos[2])
                GLES20.glUniform3f(shaders.ringProgram.loc("uStarPos"), starPos[0], starPos[1], starPos[2])
                GLES20.glUniform3f(shaders.ringProgram.loc("uRingColorA"), if (isIce) 0.84f else 0.90f, if (isIce) 0.93f else 0.78f, if (isIce) 1.0f else 0.62f)
                GLES20.glUniform3f(shaders.ringProgram.loc("uRingColorB"), if (isIce) 0.52f else 0.62f, if (isIce) 0.68f else 0.48f, if (isIce) 0.86f else 0.36f)
                GLES20.glUniform3f(shaders.ringProgram.loc("uStarColor"), handle.starR, handle.starG, handle.starB)
                GLES20.glUniform1f(shaders.ringProgram.loc("uPlanetRadius"), radius)
                GLES20.glUniform1f(shaders.ringProgram.loc("uSeed"), (p.name.hashCode() and 0x7F) * 0.25f)

                ringMesh.bindAttributes(shaders.ringProgram.aPos, -1, shaders.ringProgram.aUv)
                ringMesh.draw()
                ringMesh.unbindAttributes(shaders.ringProgram.aPos, -1, shaders.ringProgram.aUv)
            }
        }

        // Halo de selección o señal de radio en órbita
        if (isSelected || exp == ExplorationStatus.RADIO_SIGNAL || p.diplomacyState == "WAR") {
            val selCol = when {
                exp == ExplorationStatus.RADIO_SIGNAL -> floatArrayOf(0.65f, 0.54f, 0.98f, 0.75f)
                p.diplomacyState == "WAR" -> floatArrayOf(0.95f, 0.25f, 0.35f, 0.82f)
                isSelected -> floatArrayOf(0.22f, 0.74f, 0.97f, 0.85f)
                else -> floatArrayOf(0.20f, 0.82f, 0.60f, 0.45f)
            }
            drawOrbitCircle(pos[0], pos[1], pos[2], radius * 1.44f, selCol[0], selCol[1], selCol[2], selCol[3])
        }
    }

    private fun drawMoons3D(
        p: PlanetData,
        planetPos: FloatArray,
        planetR: Float,
        starPos: FloatArray,
        camX: Float,
        camY: Float,
        camZ: Float
    ) {
        val moons = p.moonColonies.filter { !it.destroyed }
        val total = maxOf(p.moonCount.coerceIn(0, 4), moons.size)
        for (mIdx in 0 until total) {
            val colony = moons.getOrNull(mIdx)
            val isSyn = colony?.isSynthetic == true
            val orbitR = planetR * (if (p.hasRings) (2.58f + mIdx * 0.48f) else (1.88f + mIdx * 0.40f))
            val ang = spinTimeSec * (0.42f + mIdx * 0.14f) + mIdx * 1.9f + (p.id.hashCode() and 0xF) * 0.2f
            val mx = planetPos[0] + cos(ang) * orbitR
            val my = planetPos[1] + sin(ang * 1.3f + mIdx) * planetR * (if (p.hasRings) 0.28f else 0.18f)
            val mz = planetPos[2] + sin(ang) * orbitR
            val mR = (planetR * (if (isSyn) 0.16f else 0.14f)).coerceIn(0.10f, 0.26f)

            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, mx, my, mz)
            Matrix.rotateM(modelMatrix, 0, spinTimeSec * 22f + mIdx * 40f, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, mR, mR, mR)
            if (isSyn) {
                drawLitSolid(sphereLo, starPos, camX, camY, camZ, 0.56f, 0.72f, 0.84f, 0.08f, 0.30f, 0.42f, 0.88f)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, mx, my, mz)
                Matrix.rotateM(modelMatrix, 0, 24f, 1f, 0f, 0.4f)
                Matrix.scaleM(modelMatrix, 0, mR * 1.65f, mR * 1.65f, mR * 1.65f)
                drawLitSolid(fullTorusMesh, starPos, camX, camY, camZ, 0.22f, 0.74f, 0.97f, 0.12f, 0.55f, 0.75f, 0.92f)
            } else {
                val mesh = asteroidMeshes[(mIdx + p.id.hashCode()).let { ((it % asteroidMeshes.size) + asteroidMeshes.size) % asteroidMeshes.size }]
                val colR = if ((colony?.level ?: 0) > 0) 0.68f else 0.58f
                drawLitSolid(sphereLo, starPos, camX, camY, camZ, colR, colR * 0.96f, colR * 0.90f, 0f, if ((colony?.level ?: 0) > 0) 0.18f else 0f, if ((colony?.level ?: 0) > 0) 0.28f else 0f, 0.15f)
                if (mesh != sphereLo && (colony?.defenseBatteries ?: 0) > 0) {
                    drawOrbitCircle(mx, my, mz, mR * 1.55f, 0.96f, 0.62f, 0.04f, 0.75f)
                }
            }
        }
    }

    private fun drawStations3D(
        planet: PlanetData,
        stations: List<SpaceStation>,
        planetPos: FloatArray,
        planetR: Float,
        starPos: FloatArray,
        camX: Float,
        camY: Float,
        camZ: Float
    ) {
        stations.forEachIndexed { idx, st ->
            val orbitR = planetR * (1.58f + idx * 0.24f)
            val ang = -spinTimeSec * (0.28f + idx * 0.08f) + idx * 2.1f
            val sx = planetPos[0] + cos(ang) * orbitR
            val sy = planetPos[1] + 0.24f + (idx % 2) * 0.16f
            val sz = planetPos[2] + sin(ang) * orbitR
            val scale = (planetR * 0.18f).coerceIn(0.14f, 0.26f)

            // Aro principal de estación modular 3D
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, sx, sy, sz)
            Matrix.rotateM(modelMatrix, 0, simTimeSec * 26f, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, scale, scale, scale)
            drawLitSolid(fullTorusMesh, starPos, camX, camY, camZ, 0.68f, 0.80f, 0.92f, 0.08f, 0.36f, 0.50f, 0.85f)

            // Núcleo central
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, sx, sy, sz)
            Matrix.scaleM(modelMatrix, 0, scale * 0.45f, scale * 0.95f, scale * 0.45f)
            drawLitSolid(boxMesh, starPos, camX, camY, camZ, 0.82f, 0.88f, 0.95f, 0.05f, 0.15f, 0.25f, 0.90f)

            // Pods visibles por cada módulo instalado
            st.modules.forEachIndexed { mIdx, modId ->
                val mAng = simTimeSec * 0.45f + mIdx * (2f * PI.toFloat() / maxOf(1, st.maxSlots))
                val px = sx + cos(mAng) * scale * 1.15f
                val pz = sz + sin(mAng) * scale * 1.15f
                val (mr, mg, mb) = when (StationModuleType.fromId(modId)) {
                    StationModuleType.SCIENCE -> Triple(0.22f, 0.78f, 0.98f)
                    StationModuleType.RADAR -> Triple(0.65f, 0.55f, 0.98f)
                    StationModuleType.SHIPYARD -> Triple(0.18f, 0.84f, 0.62f)
                    StationModuleType.DEFENSE -> Triple(0.95f, 0.30f, 0.36f)
                    StationModuleType.MINING -> Triple(0.96f, 0.68f, 0.12f)
                }
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, px, sy, pz)
                Matrix.scaleM(modelMatrix, 0, scale * 0.32f, scale * 0.32f, scale * 0.32f)
                drawLitSolid(boxMesh, starPos, camX, camY, camZ, mr, mg, mb, mr * 0.45f, mg * 0.45f, mb * 0.45f, 0.6f)
            }
        }
    }

    private fun drawAsteroid3D(
        ast: AsteroidBody,
        pos: FloatArray,
        isSelected: Boolean,
        starPos: FloatArray,
        camX: Float,
        camY: Float,
        camZ: Float
    ) {
        val meshIdx = ((ast.id.hashCode() % asteroidMeshes.size) + asteroidMeshes.size) % asteroidMeshes.size
        val mesh = asteroidMeshes[meshIdx]
        val scale = if (ast.colonyLevel > 0) 0.56f else 0.44f
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, pos[0], pos[1], pos[2])
        Matrix.rotateM(modelMatrix, 0, spinTimeSec * 18f + ast.id.hashCode() * 17f, 0.3f, 1f, 0.2f)
        Matrix.scaleM(modelMatrix, 0, scale, scale, scale)

        val explored = ast.explorationStatus == ExplorationStatus.EXPLORED.id
        val astCol = when {
            ast.colonyLevel > 0 -> floatArrayOf(0.54f, 0.48f, 0.40f, 0.08f, 0.32f, 0.20f)
            explored -> floatArrayOf(0.58f, 0.50f, 0.42f, 0.16f, 0.10f, 0.02f)
            else -> floatArrayOf(0.24f, 0.26f, 0.32f, 0f, 0f, 0f)
        }
        drawLitSolid(mesh, starPos, camX, camY, camZ, astCol[0], astCol[1], astCol[2], astCol[3], astCol[4], astCol[5], 0.2f)

        if (isSelected || ast.colonyLevel > 0 || ast.defenseBatteries > 0) {
            val col = if (isSelected) floatArrayOf(0.96f, 0.72f, 0.14f) else floatArrayOf(0.20f, 0.84f, 0.58f)
            drawOrbitCircle(pos[0], pos[1], pos[2], scale * 1.68f, col[0], col[1], col[2], if (isSelected) 0.92f else 0.65f)
        }
    }

    private fun drawDecorativeBelt(
        beltRadius: Float,
        starPos: FloatArray,
        camX: Float,
        camY: Float,
        camZ: Float
    ) {
        beltRocks.forEachIndexed { i, (ang0, rJitter, sz) ->
            val ang = ang0 + spinTimeSec * 0.015f
            val r = beltRadius + rJitter
            val x = cos(ang) * r
            val z = sin(ang) * r
            val y = sin(ang * 3f + i) * 0.24f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, x, y, z)
            Matrix.rotateM(modelMatrix, 0, simTimeSec * 28f + i * 23f, 1f, 0.6f, 0.3f)
            Matrix.scaleM(modelMatrix, 0, sz, sz, sz)
            drawLitSolid(asteroidMeshes[i % asteroidMeshes.size], starPos, camX, camY, camZ, 0.38f, 0.35f, 0.32f, 0f, 0f, 0f, 0.1f)
        }
    }

    private fun drawProbes3D(
        probes: List<SpaceProbe>,
        planetWorldPos: Map<String, FloatArray>,
        asteroidWorldPos: Map<String, FloatArray>,
        starPos: FloatArray,
        camX: Float,
        camY: Float,
        camZ: Float
    ) {
        for (prb in probes) {
            val fromP = planetWorldPos[prb.fromBodyId] ?: continue
            val toP = planetWorldPos[prb.targetBodyId] ?: asteroidWorldPos[prb.targetBodyId] ?: continue
            val t = prb.progress.toFloat().coerceIn(0f, 1f)
            val cx = fromP[0] + (toP[0] - fromP[0]) * t
            val cy = fromP[1] + (toP[1] - fromP[1]) * t + sin(t * PI.toFloat()) * 0.85f
            val cz = fromP[2] + (toP[2] - fromP[2]) * t

            drawLine3D(fromP[0], fromP[1], fromP[2], cx, cy, cz, 0.22f, 0.74f, 0.97f, 0.60f)

            val yawDeg = Math.toDegrees(atan2((toP[0] - fromP[0]).toDouble(), (toP[2] - fromP[2]).toDouble())).toFloat()
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, cx, cy, cz)
            Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, 0.22f, 0.22f, 0.28f)
            drawLitSolid(hullSmall, starPos, camX, camY, camZ, 0.75f, 0.92f, 1.0f, 0.15f, 0.65f, 0.95f, 0.9f)
        }
    }

    private fun drawFleetsAndCombat3D(
        fleets: List<BattleFleet>,
        battleEvents: List<BattleVisualEvent>,
        planets: List<PlanetData>,
        planetWorldPos: Map<String, FloatArray>,
        selectedFleetId: String?,
        starPos: FloatArray,
        camX: Float,
        camY: Float,
        camZ: Float,
        outTargets: MutableList<ProjectedBodyTarget>
    ) {
        val fleetAnchorPos = HashMap<String, FloatArray>(fleets.size)
        fleets.forEachIndexed { fIdx, flt ->
            val fromP = planetWorldPos[flt.currentPlanetId] ?: return@forEachIndexed
            val hostPlanet = planets.firstOrNull { it.id == flt.currentPlanetId }
            val hostR = hostPlanet?.let { planetRadius(it) } ?: 1.1f
            val targetP = if (flt.status == "MOVING" && flt.targetPlanetId.isNotBlank()) planetWorldPos[flt.targetPlanetId] else null

            val basePos: FloatArray
            val facingYawDeg: Float
            if (targetP != null) {
                val t = flt.travelProgress.toFloat().coerceIn(0f, 1f)
                basePos = floatArrayOf(
                    fromP[0] + (targetP[0] - fromP[0]) * t,
                    fromP[1] + (targetP[1] - fromP[1]) * t + 0.35f,
                    fromP[2] + (targetP[2] - fromP[2]) * t
                )
                facingYawDeg = Math.toDegrees(atan2((targetP[0] - fromP[0]).toDouble(), (targetP[2] - fromP[2]).toDouble())).toFloat()
            } else {
                val hasRings = hostPlanet?.hasRings == true
                val orbR = hostR * (if (hasRings) (2.46f + (fIdx % 3) * 0.32f) else (1.85f + (fIdx % 3) * 0.25f))
                val ang = spinTimeSec * (if (flt.isPlayerControlled) 0.52f else -0.48f) + fIdx * 1.45f
                val elev = if (hasRings) (0.36f + (fIdx % 2) * 0.20f) else (0.18f + (fIdx % 2) * 0.14f)
                basePos = floatArrayOf(
                    fromP[0] + cos(ang) * orbR,
                    fromP[1] + elev,
                    fromP[2] + sin(ang) * orbR
                )
                val dirX = -sin(ang) * (if (flt.isPlayerControlled) 1f else -1f)
                val dirZ = cos(ang) * (if (flt.isPlayerControlled) 1f else -1f)
                facingYawDeg = Math.toDegrees(atan2(dirX.toDouble(), dirZ.toDouble())).toFloat()
            }
            fleetAnchorPos[flt.id] = basePos

            val isSelected = flt.id == selectedFleetId
            val hullR = if (flt.isPlayerControlled) 0.25f else 0.94f
            val hullG = if (flt.isPlayerControlled) 0.86f else 0.28f
            val hullB = if (flt.isPlayerControlled) 0.68f else 0.34f

            // Formación de naves 3D reales (naves de combate + naves de transporte)
            val totalDraw = (1 + (flt.totalShips / 2)).coerceIn(1, 4)
            for (s in 0 until totalDraw) {
                val offSide = (s - (totalDraw - 1) * 0.5f) * 0.28f
                val offBack = (s % 2) * 0.22f
                val rad = Math.toRadians(facingYawDeg.toDouble()).toFloat()
                val sx = basePos[0] + cos(rad) * offSide - sin(rad) * offBack
                val sy = basePos[1] + (if (s == 0) 0.05f else -0.04f)
                val sz = basePos[2] - sin(rad) * offSide - cos(rad) * offBack
                val isCapital = s == 0 && (flt.cruisers > 0 || flt.battleships > 0)
                val sc = if (isCapital) 0.34f else 0.24f

                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, sx, sy, sz)
                Matrix.rotateM(modelMatrix, 0, facingYawDeg, 0f, 1f, 0f)
                Matrix.scaleM(modelMatrix, 0, sc, sc, sc)
                drawLitSolid(
                    if (isCapital) hullCapital else hullSmall,
                    starPos, camX, camY, camZ,
                    hullR, hullG, hullB,
                    hullR * 0.32f, hullG * 0.32f, hullB * 0.32f,
                    0.85f
                )
            }
            if (flt.transports > 0) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, basePos[0] + 0.22f, basePos[1] - 0.14f, basePos[2] + 0.15f)
                Matrix.scaleM(modelMatrix, 0, 0.16f, 0.12f, 0.24f)
                drawLitSolid(boxMesh, starPos, camX, camY, camZ, 0.96f, 0.70f, 0.16f, 0.3f, 0.2f, 0f, 0.6f)
            }
            if (isSelected) {
                drawOrbitCircle(basePos[0], basePos[1], basePos[2], 0.52f, 0.22f, 0.88f, 0.98f, 0.95f)
            }

            // Haces láser 3D en combate o bombardeo frente al planeta/flota enemiga
            if (flt.status == "IN_COMBAT" || flt.status == "BOMBARDING") {
                val pulse = (sin(simTimeSec * 14f + fIdx) * 0.5f + 0.5f)
                val enemyOther = fleets.firstOrNull {
                    it.id != flt.id && it.currentPlanetId == flt.currentPlanetId && it.isPlayerControlled != flt.isPlayerControlled
                }
                val tgtPos = enemyOther?.let { fleetAnchorPos[it.id] } ?: fromP
                drawLine3D(
                    basePos[0], basePos[1], basePos[2],
                    tgtPos[0], tgtPos[1], tgtPos[2],
                    if (flt.isPlayerControlled) 0.22f else 0.98f,
                    if (flt.isPlayerControlled) 0.86f else 0.28f,
                    if (flt.isPlayerControlled) 1.0f else 0.32f,
                    0.55f + pulse * 0.45f
                )
            }

            projectPoint(basePos[0], basePos[1], basePos[2])?.let { (sx, sy) ->
                outTargets.add(
                    ProjectedBodyTarget(
                        id = flt.id,
                        kind = "FLEET",
                        label = flt.name,
                        subLabel = "${flt.totalShips} nav" + if (flt.transports > 0) " · ${flt.transports}T" else "",
                        screenX = sx,
                        screenY = sy,
                        radiusPx = 28f,
                        isSelected = isSelected,
                        isHostile = !flt.isPlayerControlled,
                        isSignalOnly = false,
                        isUnknown = false,
                        isPlayerControlled = flt.isPlayerControlled
                    )
                )
            }
        }

        // Destellos 3D de combate y escudos sobre objetivos atacados
        battleEvents.takeLast(6).forEachIndexed { i, ev ->
            val pPos = planetWorldPos[ev.toId] ?: return@forEachIndexed
            val wave = ((simTimeSec * 1.8f + i * 0.33f) % 1f)
            val rad = (1.1f + wave * 1.4f)
            val alpha = (1f - wave) * 0.72f
            val (r, g, b) = when (ev.kind) {
                "EXPLOSION" -> Triple(0.98f, 0.26f, 0.32f)
                "SHIELD_HIT" -> Triple(0.22f, 0.78f, 0.98f)
                else -> Triple(0.96f, 0.68f, 0.14f)
            }
            drawOrbitCircle(pPos[0], pPos[1], pPos[2], rad, r, g, b, alpha)
        }
    }

    private fun drawLitSolid(
        mesh: GlMesh,
        starPos: FloatArray,
        camX: Float,
        camY: Float,
        camZ: Float,
        r: Float,
        g: Float,
        b: Float,
        er: Float,
        eg: Float,
        eb: Float,
        metallic: Float
    ) {
        shaders.litSolidProgram.use()
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(shaders.litSolidProgram.loc("uMvp"), 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(shaders.litSolidProgram.loc("uModel"), 1, false, modelMatrix, 0)
        GLES20.glUniform3f(shaders.litSolidProgram.loc("uStarPos"), starPos[0], starPos[1], starPos[2])
        GLES20.glUniform3f(shaders.litSolidProgram.loc("uCamPos"), camX, camY, camZ)
        GLES20.glUniform3f(shaders.litSolidProgram.loc("uBaseColor"), r, g, b)
        GLES20.glUniform3f(shaders.litSolidProgram.loc("uEmissiveColor"), er, eg, eb)
        GLES20.glUniform1f(shaders.litSolidProgram.loc("uMetallic"), metallic)
        mesh.bindAttributes(shaders.litSolidProgram.aPos, shaders.litSolidProgram.aNormal, -1)
        mesh.draw()
        mesh.unbindAttributes(shaders.litSolidProgram.aPos, shaders.litSolidProgram.aNormal, -1)
    }

    private fun drawOrbitCircle(
        cx: Float,
        cy: Float,
        cz: Float,
        radius: Float,
        r: Float,
        g: Float,
        b: Float,
        alpha: Float
    ) {
        shaders.unlitLineProgram.use()
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, cx, cy, cz)
        Matrix.scaleM(modelMatrix, 0, radius, 1f, radius)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(shaders.unlitLineProgram.loc("uMvp"), 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(shaders.unlitLineProgram.loc("uColor"), r, g, b, alpha)
        GLES20.glLineWidth(2.2f)
        orbitLines.bindAttributes(shaders.unlitLineProgram.aPos, -1, -1)
        orbitLines.draw()
        orbitLines.unbindAttributes(shaders.unlitLineProgram.aPos, -1, -1)
    }

    private fun drawLine3D(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        r: Float, g: Float, b: Float, alpha: Float
    ) {
        lineVertBuf.clear()
        lineVertBuf.put(x0).put(y0).put(z0).put(x1).put(y1).put(z1)
        lineVertBuf.position(0)
        shaders.unlitLineProgram.use()
        GLES20.glUniformMatrix4fv(shaders.unlitLineProgram.loc("uMvp"), 1, false, vpMatrix, 0)
        GLES20.glUniform4f(shaders.unlitLineProgram.loc("uColor"), r, g, b, alpha)
        GLES20.glLineWidth(3.6f)
        GLES20.glEnableVertexAttribArray(shaders.unlitLineProgram.aPos)
        GLES20.glVertexAttribPointer(shaders.unlitLineProgram.aPos, 3, GLES20.GL_FLOAT, false, 12, lineVertBuf)
        GLES20.glDrawArrays(GLES20.GL_LINES, 0, 2)
        GLES20.glDisableVertexAttribArray(shaders.unlitLineProgram.aPos)
    }

    private fun projectPoint(wx: Float, wy: Float, wz: Float): Pair<Float, Float>? {
        tempVec4[0] = wx
        tempVec4[1] = wy
        tempVec4[2] = wz
        tempVec4[3] = 1f
        Matrix.multiplyMV(outVec4, 0, vpMatrix, 0, tempVec4, 0)
        val w = outVec4[3]
        if (w <= 0.05f) return null
        val ndcX = outVec4[0] / w
        val ndcY = outVec4[1] / w
        val sx = (ndcX * 0.5f + 0.5f) * viewportW
        val sy = (1f - (ndcY * 0.5f + 0.5f)) * viewportH
        return sx to sy
    }

    private fun scheduleMissingPlanetTextures(snap: SpaceRenderSnapshot) {
        for (p in snap.planets) {
            val sig = ProceduralGlobeRenderer.surfaceSignature(snap.star, p, snap.weather)
            if (requestedSigs[p.id] == sig) continue
            requestedSigs[p.id] = sig
            val starCopy = snap.star
            val weatherCopy = snap.weather
            texExecutor.execute {
                runCatching {
                    val cache = ProceduralGlobeRenderer.bakeSurfaceCache(starCopy, p, weatherCopy)
                    val count = ProceduralGlobeRenderer.TEX_W * ProceduralGlobeRenderer.TEX_H
                    val albBuf = ByteBuffer.allocateDirect(count * 4).order(ByteOrder.nativeOrder())
                    val nightBuf = ByteBuffer.allocateDirect(count * 4).order(ByteOrder.nativeOrder())
                    for (i in 0 until count) {
                        val rgb = cache.albedoRgb[i]
                        albBuf.put(((rgb shr 16) and 0xFF).toByte())
                        albBuf.put(((rgb shr 8) and 0xFF).toByte())
                        albBuf.put((rgb and 0xFF).toByte())
                        albBuf.put((if (cache.oceanMask[i].toInt() == 1) 255 else 0).toByte())

                        val nRgb = cache.nightRgb[i]
                        nightBuf.put(((nRgb shr 16) and 0xFF).toByte())
                        nightBuf.put(((nRgb shr 8) and 0xFF).toByte())
                        nightBuf.put((nRgb and 0xFF).toByte())
                        nightBuf.put((cache.cloudAlpha[i].coerceIn(0f, 1f) * 255f).toInt().toByte())
                    }
                    albBuf.position(0)
                    nightBuf.position(0)
                    val (cR, cG, cB) = if (cache.pol > 0.25f) Triple(0.84f, 0.72f, 0.52f) else Triple(0.98f, 0.99f, 1.0f)
                    pendingTextures[p.id] = PendingPlanetTextures(
                        signature = sig,
                        albedoRgba = albBuf,
                        nightCloudRgba = nightBuf,
                        atmPresence = cache.atmPresence,
                        sunIntensity = cache.sunIntensity,
                        frozen = cache.frozen,
                        atmR = cache.ar,
                        atmG = cache.ag,
                        atmB = cache.ab,
                        starR = cache.sr,
                        starG = cache.sg,
                        starB = cache.sb,
                        cloudR = cR,
                        cloudG = cG,
                        cloudB = cB,
                        hasClouds = cache.hasClouds
                    )
                }
            }
        }
    }

    private fun drainPendingTextures() {
        val keys = pendingTextures.keys.toList()
        for (pid in keys) {
            val pending = pendingTextures.remove(pid) ?: continue
            val h = ensureGlTextureHandle(pid)
            uploadRgbaTexture(h.albedoTexId, ProceduralGlobeRenderer.TEX_W, ProceduralGlobeRenderer.TEX_H, pending.albedoRgba)
            uploadRgbaTexture(h.nightTexId, ProceduralGlobeRenderer.TEX_W, ProceduralGlobeRenderer.TEX_H, pending.nightCloudRgba)
            h.signature = pending.signature
            h.atmPresence = pending.atmPresence
            h.sunIntensity = pending.sunIntensity
            h.frozen = pending.frozen
            h.atmR = pending.atmR
            h.atmG = pending.atmG
            h.atmB = pending.atmB
            h.starR = pending.starR
            h.starG = pending.starG
            h.starB = pending.starB
            h.cloudR = pending.cloudR
            h.cloudG = pending.cloudG
            h.cloudB = pending.cloudB
            h.hasClouds = pending.hasClouds
        }
    }

    private fun ensureGlTextureHandle(planetId: String): GlPlanetTextureHandle {
        glPlanetTextures[planetId]?.let { return it }
        val ids = IntArray(2)
        GLES20.glGenTextures(2, ids, 0)
        val albId = ids[0]
        val nightId = ids[1]
        val defaultAlb = ByteBuffer.allocateDirect(4).order(ByteOrder.nativeOrder()).put(byteArrayOf(40, 120, 180.toByte(), 0))
        val defaultNight = ByteBuffer.allocateDirect(4).order(ByteOrder.nativeOrder()).put(byteArrayOf(0, 0, 0, 0))
        defaultAlb.position(0)
        defaultNight.position(0)
        uploadRgbaTexture(albId, 1, 1, defaultAlb)
        uploadRgbaTexture(nightId, 1, 1, defaultNight)
        val handle = GlPlanetTextureHandle(albedoTexId = albId, nightTexId = nightId)
        glPlanetTextures[planetId] = handle
        return handle
    }

    private fun uploadRgbaTexture(texId: Int, w: Int, h: Int, data: ByteBuffer) {
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, w, h, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, data)
    }

    private fun buildStarfield() {
        val count = 420
        val buf = ByteBuffer.allocateDirect(count * 3 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        var s = 4815162342L
        for (i in 0 until count) {
            s = s * 6364136223846793005L + 1442695040888963407L
            val u = ((s ushr 16) and 0xFFFF).toFloat() / 65535f
            s = s * 6364136223846793005L + 1442695040888963407L
            val v = ((s ushr 16) and 0xFFFF).toFloat() / 65535f
            val theta = u * 2f * PI.toFloat()
            val phi = (v - 0.5f) * PI.toFloat()
            val dist = 120f
            buf.put(dist * cos(phi) * cos(theta))
            buf.put(dist * sin(phi))
            buf.put(dist * cos(phi) * sin(theta))
        }
        buf.position(0)
        starfieldBuf = buf
        starfieldCount = count
    }

    private fun buildBeltRocks(): List<Triple<Float, Float, Float>> {
        var s = 447182931L
        return List(44) {
            s = s * 6364136223846793005L + 1442695040888963407L
            val ang = (((s ushr 16) and 0xFFFF).toFloat() / 65535f) * (2f * PI.toFloat())
            s = s * 6364136223846793005L + 1442695040888963407L
            val jitter = (((s ushr 16) and 0xFF).toFloat() / 255f - 0.5f) * 1.4f
            s = s * 6364136223846793005L + 1442695040888963407L
            val sz = 0.09f + (((s ushr 8) and 0xFF).toFloat() / 255f) * 0.14f
            Triple(ang, jitter, sz)
        }
    }

    private fun planetOrbitRadius(idx: Int, total: Int): Float = 7.2f + idx * 4.9f
    private fun planetOrbitAngle(idx: Int, total: Int): Float =
        (-0.85 + idx * (2.0 * PI / maxOf(2, total)) + 0.35).toFloat()

    private fun planetRadius(p: PlanetData): Float =
        (1.05f + (p.radiusRel.toFloat() - 0.75f) * 0.35f).coerceIn(0.88f, 1.55f)

    private fun starRgb(star: StarData): Triple<Float, Float, Float> = when (star.starType) {
        StarPreset.RED.id -> Triple(1.0f, 0.42f, 0.34f)
        StarPreset.ORANGE.id -> Triple(1.0f, 0.64f, 0.28f)
        StarPreset.BLUE.id -> Triple(0.45f, 0.76f, 1.0f)
        StarPreset.OFF.id -> Triple(0.35f, 0.44f, 0.58f)
        else -> Triple(1.0f, 0.88f, 0.54f)
    }
}
