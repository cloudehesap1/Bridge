package com.bridgechallenge.app.render

import android.content.Context
import android.view.Choreographer
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.Surface
import android.view.SurfaceView
import android.view.View
import com.google.android.filament.Box
import com.google.android.filament.Camera
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.Filament
import com.google.android.filament.IndexBuffer
import com.google.android.filament.IndirectLight
import com.google.android.filament.LightManager
import com.google.android.filament.Material
import com.google.android.filament.MaterialInstance
import com.google.android.filament.Renderer
import com.google.android.filament.RenderableManager
import com.google.android.filament.Scene
import com.google.android.filament.Skybox
import com.google.android.filament.SwapChain
import com.google.android.filament.VertexBuffer
import com.google.android.filament.Viewport
import com.google.android.filament.android.DisplayHelper
import com.google.android.filament.android.UiHelper
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.pow

data class RenderStats(
    val fps: Float = 0f,
    val frameMs: Float = 0f,
    val backend: String = "-",
)

/**
 * Filament ile 3D sahneyi cizen SurfaceView.
 * Asama 1: gercek Filament motoru + PBR malzeme + gunes golgesi + parmakla orbit/zoom/pan.
 * Fizik hesaplari bu sinifta DEGIL; goruntuleme ve fizik ayridir (fizik: C++ cekirdek, Asama 4).
 */
class BridgeSceneView(context: Context) : SurfaceView(context) {

    var onStats: ((RenderStats) -> Unit)? = null
    val orbit = OrbitCamera()

    private var released = false

    // --- Filament nesneleri ---
    private val engine: Engine
    private val renderer: Renderer
    private val scene: Scene
    private val view: com.google.android.filament.View
    private val cameraEntity: Int
    private val camera: Camera
    private var swapChain: SwapChain? = null
    private val uiHelper = UiHelper(UiHelper.ContextErrorPolicy.DONT_CHECK)
    private val displayHelper = DisplayHelper(context)

    private val materials = ArrayList<Material>()
    private val materialInstances = ArrayList<MaterialInstance>()
    private val vertexBuffers = ArrayList<VertexBuffer>()
    private val indexBuffers = ArrayList<IndexBuffer>()
    private val entities = ArrayList<Int>()
    private var skybox: Skybox? = null
    private var indirectLight: IndirectLight? = null

