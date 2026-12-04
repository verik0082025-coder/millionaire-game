package com.example.millionaire

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

val FP_MAP = listOf(
    "~~~~~~~~~~~~~~~~~~~~",
    "~~~~~~~~~~~~~~~~~~~~",
    "#..................#",
    "#...3.........3....#",
    "#..................#",
    "#......2222........#",
    "#..3...2..2....3...#",
    "#......2222........#",
    "#..................#",
    "#.....3......3.....#",
    "#..................#",
    "#.1111........1111.#",
    "#.1..1........1..1.#",
    "#.1111...3....1111.#",
    "#..................#",
    "####################"
)

fun fpCell(x: Int, y: Int): Char = FP_MAP.getOrNull(y)?.getOrNull(x) ?: '#'

fun fpFree(x: Float, y: Float): Boolean = x > 0f && y > 0f && fpCell(x.toInt(), y.toInt()) == '.'

fun fpShade(c: Color, k: Float): Color {
    val m = k.coerceIn(0f, 1f)
    return Color(c.red * m, c.green * m, c.blue * m, 1f)
}

@Composable
fun FirstPersonView(g: Game) {
    var x by remember { mutableStateOf(10.5f) }
    var y by remember { mutableStateOf(8.5f) }
    var ang by remember { mutableStateOf(-1.5708f) }
    val pif = PI.toFloat()

    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    val dt = ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                    val fwd = -g.jy
                    val str = g.jx
                    val sp = (if (g.sprint) 4.5f else 2.5f) * dt
                    val dx = (cos(ang) * fwd - sin(ang) * str) * sp
                    val dy = (sin(ang) * fwd + cos(ang) * str) * sp
                    val mx = if (dx > 0f) 0.2f else -0.2f
                    val my = if (dy > 0f) 0.2f else -0.2f
                    if (fpFree(x + dx + mx, y)) x += dx
                    if (fpFree(x, y + dy + my)) y += dy
                }
                last = now
            }
        }
    }

    Canvas(
        Modifier.fillMaxSize().pointerInput(Unit) {
            detectDragGestures { change, d ->
                change.consume()
                ang += d.x * 0.006f
            }
        }
    ) {
        val w = size.width
        val h = size.height
        val horizon = h * 0.5f

        drawRect(
            Brush.verticalGradient(
                listOf(Color(0xFFFF7043), Color(0xFFFFB74D), Color(0xFFFFE0B2)), 0f, horizon
            ),
            Offset(0f, 0f), Size(w, horizon)
        )

        var sd = -1.5708f - ang
        while (sd > pif) sd -= 2 * pif
        while (sd < -pif) sd += 2 * pif
        if (abs(sd) < 1.2f) {
            val sxp = w / 2f + tan(sd) / 0.66f * (w / 2f)
            drawCircle(Color(0x44FFF176), h * 0.16f, Offset(sxp, h * 0.42f))
            drawCircle(Color(0xFFFFF176), h * 0.08f, Offset(sxp, h * 0.42f))
        }

        drawRect(
            Brush.verticalGradient(listOf(Color(0xFF0D47A1), Color(0xFF4FC3F7)), h * 0.46f, horizon),
            Offset(0f, h * 0.46f), Size(w, h * 0.04f)
        )
        drawRect(
            Brush.verticalGradient(listOf(Color(0xFFF7E3B5), Color(0xFFD7A860)), horizon, h),
            Offset(0f, horizon), Size(w, h - horizon)
        )

        val n = 160
        val cw = w / n
        val dirX = cos(ang)
        val dirY = sin(ang)
        val plX = -dirY * 0.66f
        val plY = dirX * 0.66f

        for (i in 0 until n) {
            val camX = 2f * i / n - 1f
            val rdx = dirX + plX * camX
            val rdy = dirY + plY * camX
            var mx = x.toInt()
            var my = y.toInt()
            val ddx = if (rdx == 0f) 1e9f else abs(1f / rdx)
            val ddy = if (rdy == 0f) 1e9f else abs(1f / rdy)
            val stx: Int
            val sty: Int
            var sdx: Float
            var sdy: Float
            if (rdx < 0f) { stx = -1; sdx = (x - mx) * ddx } else { stx = 1; sdx = (mx + 1f - x) * ddx }
            if (rdy < 0f) { sty = -1; sdy = (y - my) * ddy } else { sty = 1; sdy = (my + 1f - y) * ddy }
            var side = 0
            var hit = '#'
            var guard = 0
            while (guard < 40) {
                if (sdx < sdy) { sdx += ddx; mx += stx; side = 0 } else { sdy += ddy; my += sty; side = 1 }
                val c = fpCell(mx, my)
                if (c != '.') { hit = c; break }
                guard++
            }
            val dist = (if (side == 0) sdx - ddx else sdy - ddy).coerceAtLeast(0.05f)
            val lineH = h / dist
            val bottom = horizon + lineH * 0.5f
            val xs = i * cw
            val k = (1f / (1f + dist * 0.1f)).coerceIn(0.3f, 1f) * (if (side == 1) 0.8f else 1f)

            when (hit) {
                '~' -> {}
                '3' -> {
                    val trunkTop = bottom - lineH * 0.7f
                    val leafTop = bottom - lineH * 1.2f
                    drawRect(fpShade(Color(0xFF6D4C41), k), Offset(xs, trunkTop), Size(cw + 1f, bottom - trunkTop))
                    drawRect(fpShade(Color(0xFF2E7D32), k), Offset(xs, leafTop), Size(cw + 1f, trunkTop - leafTop))
                }
                '2' -> {
                    drawRect(fpShade(Color(0xFF7B1FA2), k), Offset(xs, bottom - lineH), Size(cw + 1f, lineH))
                    drawRect(fpShade(Color(0xFFE040FB), k), Offset(xs, bottom - lineH), Size(cw + 1f, lineH * 0.06f))
                }
                '1' -> drawRect(fpShade(Color(0xFFBCAAA4), k), Offset(xs, bottom - lineH), Size(cw + 1f, lineH))
                else -> drawRect(fpShade(Color(0xFF546E7A), k), Offset(xs, bottom - lineH), Size(cw + 1f, lineH))
            }
        }
    }
}

