
package com.example.millionaire

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sceneview.Scene
import io.github.sceneview.rememberCameraNode
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberMainLightNode
import io.github.sceneview.rememberMaterialLoader
import io.github.sceneview.rememberModelLoader
import io.github.sceneview.rememberNodes
import io.github.sceneview.node.CubeNode
import io.github.sceneview.node.ModelNode
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.math.Size
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun ThreeDWorld(g: Game) {
    val engine = rememberEngine()
    val modelLoader = rememberModelLoader(engine)
    val materialLoader = rememberMaterialLoader(engine)

    val modelInstance = remember(modelLoader) {
        runCatching {
            modelLoader.createModelInstance(
                assetFileLocation = "models/bmw_m5_cs_f90.glb"
            )
        }.getOrNull()
    }

    val roadMaterial = remember(materialLoader) {
        materialLoader.createColorInstance(Color(0xFF30343A))
    }
    val groundMaterial = remember(materialLoader) {
        materialLoader.createColorInstance(Color(0xFF56834B))
    }
    val lineMaterial = remember(materialLoader) {
        materialLoader.createColorInstance(Color(0xFFFFD54F))
    }
    val skinMaterial = remember(materialLoader) {
        materialLoader.createColorInstance(Color(0xFFFFD0A1))
    }
    val hoodieMaterial = remember(materialLoader) {
        materialLoader.createColorInstance(Color(0xFF85878E))
    }
    val hairMaterial = remember(materialLoader) {
        materialLoader.createColorInstance(Color(0xFF21191A))
    }
    val whiteMaterial = remember(materialLoader) {
        materialLoader.createColorInstance(Color(0xFFF7F5F0))
    }
    val blackMaterial = remember(materialLoader) {
        materialLoader.createColorInstance(Color(0xFF17151A))
    }
    val legMaterial = remember(materialLoader) {
        materialLoader.createColorInstance(Color(0xFF252832))
    }
    val sandMaterial = remember(materialLoader) {
        materialLoader.createColorInstance(Color(0xFFE7C98F))
    }
    val seaMaterial = remember(materialLoader) {
        materialLoader.createColorInstance(Color(0xFF168EAD))
    }
    val riverMaterial = remember(materialLoader) {
        materialLoader.createColorInstance(Color(0xFF168FC2))
    }
    val treeTrunkMaterial = remember(materialLoader) {
        materialLoader.createColorInstance(Color(0xFF684126))
    }
    val leafMaterial = remember(materialLoader) {
        materialLoader.createColorInstance(Color(0xFF245B32))
    }
    val mountainMaterial = remember(materialLoader) {
        materialLoader.createColorInstance(Color(0xFF77736D))
    }
    val mountainSnowMaterial = remember(materialLoader) {
        materialLoader.createColorInstance(Color(0xFFE2DDD2))
    }
    val chunkBuildingMaterial = remember(materialLoader) {
        materialLoader.createColorInstance(Color(0xFF9A9690))
    }
    val chunkRoofMaterial = remember(materialLoader) {
        materialLoader.createColorInstance(Color(0xFF55545A))
    }

    // Оранжевое небо на закате
    val skyMaterial = remember(materialLoader) {
        materialLoader.createColorInstance(Color(0xFFFF8748))
    }
    val horizonMaterial = remember(materialLoader) {
        materialLoader.createColorInstance(Color(0xFFB94E36))
    }
    val sunMaterial = remember(materialLoader) {
        materialLoader.createColorInstance(Color(0xFFFFD18A))
    }

    // Материалы дождя и мокрого асфальта
    val rainMaterial = remember(materialLoader) {
        materialLoader.createColorInstance(Color(0xFFB9DCEB))
    }
    val puddleMaterial = remember(materialLoader) {
        materialLoader.createColorInstance(Color(0xFF263B49))
    }
    val wetRoadMaterial = remember(materialLoader) {
        materialLoader.createColorInstance(Color(0xFF202C35))
    }

    var playerX by remember { mutableFloatStateOf(0f) }
    var playerZ by remember { mutableFloatStateOf(8f) }
    var playerHeight by remember { mutableFloatStateOf(1.05f) }

    var cameraYaw by remember { mutableFloatStateOf(0f) }
    var cameraPitch by remember { mutableFloatStateOf(0f) }
    var playerYaw by remember { mutableFloatStateOf(0f) }
    var firstPerson by remember { mutableStateOf(true) }

    var carX by remember { mutableFloatStateOf(0f) }
    var carZ by remember { mutableFloatStateOf(-2f) }
    var carYaw by remember { mutableFloatStateOf(0f) }
    var carSpeed by remember { mutableFloatStateOf(0f) }
    var throttle by remember { mutableFloatStateOf(0f) }

    var inCar by remember { mutableStateOf(false) }
    var nearCar by remember { mutableStateOf(false) }
    var lastFrameTime by remember { mutableLongStateOf(0L) }

    val cameraNode = rememberCameraNode(engine) {
        position = Position(0f, 2.2f, 8.3f)
        lookAt(Position(0f, 1.7f, 0f))
    }

    val ground = remember(engine, groundMaterial) {
        CubeNode(
            engine = engine,
            size = Size(6000f, 0.2f, 6000f),
            materialInstance = groundMaterial
        ).apply {
            position = Position(0f, -0.15f, 0f)
        }
    }

    // Дороги
    val roads = remember(engine, roadMaterial) {
        buildList {
            add(
                CubeNode(
                    engine = engine,
                    size = Size(14f, 0.05f, 6000f),
                    materialInstance = roadMaterial
                ).apply {
                    position = Position(0f, -0.025f, 0f)
                }
            )

            add(
                CubeNode(
                    engine = engine,
                    size = Size(6000f, 0.05f, 14f),
                    materialInstance = roadMaterial
                ).apply {
                    position = Position(0f, -0.025f, 0f)
                }
            )

            for (x in listOf(-120f, -60f, 60f, 120f)) {
                add(
                    CubeNode(
                        engine = engine,
                        size = Size(8f, 0.05f, 6000f),
                        materialInstance = roadMaterial
                    ).apply {
                        position = Position(x, -0.025f, 0f)
                    }
                )
            }

            for (z in listOf(-120f, -60f, 60f, 120f)) {
                add(
                    CubeNode(
                        engine = engine,
                        size = Size(6000f, 0.05f, 8f),
                        materialInstance = roadMaterial
                    ).apply {
                        position = Position(0f, -0.025f, z)
                    }
                )
            }
        }
    }

    // Дополнительные тёмные мокрые участки асфальта
    val wetRoads = remember(engine, wetRoadMaterial) {
        buildList {
            for (z in listOf(-180f, -120f, -60f, 60f, 120f, 180f)) {
                add(
                    CubeNode(
                        engine = engine,
                        size = Size(5.5f, 0.012f, 28f),
                        materialInstance = wetRoadMaterial
                    ).apply {
                        position = Position(0f, 0.006f, z)
                    }
                )
            }

            for (x in listOf(-180f, -120f, -60f, 60f, 120f, 180f)) {
                add(
                    CubeNode(
                        engine = engine,
                        size = Size(28f, 0.012f, 5.5f),
                        materialInstance = wetRoadMaterial
                    ).apply {
                        position = Position(x, 0.006f, 0f)
                    }
                )
            }
        }
    }

    // Лужи на асфальте
    val puddles = remember(engine, puddleMaterial) {
        buildList {
            val positions = listOf(
                Pair(-4f, 18f),
                Pair(3f, 42f),
                Pair(-3f, 76f),
                Pair(4f, -35f),
                Pair(-4f, -82f),
                Pair(3f, -145f),
                Pair(-3f, 155f),
                Pair(2f, 205f),
                Pair(-2f, -205f)
            )

            for ((x, z) in positions) {
                add(
                    CubeNode(
                        engine = engine,
                        size = Size(2.8f, 0.018f, 1.4f),
                        materialInstance = puddleMaterial
                    ).apply {
                        position = Position(x, 0.012f, z)
                    }
                )
            }
        }
    }

    // Разметка дорог
    val laneLines = remember(engine, lineMaterial) {
        buildList {
            for (z in -240..240 step 12) {
                add(
                    CubeNode(
                        engine = engine,
                        size = Size(0.22f, 0.025f, 4f),
                        materialInstance = lineMaterial
                    ).apply {
                        position = Position(0f, 0.025f, z.toFloat())
                    }
                )
            }

            for (x in -240..240 step 12) {
                add(
                    CubeNode(
                        engine = engine,
                        size = Size(4f, 0.025f, 0.22f),
                        materialInstance = lineMaterial
                    ).apply {
                        position = Position(x.toFloat(), 0.025f, 0f)
                    }
                )
            }
        }
    }

    // 3D-здания города
    val cityBuildingNodes = remember(engine, modelLoader) {
        buildList {
            var index = 0

            for (x in -210..210 step 60) {
                for (z in -210..210 step 60) {
                    if (abs(x) % 60 < 15 || abs(z) % 60 < 15) {
                        continue
                    }

                    val assetPath = if (index % 3 == 0) {
                        "models/city/Building_Small_1.glb"
                    } else {
                        "models/city/Building_Medium_2_001.glb"
                    }

                    val building = runCatching {
                        val instance = modelLoader.createModelInstance(
                            assetFileLocation = assetPath
                        )

                        val scale = if (index % 3 == 0) 13f else 23f

                        ModelNode(
                            modelInstance = instance,
                            scaleToUnits = scale
                        ).apply {
                            position = Position(
                                x.toFloat(),
                                0f,
                                z.toFloat()
                            )
                            rotation = Rotation(y = ((index % 4) * 90f))
                        }
                    }.getOrNull()

                    if (building != null) add(building)
                    index++
                }
            }
        }
    }

    val beach = remember(engine, sandMaterial) {
        CubeNode(
            engine = engine,
            size = Size(55f, 0.22f, 500f),
            materialInstance = sandMaterial
        ).apply {
            position = Position(205f, -0.02f, 0f)
        }
    }

    val sea = remember(engine, seaMaterial) {
        CubeNode(
            engine = engine,
            size = Size(190f, 0.25f, 500f),
            materialInstance = seaMaterial
        ).apply {
            position = Position(327f, -0.04f, 0f)
        }
    }

    // Природная зона: река, пруд, лес и горы
    val natureNodes = remember(engine, riverMaterial, treeTrunkMaterial, leafMaterial, mountainMaterial, mountainSnowMaterial) {
        buildList {
            // Извилистая река на окраине города
            val riverSegments = listOf(
                Triple(154f, 0f, 15f), Triple(160f, 0f, 15f),
                Triple(166f, 0f, 15f), Triple(170f, 0f, 15f),
                Triple(166f, 0f, 15f), Triple(160f, 0f, 15f),
                Triple(154f, 0f, 15f), Triple(150f, 0f, 15f),
                Triple(146f, 0f, 15f), Triple(142f, 0f, 15f)
            )
            riverSegments.forEachIndexed { index, p ->
                add(CubeNode(engine = engine, size = Size(8f, 0.16f, p.third), materialInstance = riverMaterial).apply {
                    position = Position(p.first, 0.015f, -175f + index * 17f)
                    rotation = Rotation(y = if (index in 2..6) 18f else -12f)
                })
            }

            // Пруд с небольшим зелёным берегом
            add(CubeNode(engine = engine, size = Size(30f, 0.18f, 22f), materialInstance = leafMaterial).apply {
                position = Position(-175f, 0.015f, 175f)
            })
            add(CubeNode(engine = engine, size = Size(23f, 0.2f, 16f), materialInstance = riverMaterial).apply {
                position = Position(-175f, 0.04f, 175f)
            })

            // Лесные массивы по краям карты
            for (i in 0 until 34) {
                val x = -232f + (i % 4) * 7.5f
                val z = -190f + (i / 4) * 23f
                val h = 2.8f + (i % 3) * 0.45f
                add(CubeNode(engine = engine, size = Size(0.55f, h, 0.55f), materialInstance = treeTrunkMaterial).apply {
                    position = Position(x, h / 2f, z)
                })
                add(CubeNode(engine = engine, size = Size(3.2f, 3.2f, 3.2f), materialInstance = leafMaterial).apply {
                    position = Position(x, h + 1.1f, z)
                })
                add(CubeNode(engine = engine, size = Size(2.2f, 2.2f, 2.2f), materialInstance = leafMaterial).apply {
                    position = Position(x, h + 2.7f, z)
                })
            }

            // Деревья вдоль берега
            for (i in 0 until 18) {
                val x = 178f + (i % 2) * 8f
                val z = -190f + i * 21f
                add(CubeNode(engine = engine, size = Size(0.5f, 3f, 0.5f), materialInstance = treeTrunkMaterial).apply {
                    position = Position(x, 1.5f, z)
                })
                add(CubeNode(engine = engine, size = Size(3f, 3.4f, 3f), materialInstance = leafMaterial).apply {
                    position = Position(x, 3.4f, z)
                })
            }

            // Горная гряда на дальнем горизонте: несколько ярусов создают силуэт вершин
            for (i in 0 until 9) {
                val x = -220f + i * 52f
                val height = 22f + (i % 4) * 7f
                add(CubeNode(engine = engine, size = Size(54f, height, 30f), materialInstance = mountainMaterial).apply {
                    position = Position(x, height / 2f - 0.1f, -238f)
                })
                add(CubeNode(engine = engine, size = Size(32f, height * 0.48f, 23f), materialInstance = mountainMaterial).apply {
                    position = Position(x + 2f, height + height * 0.24f - 0.1f, -239f)
                })
                add(CubeNode(engine = engine, size = Size(11f, 3f, 8f), materialInstance = mountainSnowMaterial).apply {
                    position = Position(x + 2f, height + height * 0.48f + 1.3f, -239f)
                })
            }
        }
    }

    // Большое закатное небо со всех сторон, чтобы не было чёрных краёв
    val skyWalls = remember(engine, skyMaterial) {
        listOf(
            CubeNode(engine = engine, size = Size(100000f, 500f, 0.8f), materialInstance = skyMaterial).apply {
                position = Position(0f, 120f, -49000f)
            },
            CubeNode(engine = engine, size = Size(100000f, 500f, 0.8f), materialInstance = skyMaterial).apply {
                position = Position(0f, 120f, 49000f)
            },
            CubeNode(engine = engine, size = Size(100000f, 500f, 0.8f), materialInstance = skyMaterial).apply {
                position = Position(-49000f, 120f, 0f)
                rotation = Rotation(y = 90f)
            },
            CubeNode(engine = engine, size = Size(100000f, 500f, 0.8f), materialInstance = skyMaterial).apply {
                position = Position(49000f, 120f, 0f)
                rotation = Rotation(y = 90f)
            }
        )
    }

    val horizonWalls = remember(engine, horizonMaterial) {
        listOf(
            CubeNode(engine = engine, size = Size(100000f, 28f, 1f), materialInstance = horizonMaterial).apply {
                position = Position(0f, 12f, -48998f)
            },
            CubeNode(engine = engine, size = Size(100000f, 28f, 1f), materialInstance = horizonMaterial).apply {
                position = Position(0f, 12f, 48998f)
            },
            CubeNode(engine = engine, size = Size(100000f, 28f, 1f), materialInstance = horizonMaterial).apply {
                position = Position(-48998f, 12f, 0f)
                rotation = Rotation(y = 90f)
            },
            CubeNode(engine = engine, size = Size(100000f, 28f, 1f), materialInstance = horizonMaterial).apply {
                position = Position(48998f, 12f, 0f)
                rotation = Rotation(y = 90f)
            }
        )
    }

    val skyCeiling = remember(engine, skyMaterial) {
        CubeNode(
            engine = engine,
            size = Size(100000f, 0.8f, 100000f),
            materialInstance = skyMaterial
        ).apply {
            position = Position(0f, 360f, 0f)
        }
    }

    val sun = remember(engine, sunMaterial) {
        CubeNode(
            engine = engine,
            size = Size(9f, 9f, 1f),
            materialInstance = sunMaterial
        ).apply {
            position = Position(55f, 35f, -235f)
        }
    }

    // Капли дождя — создаются один раз и двигаются в onFrame
    val rainNodes = remember(engine, rainMaterial) {
        List(65) { index ->
            CubeNode(
                engine = engine,
                size = Size(0.035f, 1.15f, 0.035f),
                materialInstance = rainMaterial
            ).apply {
                position = Position(
                    ((index * 17) % 35 - 17).toFloat(),
                    (2 + (index * 13) % 24).toFloat(),
                    ((index * 23) % 35 - 17).toFloat()
                )
            }
        }
    }

    // Персонаж
    val playerBody = remember(engine, hoodieMaterial) {
        CubeNode(
            engine = engine,
            size = Size(0.72f, 0.9f, 0.42f),
            materialInstance = hoodieMaterial
        )
    }

    val playerHead = remember(engine, skinMaterial) {
        CubeNode(
            engine = engine,
            size = Size(0.58f, 0.62f, 0.48f),
            materialInstance = skinMaterial
        )
    }

    val playerHair = remember(engine, hairMaterial) {
        CubeNode(
            engine = engine,
            size = Size(0.62f, 0.25f, 0.52f),
            materialInstance = hairMaterial
        )
    }

    val eyeLeft = remember(engine, whiteMaterial) {
        CubeNode(
            engine = engine,
            size = Size(0.17f, 0.11f, 0.035f),
            materialInstance = whiteMaterial
        )
    }

    val eyeRight = remember(engine, whiteMaterial) {
        CubeNode(
            engine = engine,
            size = Size(0.17f, 0.11f, 0.035f),
            materialInstance = whiteMaterial
        )
    }

    val pupilLeft = remember(engine, blackMaterial) {
        CubeNode(
            engine = engine,
            size = Size(0.075f, 0.08f, 0.025f),
            materialInstance = blackMaterial
        )
    }

    val pupilRight = remember(engine, blackMaterial) {
        CubeNode(
            engine = engine,
            size = Size(0.075f, 0.08f, 0.025f),
            materialInstance = blackMaterial
        )
    }

    val eyebrowLeft = remember(engine, hairMaterial) {
        CubeNode(
            engine = engine,
            size = Size(0.19f, 0.045f, 0.035f),
            materialInstance = hairMaterial
        )
    }

    val eyebrowRight = remember(engine, hairMaterial) {
        CubeNode(
            engine = engine,
            size = Size(0.19f, 0.045f, 0.035f),
            materialInstance = hairMaterial
        )
    }

    val mouth = remember(engine, blackMaterial) {
        CubeNode(
            engine = engine,
            size = Size(0.10f, 0.13f, 0.035f),
            materialInstance = blackMaterial
        )
    }

    val stringLeft = remember(engine, whiteMaterial) {
        CubeNode(
            engine = engine,
            size = Size(0.035f, 0.38f, 0.025f),
            materialInstance = whiteMaterial
        )
    }

    val stringRight = remember(engine, whiteMaterial) {
        CubeNode(
            engine = engine,
            size = Size(0.035f, 0.38f, 0.025f),
            materialInstance = whiteMaterial
        )
    }

    val legLeft = remember(engine, legMaterial) {
        CubeNode(
            engine = engine,
            size = Size(0.20f, 0.48f, 0.22f),
            materialInstance = legMaterial
        )
    }

    val legRight = remember(engine, legMaterial) {
        CubeNode(
            engine = engine,
            size = Size(0.20f, 0.48f, 0.22f),
            materialInstance = legMaterial
        )
    }

    val characterNodes = listOf(
        playerBody,
        playerHead,
        playerHair,
        eyeLeft,
        eyeRight,
        pupilLeft,
        pupilRight,
        eyebrowLeft,
        eyebrowRight,
        mouth,
        stringLeft,
        stringRight,
        legLeft,
        legRight
    )

    // BMW
    val carNode = remember(modelInstance) {
        modelInstance?.let {
            ModelNode(
                modelInstance = it,
                scaleToUnits = 4.5f
            )
        }
    }

    val nodes = rememberNodes {
        add(ground)
        addAll(roads)
        addAll(wetRoads)
        addAll(puddles)
        addAll(laneLines)
        addAll(cityBuildingNodes)
        add(beach)
        add(sea)
        addAll(natureNodes)
        addAll(skyWalls)
        addAll(horizonWalls)
        add(skyCeiling)
        add(sun)
        addAll(rainNodes)
        addAll(characterNodes)

        if (carNode != null) add(carNode)
    }

    val editNodes = remember {
        mutableListOf<CubeNode>()
    }
    val verticalEditNodes = remember {
        mutableListOf<CubeNode>()
    }
    val streamedChunkNodes = remember {
        mutableListOf<CubeNode>()
    }
    var lastChunkX by remember { mutableIntStateOf(Int.MIN_VALUE) }
    var lastChunkZ by remember { mutableIntStateOf(Int.MIN_VALUE) }

    fun refreshChunks(centerX: Int, centerZ: Int) {
        if (centerX == lastChunkX && centerZ == lastChunkZ) return
        nodes.removeAll(streamedChunkNodes)
        streamedChunkNodes.clear()

        for (cx in centerX - 2..centerX + 2) {
            for (cz in centerZ - 2..centerZ + 2) {
                if (abs(cx) <= 1 && abs(cz) <= 1) continue
                val bx = cx * 120f
                val bz = cz * 120f

                streamedChunkNodes.add(
                    CubeNode(engine = engine, size = Size(120f, 0.18f, 120f), materialInstance = groundMaterial).apply {
                        position = Position(bx + 60f, -0.15f, bz + 60f)
                    }
                )
                streamedChunkNodes.add(
                    CubeNode(engine = engine, size = Size(9f, 0.06f, 120f), materialInstance = roadMaterial).apply {
                        position = Position(bx + 60f, -0.015f, bz + 60f)
                    }
                )
                streamedChunkNodes.add(
                    CubeNode(engine = engine, size = Size(120f, 0.06f, 9f), materialInstance = roadMaterial).apply {
                        position = Position(bx + 60f, -0.015f, bz + 60f)
                    }
                )

                for (i in 0 until 4) {
                    val seed = (cx * 73856093) xor (cz * 19349663) xor (i * 83492791)
                    val lx = 14f + (((seed ushr 3) and 95) % 96)
                    val lz = 14f + (((seed ushr 11) and 95) % 96)
                    val h = 8f + ((seed ushr 17) and 31).toFloat()
                    streamedChunkNodes.add(
                        CubeNode(engine = engine, size = Size(10f + (i % 3) * 3f, h, 10f + (i % 2) * 4f), materialInstance = chunkBuildingMaterial).apply {
                            position = Position(bx + lx, h / 2f, bz + lz)
                        }
                    )
                    streamedChunkNodes.add(
                        CubeNode(engine = engine, size = Size(11f + (i % 3) * 3f, 1.2f, 11f + (i % 2) * 4f), materialInstance = chunkRoofMaterial).apply {
                            position = Position(bx + lx, h + 0.6f, bz + lz)
                        }
                    )
                }
            }
        }

        nodes.addAll(streamedChunkNodes)
        lastChunkX = centerX
        lastChunkZ = centerZ
    }

    // Старый редактор построек — сохранён
    LaunchedEffect(World.version) {
        nodes.removeAll(editNodes)
        editNodes.clear()
        nodes.removeAll(verticalEditNodes)
        verticalEditNodes.clear()

        for (i in 0 until World.edits.size()) {
            val key = World.edits.keyAt(i)
            val block = World.edits.valueAt(i)

            val worldX = (key shr 32).toInt()
            val worldY = key.toInt()

            val x = worldX - 24.5f
            val z = worldY + 12.5f

            val materialColor = if (isFlat(block)) {
                floorColor(block, 0.5f, 0.5f, 0f)
            } else {
                wallColor(block, worldX, worldY)
            }

            val material = materialLoader.createColorInstance(materialColor)

            val blockNode = if (isFlat(block)) {
                CubeNode(
                    engine = engine,
                    size = Size(1f, 0.12f, 1f),
                    materialInstance = material
                ).apply {
                    position = Position(x, 0.06f, z)
                }
            } else {
                val height = heightOf(block, worldX, worldY)
                    .coerceAtLeast(1f)

                CubeNode(
                    engine = engine,
                    size = Size(1f, height, 1f),
                    materialInstance = material
                ).apply {
                    position = Position(x, height / 2f, z)
                }
            }

            editNodes.add(blockNode)
            nodes.add(blockNode)
        }

        World.verticalEdits.forEach { (position, block) ->
            val x = position.first - 24.5f
            val z = position.second + 12.5f
            val level = position.third
            val material = materialLoader.createColorInstance(wallColor(block, position.first, position.second))
            val node = CubeNode(
                engine = engine,
                size = Size(1f, 1f, 1f),
                materialInstance = material
            ).apply {
                this.position = Position(x, level + 0.5f, z)
            }
            verticalEditNodes.add(node)
            nodes.add(node)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    cameraYaw += dragAmount.x * 0.006f
                    cameraPitch = (
                        cameraPitch - dragAmount.y * 0.004f
                    ).coerceIn(-0.75f, 0.75f)
                }
            }
    ) {
        Scene(
            modifier = Modifier.fillMaxSize(),
            engine = engine,
            modelLoader = modelLoader,
            cameraNode = cameraNode,
            cameraManipulator = null,
            mainLightNode = rememberMainLightNode(engine),
            childNodes = nodes,
            onFrame = { frameTimeNanos ->

                val dt = if (lastFrameTime == 0L) {
                    0.016f
                } else {
                    ((frameTimeNanos - lastFrameTime) / 1_000_000_000f)
                        .coerceIn(0.001f, 0.05f)
                }

                lastFrameTime = frameTimeNanos

                refreshChunks(
                    floor(playerX / 120f).toInt(),
                    floor(playerZ / 120f).toInt()
                )

                // Анимация падающего дождя
                rainNodes.forEachIndexed { index, drop ->
                    val oldPosition = drop.position
                    var newY = oldPosition.y - (13f + (index % 7) * 0.8f) * dt
                    var newX = oldPosition.x + 0.7f * dt
                    var newZ = oldPosition.z + 0.25f * dt

                    if (newY < 0f) {
                        newY = 18f + (index % 15).toFloat()
                        newX = ((index * 17) % 35 - 17).toFloat()
                        newZ = ((index * 23) % 35 - 17).toFloat()
                    }

                    drop.position = Position(newX, newY, newZ)
                }

                if (!inCar) {
                    val walkSpeed = if (g.sprint) 5f else 2.8f

                    val forwardX = sin(cameraYaw)
                    val forwardZ = -cos(cameraYaw)

                    val rightX = cos(cameraYaw)
                    val rightZ = sin(cameraYaw)

                    val moveX =
                        (forwardX * -g.jy + rightX * g.jx) *
                            walkSpeed * dt

                    val moveZ =
                        (forwardZ * -g.jy + rightZ * g.jx) *
                            walkSpeed * dt

                    playerX += moveX
                    playerZ += moveZ

                    if (abs(moveX) + abs(moveZ) > 0.0001f) {
                        playerYaw = atan2(moveX, -moveZ)
                    }

                    if (World.flying) {
                        World.eh = (
                            World.eh + World.vz * 6f * dt
                        ).coerceIn(-200f, 300f)
                    } else {
                        World.eh = 0.5f
                        World.vz = 0f
                    }

                    playerHeight = World.eh + 0.55f

                    val charY = if (firstPerson) -100f else playerHeight

                    val rotation = Rotation(
                        y = Math.toDegrees(playerYaw.toDouble()).toFloat()
                    )

                    playerBody.position = Position(playerX, charY, playerZ)
                    playerHead.position = Position(playerX, charY + 0.72f, playerZ)
                    playerHair.position = Position(playerX, charY + 1.02f, playerZ - 0.015f)

                    eyeLeft.position = Position(playerX - 0.14f, charY + 0.76f, playerZ - 0.245f)
                    eyeRight.position = Position(playerX + 0.14f, charY + 0.76f, playerZ - 0.245f)

                    pupilLeft.position = Position(playerX - 0.14f, charY + 0.75f, playerZ - 0.275f)
                    pupilRight.position = Position(playerX + 0.14f, charY + 0.75f, playerZ - 0.275f)

                    eyebrowLeft.position = Position(playerX - 0.14f, charY + 0.88f, playerZ - 0.265f)
                    eyebrowRight.position = Position(playerX + 0.14f, charY + 0.88f, playerZ - 0.265f)

                    mouth.position = Position(playerX, charY + 0.55f, playerZ - 0.26f)

                    stringLeft.position = Position(playerX - 0.13f, charY + 0.08f, playerZ - 0.225f)
                    stringRight.position = Position(playerX + 0.13f, charY + 0.08f, playerZ - 0.225f)

                    legLeft.position = Position(playerX - 0.18f, charY - 0.65f, playerZ)
                    legRight.position = Position(playerX + 0.18f, charY - 0.65f, playerZ)

                    characterNodes.forEach {
                        it.rotation = rotation
                    }

                    val dx = playerX - carX
                    val dz = playerZ - carZ

                    nearCar = sqrt(dx * dx + dz * dz) < 3.5f

                    World.px = playerX + 24.5f
                    World.py = playerZ - 12.5f
                    World.pa = cameraYaw - (PI.toFloat() / 2f)
                    World.pitch = cameraPitch

                    if (firstPerson) {
                        cameraNode.position = Position(
                            playerX,
                            playerHeight + 0.52f,
                            playerZ + 0.12f
                        )

                        cameraNode.lookAt(
                            Position(
                                playerX + sin(cameraYaw) * 12f,
                                playerHeight + 0.52f + sin(cameraPitch) * 12f,
                                playerZ - cos(cameraYaw) * 12f
                            )
                        )
                    } else {
                        cameraNode.position = Position(
                            playerX - sin(cameraYaw) * 6.5f,
                            3.2f + sin(cameraPitch) * 4f,
                            playerZ + cos(cameraYaw) * 6.5f
                        )

                        cameraNode.lookAt(
                            Position(
                                playerX + sin(cameraYaw) * 1.5f,
                                1.1f + sin(cameraPitch) * 2f,
                                playerZ - cos(cameraYaw) * 1.5f
                            )
                        )
                    }
                } else {
                    val targetSpeed = throttle * 16f

                    carSpeed += (targetSpeed - carSpeed) *
                        (dt * 2.5f).coerceAtMost(1f)

                    carYaw += g.jx * carSpeed * 0.25f * dt

                    carX += sin(carYaw) * carSpeed * dt
                    carZ -= cos(carYaw) * carSpeed * dt

                    carNode?.position = Position(carX, 0.35f, carZ)

                    carNode?.rotation = Rotation(
                        y = Math.toDegrees(carYaw.toDouble()).toFloat()
                    )

                    cameraNode.position = Position(
                        carX - sin(carYaw) * 8f,
                        3.2f + sin(cameraPitch) * 4f,
                        carZ + cos(carYaw) * 8f
                    )

                    cameraNode.lookAt(
                        Position(
                            carX + sin(carYaw) * 2f,
                            1.1f + sin(cameraPitch) * 2f,
                            carZ - cos(carYaw) * 2f
                        )
                    )
                }
            }
        )

        if (!inCar && nearCar) {
            Button(
                onClick = {
                    inCar = true
                    carSpeed = 0f
                    throttle = 0f
                    World.flying = false
                    World.vz = 0f
                    g.jx = 0f
                    g.jy = 0f
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 105.dp)
            ) {
                Text("🚗 Сесть в BMW M5 CS")
            }
        }

        if (inCar) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Скорость: ${(abs(carSpeed) * 8f).toInt()} км/ч",
                    color = Color.White,
                    modifier = Modifier
                        .background(Color(0xAA111111), RoundedCornerShape(8.dp))
                        .padding(8.dp)
                )

                DriveButton(
                    label = "ГАЗ",
                    color = Color(0xFF168A45),
                    onPressed = { throttle = 1f },
                    onReleased = { throttle = 0f }
                )

                DriveButton(
                    label = "ТОРМОЗ",
                    color = Color(0xFFB3261E),
                    onPressed = { throttle = 0f },
                    onReleased = {}
                )

                DriveButton(
                    label = "ЗАДНИЙ ХОД",
                    color = Color(0xFF455A64),
                    onPressed = { throttle = -0.45f },
                    onReleased = { throttle = 0f }
                )

                Button(
                    onClick = {
                        inCar = false
                        throttle = 0f
                        carSpeed = 0f
                        playerX = carX + 2f
                        playerZ = carZ + 1f
                        g.jx = 0f
                        g.jy = 0f
                    }
                ) {
                    Text("Выйти из машины")
                }
            }
        }

        Button(
            onClick = { firstPerson = !firstPerson },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 58.dp, end = 10.dp)
        ) {
            Text(if (firstPerson) "👁 1-е лицо" else "👤 3-е лицо")
        }

        if (modelInstance == null) {
            Text(
                "BMW не загрузилась. Проверь models/bmw_m5_cs_f90.glb",
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .background(Color(0xAA990000))
                    .padding(8.dp)
            )
        }

        Text(
            "VERZU 3D CITY",
            color = Color.White,
            fontSize = 14.sp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .background(Color(0x99000000), RoundedCornerShape(8.dp))
                .padding(8.dp)
        )
    }
}

@Composable
private fun DriveButton(
    label: String,
    color: Color,
    onPressed: () -> Unit,
    onReleased: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(112.dp)
            .height(54.dp)
            .background(color, RoundedCornerShape(12.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onPressed()
                        tryAwaitRelease()
                        onReleased()
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = Color.White,
            fontSize = 13.sp
        )
    }
}