    // --- Kare dongusu ---
    private val choreographer = Choreographer.getInstance()
    private var running = false
    private var lastFrameNanos = 0L
    private var emaFrameMs = 16.7f
    private var lastStatsNanos = 0L

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!running || released) return
            choreographer.postFrameCallback(this)

            if (lastFrameNanos != 0L) {
                val dtMs = (frameTimeNanos - lastFrameNanos) / 1_000_000f
                emaFrameMs += (dtMs - emaFrameMs) * 0.05f
            }
            lastFrameNanos = frameTimeNanos

            updateCamera()

            val sc = swapChain
            if (uiHelper.isReadyToRender && sc != null) {
                if (renderer.beginFrame(sc, frameTimeNanos)) {
                    renderer.render(view)
                    renderer.endFrame()
                }
            }

            if (frameTimeNanos - lastStatsNanos > 500_000_000L) {
                lastStatsNanos = frameTimeNanos
                onStats?.invoke(
                    RenderStats(
                        fps = if (emaFrameMs > 0f) 1000f / emaFrameMs else 0f,
                        frameMs = emaFrameMs,
                        backend = engine.backend.name,
                    )
                )
            }
        }
    }

    // --- Dokunmatik ---
    private val scaleDetector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            orbit.zoom(detector.scaleFactor)
            return true
        }
    })
    private var lastX = 0f
    private var lastY = 0f
    private var lastPointerCount = 0
    private var lastMidX = 0f
    private var lastMidY = 0f

    init {
        Filament.init()
        engine = Engine.create()
        renderer = engine.createRenderer()
        scene = engine.createScene()
        view = engine.createView()
        cameraEntity = engine.entityManager.create()
        camera = engine.createCamera(cameraEntity)
        view.camera = camera
        view.scene = scene

        // Fotografik pozlama (gunes ~110000 lux ile uyumlu)
        camera.setExposure(16f, 1f / 125f, 100f)

        setupQuality()
        setupLighting()
        setupScene()

        uiHelper.renderCallback = object : UiHelper.RendererCallback {
            override fun onNativeWindowChanged(surface: Surface) {
                swapChain?.let { engine.destroySwapChain(it) }
                swapChain = engine.createSwapChain(surface, uiHelper.swapChainFlags)
                this@BridgeSceneView.display?.let { displayHelper.attach(renderer, it) }
            }

            override fun onDetachedFromSurface() {
                displayHelper.detach()
                swapChain?.let {
                    engine.destroySwapChain(it)
                    engine.flushAndWait()
                    swapChain = null
                }
            }

            override fun onResized(width: Int, height: Int) {
                view.viewport = Viewport(0, 0, width, height)
                camera.setProjection(45.0, width.toDouble() / height.toDouble(), 0.5, 1500.0, Camera.Fov.VERTICAL)
            }
        }
        uiHelper.attachTo(this)
    }

    // ------------------------------------------------------------------ kalite

    private fun setupQuality() {
        // Asama 3'te kalite profillerine (Performance/Balanced/High/Ultra) baglanacak; simdilik "Balanced" benzeri.
        view.antiAliasing = com.google.android.filament.View.AntiAliasing.FXAA
        view.ambientOcclusionOptions = view.ambientOcclusionOptions.apply { enabled = true }
        view.bloomOptions = view.bloomOptions.apply { enabled = true; strength = 0.12f }
    }

    // ------------------------------------------------------------------ isik

    private fun setupLighting() {
        skybox = Skybox.Builder().color(0.52f, 0.68f, 0.90f, 1.0f).build(engine).also { scene.skybox = it }

        // Gunes (golgeli)
        val sun = EntityManager.get().create()
        LightManager.Builder(LightManager.Type.SUN)
            .color(1.0f, 0.96f, 0.88f)
            .intensity(110_000f)
            .direction(-0.45f, -0.80f, -0.40f)
            .castShadows(true)
            .build(engine, sun)
        scene.addEntity(sun)
        entities.add(sun)

        // Ortam isigi: basit gokyuzu SH (L0 + hafif L1 gradyan). Gercek HDR ortam haritasi Asama 3'te.
        val sky = floatArrayOf(0.52f, 0.68f, 0.90f)
        val l0 = 3.5449f // 1 / Y00
        val sh = FloatArray(27)
        for (c in 0 until 3) {
            sh[c] = sky[c] * l0 * 0.8f              // L00
            sh[3 + c] = sky[c] * l0 * 0.25f         // L1,-1 (Y ekseni: yukaridan aydinlik)
        }
        indirectLight = IndirectLight.Builder()
            .irradiance(3, sh)
            .intensity(30_000f)
            .build(engine)
            .also { scene.indirectLight = it }
    }

    // ------------------------------------------------------------------ sahne (Asama 1 test sahnesi)

    private fun setupScene() {
        val concrete = createPbrInstance("standard_pbr", 0.62f, 0.62f, 0.60f, metallic = 0.0f, roughness = 0.9f)
        val steel = createPbrInstance("standard_pbr", 0.60f, 0.62f, 0.66f, metallic = 1.0f, roughness = 0.32f)
        val asphalt = createPbrInstance("standard_pbr", 0.08f, 0.08f, 0.09f, metallic = 0.0f, roughness = 0.85f)
        val grass = createPbrInstance("standard_pbr", 0.20f, 0.32f, 0.14f, metallic = 0.0f, roughness = 0.95f)

        addMesh(MeshBuilder.groundPlane(600f, 0f), grass, castShadows = false)

        // Gecici test geometrisi: yol + celik kirisler + iki beton ayak (gercek kopruler Asama 2)
        addMesh(MeshBuilder.box(0f, 12.0f, 0f, 60f, 0.6f, 8f), asphalt, castShadows = true)
        addMesh(MeshBuilder.box(0f, 11.2f, 3.5f, 60f, 1.0f, 0.5f), steel, castShadows = true)
        addMesh(MeshBuilder.box(0f, 11.2f, -3.5f, 60f, 1.0f, 0.5f), steel, castShadows = true)
        addMesh(MeshBuilder.box(-26f, 5.5f, 0f, 4f, 11f, 6f), concrete, castShadows = true)
        addMesh(MeshBuilder.box(26f, 5.5f, 0f, 4f, 11f, 6f), concrete, castShadows = true)
    }

    private fun createPbrInstance(
        materialFile: String, r: Float, g: Float, b: Float, metallic: Float, roughness: Float,
    ): MaterialInstance {
        val bytes = context.assets.open("materials/$materialFile.filamat").use { it.readBytes() }
        val buffer = ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder())
        buffer.put(bytes).flip()
        val material = Material.Builder().payload(buffer, buffer.remaining()).build(engine)
        materials.add(material)
        val mi = material.createInstance()
        mi.setParameter("baseColor", srgbToLinear(r), srgbToLinear(g), srgbToLinear(b))
        mi.setParameter("metallic", metallic)
        mi.setParameter("roughness", roughness)
        materialInstances.add(mi)
        return mi
    }

    private fun srgbToLinear(c: Float): Float =
        if (c <= 0.04045f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)

    private fun addMesh(mesh: MeshData, mi: MaterialInstance, castShadows: Boolean) {
        val stride = 28 // POSITION float3 (12) + TANGENTS float4 (16)
        val vb = ByteBuffer.allocateDirect(mesh.vertexCount * stride).order(ByteOrder.nativeOrder())
        val q = FloatArray(4)
        for (i in 0 until mesh.vertexCount) {
            vb.putFloat(mesh.positions[i * 3]).putFloat(mesh.positions[i * 3 + 1]).putFloat(mesh.positions[i * 3 + 2])
            MeshBuilder.tangentQuaternion(mesh.normals[i * 3], mesh.normals[i * 3 + 1], mesh.normals[i * 3 + 2], q)
            vb.putFloat(q[0]).putFloat(q[1]).putFloat(q[2]).putFloat(q[3])
        }
        vb.flip()

        val ib = ByteBuffer.allocateDirect(mesh.indexCount * 4).order(ByteOrder.nativeOrder())
        for (i in mesh.indices) ib.putInt(i)
        ib.flip()

        val vertexBuffer = VertexBuffer.Builder()
            .bufferCount(1)
            .vertexCount(mesh.vertexCount)
            .attribute(VertexBuffer.VertexAttribute.POSITION, 0, VertexBuffer.AttributeType.FLOAT3, 0, stride)
            .attribute(VertexBuffer.VertexAttribute.TANGENTS, 0, VertexBuffer.AttributeType.FLOAT4, 12, stride)
            .build(engine)
        vertexBuffer.setBufferAt(engine, 0, vb)

        val indexBuffer = IndexBuffer.Builder()
            .indexCount(mesh.indexCount)
            .bufferType(IndexBuffer.Builder.IndexType.UINT)
            .build(engine)
        indexBuffer.setBuffer(engine, ib)

        val b = mesh.boundsCenterAndHalfExtent()
        val entity = EntityManager.get().create()
        RenderableManager.Builder(1)
            .boundingBox(Box(b[0], b[1], b[2], b[3], b[4], b[5]))
            .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, vertexBuffer, indexBuffer, 0, mesh.indexCount)
            .material(0, mi)
            .castShadows(castShadows)
            .receiveShadows(true)
            .build(engine, entity)
        scene.addEntity(entity)

        vertexBuffers.add(vertexBuffer)
        indexBuffers.add(indexBuffer)
        entities.add(entity)
    }

    // ------------------------------------------------------------------ kamera

    private val eye = FloatArray(3)

    private fun updateCamera() {
        orbit.eye(eye)
        camera.setLookAt(
            eye[0].toDouble(), eye[1].toDouble(), eye[2].toDouble(),
            orbit.targetX.toDouble(), orbit.targetY.toDouble(), orbit.targetZ.toDouble(),
            0.0, 1.0, 0.0,
        )
    }

    fun resetCamera() = orbit.reset()

    // ------------------------------------------------------------------ yasam dongusu

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        start()
    }

    override fun onDetachedFromWindow() {
        stop()
        super.onDetachedFromWindow()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        // Arka plana alininca cizimi durdur (pil/isi), one gelince devam et
        if (visibility == View.VISIBLE) start() else stop()
    }

    private fun start() {
        if (released || running) return
        running = true
        lastFrameNanos = 0L
        choreographer.postFrameCallback(frameCallback)
    }

    private fun stop() {
        running = false
        choreographer.removeFrameCallback(frameCallback)
    }

    /** Tum Filament kaynaklarini serbest birakir. Birden fazla cagri guvenlidir. */
    fun release() {
        if (released) return
        stop()
        released = true
        uiHelper.detach()

        for (e in entities) {
            scene.removeEntity(e)
            engine.destroyEntity(e)
            EntityManager.get().destroy(e)
        }
        entities.clear()
        indirectLight?.let { engine.destroyIndirectLight(it) }
        skybox?.let { engine.destroySkybox(it) }
        for (vb in vertexBuffers) engine.destroyVertexBuffer(vb)
        for (ib in indexBuffers) engine.destroyIndexBuffer(ib)
        for (mi in materialInstances) engine.destroyMaterialInstance(mi)
        for (m in materials) engine.destroyMaterial(m)
        vertexBuffers.clear(); indexBuffers.clear(); materialInstances.clear(); materials.clear()

        engine.destroyCameraComponent(cameraEntity)
        EntityManager.get().destroy(cameraEntity)
        engine.destroyView(view)
        engine.destroyScene(scene)
        engine.destroyRenderer(renderer)
        engine.destroy()
    }

    // ------------------------------------------------------------------ dokunma

    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        val count = event.pointerCount

        var midX = 0f; var midY = 0f
        for (i in 0 until count) { midX += event.getX(i); midY += event.getY(i) }
        midX /= count; midY /= count

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastMidX = midX; lastMidY = midY; lastPointerCount = count
            }
            MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_POINTER_UP -> {
                // Parmak sayisi degisti: zipalamayi onlemek icin referansi sifirla
                lastMidX = midX; lastMidY = midY; lastPointerCount = count
            }
            MotionEvent.ACTION_MOVE -> {
                if (count == lastPointerCount) {
                    val dx = midX - lastMidX
                    val dy = midY - lastMidY
                    val h = height.coerceAtLeast(1).toFloat()
                    if (count == 1) {
                        orbit.orbit(-dx / h * 3.0f, dy / h * 3.0f)
                    } else if (count >= 2 && !scaleDetector.isInProgress) {
                        orbit.pan(dx / h * 1.1f, dy / h * 1.1f)
                    }
                }
                lastMidX = midX; lastMidY = midY
            }
        }
        return true
    }
}
