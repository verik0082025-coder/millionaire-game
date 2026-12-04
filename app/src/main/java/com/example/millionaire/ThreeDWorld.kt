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
import kotlin.math.cos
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

    val bodyMaterial = remember(materialLoader) {
        materialLoader.createColorInstance(Color(0xFF2878D0))
    }

    val skinMaterial = remember(materialLoader) {
        materialLoader.createColorInstance(Color(0xFFE6B98A))
    }

    val legMaterial = remember(materialLoader) {
        materialLoader.createColorInstance(Color(0xFF20232A))
    }

    val buildingMaterials = remember(materialLoader) {
        listOf(
            Color(0xFF8D9AA5),
            Color(0xFFB7A58D),
            Color(0xFF697D8C),
            Color(0xFFD0C5B5),
            Color(0xFF777D86),
            Color(0xFF9B806E)
        ).map {
            materialLoader.createColorInstance(it)
        }
    }

    var playerX by remember { mutableFloatStateOf(0f) }
    var playerZ by remember { mutableFloatStateOf(8f) }

    var playerHeight by remember { mutableFloatStateOf(1.05f) }

    var cameraYaw by remember { mutableFloatStateOf(0f) }
    var cameraPitch by remember { mutableFloatStateOf(0f) }

    var carX by remember { mutableFloatStateOf(0f) }
    var carZ by remember { mutableFloatStateOf(-2f) }
    var carYaw by remember { mutableFloatStateOf(0f) }
    var carSpeed by remember { mutableFloatStateOf(0f) }

    var throttle by remember { mutableFloatStateOf(0f) }
    var inCar by remember { mutableStateOf(false) }
    var nearCar by remember { mutableStateOf(false) }

    var lastFrameTime by remember { mutableLongStateOf(0L) }

    val cameraNode = rememberCameraNode(engine) {
        position = Position(0f, 3.2f, 14f)
        lookAt(Position(0f, 1f, 0f))
    }

    val ground = remember(engine, groundMaterial) {
        CubeNode(
            engine = engine,
            size = Size(100f, 0.2f, 100f),
            materialInstance = groundMaterial
        ).apply {
            position = Position(0f, -0.15f, 0f)
        }
    }

    val mainRoad = remember(engine, roadMaterial) {
        CubeNode(
            engine = engine,
            size = Size(10f, 0.05f, 90f),
            materialInstance = roadMaterial
        ).apply {
            position = Position(0f, -0.025f, 0f)
        }
    }

    val crossRoad = remember(engine, roadMaterial) {
        CubeNode(
            engine = engine,
            size = Size(75f, 0.05f, 9f),
            materialInstance = roadMaterial
        ).apply {
            position = Position(0f, 0f, 0f)
        }
    }

    val laneLines = remember(engine, lineMaterial) {
        buildList {
            for (z in -40..40 step 5) {
                add(
                    CubeNode(
                        engine = engine,
                        size = Size(0.18f, 0.025f, 2.2f),
                        materialInstance = lineMaterial
                    ).apply {
                        position = Position(0f, 0.025f, z.toFloat())
                    }
                )
            }
        }
    }

    val cityBuildings = remember(engine, buildingMaterials) {
        buildList {
            val xPositions = listOf(-22f, -14f, 14f, 22f)
            val zPositions = listOf(-32f, -20f, -9f, 10f, 21f, 32f)

            var index = 0

            for (x in xPositions) {
                for (z in zPositions) {
                    val height = 7f + ((index * 7) % 14)
                    val width = 5f + ((index % 3) * 0.8f)
                    val depth = 6f + ((index % 2) * 1.5f)

                    add(
                        CubeNode(
                            engine = engine,
                            size = Size(width, height, depth),
                            materialInstance =
                                buildingMaterials[index % buildingMaterials.size]
                        ).apply {
                            position = Position(x, height / 2f, z)
                        }
                    )

                    index++
                }
            }
        }
    }

    val playerBody = remember(engine, bodyMaterial) {
        CubeNode(
            engine = engine,
            size = Size(0.55f, 0.85f, 0.35f),
            materialInstance = bodyMaterial
        )
    }

    val playerHead = remember(engine, skinMaterial) {
        CubeNode(
            engine = engine,
            size = Size(0.32f, 0.32f, 0.32f),
            materialInstance = skinMaterial
        )
    }

    val playerLegLeft = remember(engine, legMaterial) {
        CubeNode(
            engine = engine,
            size = Size(0.19f, 0.48f, 0.22f),
            materialInstance = legMaterial
        )
    }

    val playerLegRight = remember(engine, legMaterial) {
        CubeNode(
            engine = engine,
            size = Size(0.19f, 0.48f, 0.22f),
            materialInstance = legMaterial
        )
    }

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
        add(mainRoad)
        add(crossRoad)
        addAll(laneLines)
        addAll(cityBuildings)

        add(playerBody)
        add(playerHead)
        add(playerLegLeft)
        add(playerLegRight)

        if (carNode != null) {
            add(carNode)
        }
    }

    val editNodes = remember {
        mutableListOf<CubeNode>()
    }

    // Обновление построенных игроком блоков.
    LaunchedEffect(World.version) {
        nodes.removeAll(editNodes)
        editNodes.clear()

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

                    // Полёт и вертикальное перемещение.
                    if (World.flying) {
                        World.eh = (
                            World.eh + World.vz * 6f * dt
                        ).coerceIn(0.5f, 40f)
                    } else {
                        World.eh = 0.5f
                        World.vz = 0f
                    }

                    playerHeight = World.eh + 0.55f

                    playerBody.position =
                        Position(playerX, playerHeight, playerZ)

                    playerHead.position =
                        Position(playerX, playerHeight + 0.6f, playerZ)

                    playerLegLeft.position =
                        Position(playerX - 0.15f, playerHeight - 0.65f, playerZ)

                    playerLegRight.position =
                        Position(playerX + 0.15f, playerHeight - 0.65f, playerZ)

                    val dx = playerX - carX
                    val dz = playerZ - carZ

                    nearCar = sqrt(dx * dx + dz * dz) < 3.5f

                    // Синхронизация координат со старым редактором.
                    World.px = playerX + 24.5f
                    World.py = playerZ - 12.5f
                    World.pa = cameraYaw - (PI.toFloat() / 2f)
                    World.pitch = cameraPitch

                    val cameraDistance = 6.5f

                    cameraNode.position = Position(
                        playerX - sin(cameraYaw) * cameraDistance,
                        3.2f + sin(cameraPitch) * 4f,
                        playerZ + cos(cameraYaw) * cameraDistance
                    )

                    cameraNode.lookAt(
                        Position(
                            playerX + sin(cameraYaw) * 1.5f,
                            1.1f + sin(cameraPitch) * 2f,
                            playerZ - cos(cameraYaw) * 1.5f
                        )
                    )
                } else {
                    val targetSpeed = throttle * 16f

                    carSpeed += (targetSpeed - carSpeed) *
                        (dt * 2.5f).coerceAtMost(1f)

                    carYaw += g.jx * carSpeed * 0.25f * dt

                    carX += sin(carYaw) * carSpeed * dt
                    carZ -= cos(carYaw) * carSpeed * dt

                    carNode?.position =
                        Position(carX, 0.35f, carZ)

                    carNode?.rotation =
                        Rotation(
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
                        .background(
                            Color(0xAA111111),
                            RoundedCornerShape(8.dp)
                        )
                        .padding(8.dp)
                )

                DriveButton(
                    label = "ГАЗ",
                    color = Color(0xFF168A45),
                    onPressed = {
                        throttle = 1f
                    },
                    onReleased = {
                        throttle = 0f
                    }
                )

                DriveButton(
                    label = "ТОРМОЗ",
                    color = Color(0xFFB3261E),
                    onPressed = {
                        throttle = 0f
                    },
                    onReleased = {}
                )

                DriveButton(
                    label = "ЗАДНИЙ ХОД",
                    color = Color(0xFF455A64),
                    onPressed = {
                        throttle = -0.45f
                    },
                    onReleased = {
                        throttle = 0f
                    }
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
                .background(
                    Color(0x99000000),
                    RoundedCornerShape(8.dp)
                )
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
            .background(
                color,
                RoundedCornerShape(12.dp)
            )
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