@Composable
fun FirstPersonScreen(g: Game, onBack: () -> Unit) {
    var panel by remember { mutableStateOf("") }
    var won by remember { mutableStateOf(false) }
    val cc = CardDefaults.cardColors(containerColor = Color(0xEEFFFFFF), contentColor = Color.Black)
    val menuMod = Modifier.width(140.dp).height(36.dp)
    val pad = PaddingValues(4.dp)

    if (g.mode == 2 && g.money >= 1_000_000 && !won) {
        AlertDialog(
            onDismissRequest = { won = true },
            confirmButton = { TextButton(onClick = { won = true }) { Text("Играть дальше") } },
            title = { Text("Ты миллионер!") },
            text = { Text("Ты накопил 1 000 000 ₽") }
        )
    }

    Box(Modifier.fillMaxSize()) {
        FirstPersonView(g)

        Row(
            Modifier.align(Alignment.TopCenter).padding(top = 8.dp)
                .background(Color(0xDD1B5E20), RoundedCornerShape(14.dp))
                .border(2.dp, Color(0xFF00E676), RoundedCornerShape(14.dp))
                .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(fmt(g.money), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = { panel = "shop" },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(36.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676))
            ) { Text("+", fontSize = 22.sp, color = Color.Black) }
        }
        if (g.monthly > 0) {
            Text(
                "Выплата через ${(720 - g.monthT).toInt()} сек",
                Modifier.align(Alignment.TopCenter).padding(top = 56.dp),
                color = Color.White, fontSize = 12.sp
            )
        }

        Button(
            onClick = { panel = if (panel == "shop") "" else "shop" },
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
        ) { Text("🛒 Магазин ›") }

        Column(
            Modifier.align(Alignment.TopStart).padding(start = 8.dp, top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(onClick = onBack, modifier = Modifier.width(100.dp).height(32.dp), contentPadding = pad) {
                Text("← Выход", fontSize = 12.sp)
            }
            Spacer(Modifier.height(2.dp))
            Button(onClick = { panel = if (panel == "biz") "" else "biz" }, modifier = menuMod, contentPadding = pad) { Text("🏬 Бизнесы ›", fontSize = 13.sp) }
            Button(onClick = { panel = if (panel == "clothes") "" else "clothes" }, modifier = menuMod, contentPadding = pad) { Text("👕 Одежда ›", fontSize = 13.sp) }
            Button(onClick = { panel = if (panel == "crypto") "" else "crypto" }, modifier = menuMod, contentPadding = pad) { Text("₿ Крипта ›", fontSize = 13.sp) }
        }

        if (panel.isNotEmpty()) {
            Card(
                Modifier.align(Alignment.Center).width(320.dp).heightIn(max = 230.dp),
                colors = cc
            ) {
                Column(
                    Modifier.padding(12.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Panel(panel, g)
                    TextButton(onClick = { panel = "" }) { Text("Закрыть") }
                }
            }
        }

        Box(Modifier.align(Alignment.BottomStart).padding(start = 24.dp, bottom = 52.dp)) { Joystick(g) }
        Text(
            if (g.vipDays > 0) "💎 VIP активен: ${g.vipDays} дн." else "💎 VIP не куплен",
            Modifier.align(Alignment.BottomStart).padding(8.dp)
                .background(Color(0xCC4A148C), RoundedCornerShape(8.dp)).padding(8.dp),
            color = Color.White, fontSize = 12.sp
        )
        Box(
            Modifier.align(Alignment.BottomEnd).padding(24.dp).size(76.dp)
                .background(Color(0x99000000), CircleShape)
                .pointerInput(Unit) {
                    detectTapGestures(onPress = { g.sprint = true; tryAwaitRelease(); g.sprint = false })
                },
            contentAlignment = Alignment.Center
        ) { Text("🏃", fontSize = 30.sp) }
    }
}
