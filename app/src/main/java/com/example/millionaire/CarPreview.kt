package com.example.millionaire

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sceneview.Scene
import io.github.sceneview.rememberCameraManipulator
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberModelLoader
import io.github.sceneview.rememberNodes
import io.github.sceneview.node.ModelNode

@Composable
fun CarPreviewScreen(onBack: () -> Unit) {
    val engine = rememberEngine()
    val modelLoader = rememberModelLoader(engine)

    val modelInstance = remember(modelLoader) {
        runCatching {
            modelLoader.createModelInstance(
                assetFileLocation = "models/bmw_m5_cs_f90.glb"
            )
        }.getOrNull()
    }

    val nodes = rememberNodes {
        if (modelInstance != null) {
            add(
                ModelNode(
                    modelInstance = modelInstance,
                    scaleToUnits = 3.5f
                )
            )
        }
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF101820))) {
        Scene(
            modifier = Modifier.fillMaxSize(),
            engine = engine,
            modelLoader = modelLoader,
            cameraManipulator = rememberCameraManipulator(),
            childNodes = nodes
        )

        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(onClick = onBack) {
                Text("Назад")
            }

            Text(
                "BMW M5 CS (F90)",
                color = Color.White,
                fontSize = 20.sp
            )

            if (modelInstance == null) {
                Text(
                    "Не удалось загрузить модель",
                    color = Color(0xFFFF7777)
                )
            }
        }

        if (modelInstance == null) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = Color.White
            )
        }
    }
}

