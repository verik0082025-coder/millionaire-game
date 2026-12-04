package com.example.millionaire

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { App() } }
    }
}

data class Outfit(val name: String, val price: Double, val mult: Double, val color: Color)
data class Biz(val name: String, val price: Double, val income: Double)

val OUTFITS = listOf(
    Outfit("Футболка", 0.0, 1.0, Color(0xFF42A5F5)),
    Outfit("Худи", 500.0, 1.1, Color(0xFF212121)),
    Outfit("Пиджак", 30000.0, 1.3, Color(0xFF6A1B9A)),
    Outfit("Золотой костюм", 300000.0, 1.6, Color(0xFFFFC107))
)
val BIZ = listOf(
    Biz("Киоск", 20000.0, 200.0),
    Biz("Кафе", 200000.0, 2500.0),
    Biz("Отель", 2000000.0, 30000.0)
)

fun fmt(v: Double): String = String.format("%,.0f ₽", v)

class Game {
    var money by mutableStateOf(0.0)
    var mode by mutableStateOf(1)
    var base by mutableStateOf(0.0)
    var monthly by mutableStateOf(0.0)
    var clock by mutableStateOf(0.0)
    var monthT by mutableStateOf(0.0)
    var vipDays by mutableStateOf(0)
    var vipT = 0.0
    var outfit by mutableStateOf(0)
    var coins by mutableStateOf(0.0)
    var price by mutableStateOf(100.0)
    var px by mutableStateOf(0f)
    var py by mutableStateOf(200f)
    var cam by mutableStateOf(0f)
    var jx by mutableStateOf(0f)
    var jy by mutableStateOf(0f)
    var sprint by mutableStateOf(false)
    val owned = mutableStateListOf(true, false, false, false)
    val bizLevel = mutableStateListOf(0, 0, 0)

    val mult: Double get() = OUTFITS[outfit].mult * (if (vipDays > 0) 2.0 else 1.0)
    val income: Double
        get() {
            var s = base
            for (i in BIZ.indices) s += bizLevel[i] * BIZ[i].income
            return s * mult
        }

    fun start(m: Int, o: Int) {
        mode = m; money = 0.0; clock = 0.0; monthT = 0.0; vipDays = 0; vipT = 0.0
        outfit = 0; coins = 0.0; price = 100.0
        px = 0f; py = 200f; cam = 0f; jx = 0f; jy = 0f
        base = 0.0; monthly = 0.0
        if (m == 1 && o == 0) base = 3600.0
        if (m == 1 && o == 1) monthly = 1_000_000.0
        if (m == 2) base = 500.0
        for (i in owned.indices) owned[i] = i == 0
        for (i in bizLevel.indices) bizLevel[i] = 0
    }

    fun update(dt: Double) {
        clock += dt
        money += income * dt
        if (monthly > 0) {
            monthT += dt
            if (monthT >= 720) { monthT -= 720; money += monthly * mult }
        }
        if (vipDays > 0) {
            vipT += dt
            if (vipT >= 60) { vipT = 0.0; vipDays -= 1 }
        }
        price = (price * (1 + Random.nextDouble(-0.01, 0.01))).coerceIn(10.0, 100000.0)
        val a = (-cam * PI / 180.0).toFloat()
        val wx = jx * cos(a) - jy * sin(a)
        val wy = jx * sin(a) + jy * cos(a)
        val step = (if (sprint) 380f else 220f) * dt.toFloat()
        px = (px + wx * step).coerceIn(-1000f, 1000f)
        py = (py + wy * step).coerceIn(-130f, 900f)
    }
}

@Composable
fun App() {
    val g = remember { Game() }
    var screen by remember { mutableStateOf("menu") }
    LaunchedEffect(screen) {
        while (screen == "game") {
            delay(33)
            g.update(0.033)
        }
    }
    Box(Modifier.fillMaxSize()) {
        when (screen) {
            "menu" -> { Scenery(); MenuScreen { screen = "modes" } }
            "modes" -> { Scenery(); ModesScreen(g, { screen = "game" }, { screen = "menu" }) }
            else -> GameScreen(g) { screen = "menu" }
        }
    }
}

@Composable
fun Scenery() {
    val t by rememberInfiniteTransition(label = "wave").animateFloat(
        initialValue = 0f,
        targetValue = 6.28f,
        animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Restart),
        label = "t"
    )
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Color(0xFFFF8A65))
        drawRect(Color(0xFFFFB74D), Offset(0f, size.height * 0.25f), Size(size.width, size.height * 0.2f))
        val c = Offset(size.width * 0.5f, size.height * 0.5f)
        drawCircle(Color(0xFFFFF176), size.height * 0.12f, c)
        val sea = size.height * 0.5f
        drawRect(Color(0xFF1E88E5), Offset(0f, sea), Size(size.width, size.height - sea))
        var x = 0f
        while (x < size.width) {
            drawCircle(Color(0x66FFFFFF), 6f, Offset(x, sea + 20f + sin(x / 40f + t) * 8f))
            x += 30f
        }
        drawRect(Color(0xFFE8B96B), Offset(0f, size.height * 0.85f), Size(size.width, size.height * 0.15f))
    }
}

@Composable
fun MenuScreen(onPlay: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        Arrangement.Center,
        Alignment.CenterHorizontally
    ) {
        Text("VERZU", fontSize = 48.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Text("ROLEPLAY", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD50000))
        Spacer(Modifier.height(16.dp))
        Button(onClick = onPlay) { Text("Играть", fontSize = 22.sp) }
    }
}

@Composable
fun ModesScreen(g: Game, onStart: () -> Unit, onBack: () -> Unit) {
    val cc = CardDefaults.cardColors(containerColor = Color(0xDDFFFFFF), contentColor = Color.Black)
    Row(
        Modifier.fillMaxSize().padding(24.dp),
        Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        Alignment.CenterVertically
    ) {
        Card(Modifier.width(260.dp), colors = cc) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Режим 1: что выберешь?", fontWeight = FontWeight.Bold)
                Button(onClick = { g.start(1, 0); onStart() }, modifier = Modifier.fillMaxWidth()) { Text("1 ₽ в секунду") }
                Button(onClick = { g.start(1, 1); onStart() }, modifier = Modifier.fillMaxWidth()) { Text("1 млн в месяц") }
            }
        }
        Card(Modifier.width(260.dp), colors = cc) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Режим 2: а что если ты попробуешь стать миллионером?", fontWeight = FontWeight.Bold)
                Button(onClick = { g.start(2, 0); onStart() }, modifier = Modifier.fillMaxWidth()) { Text("Попробовать") }
                TextButton(onClick = onBack) { Text("Назад") }
            }
        }
    }
}

val PALMS = listOf(
    Offset(-600f, -50f), Offset(-300f, 150f), Offset(300f, -30f), Offset(700f, 200f),
    Offset(-750f, 600f), Offset(100f, 700f), Offset(850f, 650f), Offset(-100f, 450f)
)

fun DrawScope.drawWorld(t: Float) {
    drawRect(Color(0xFF29B6F6), Offset(-3000f, -3000f), Size(6000f, 2850f))
    drawRect(Color(0xAAFFFFFF), Offset(-3000f, -165f), Size(6000f, 18f))
    drawRect(Color(0xFFE8B96B), Offset(-3000f, -150f), Size(6000f, 4000f))
    drawRect(Color(0xFF8D6E63), Offset(500f, -520f), Size(120f, 370f))
    val fc = Offset(560f, -650f)
    drawCircle(Color.White, 130f, fc, style = Stroke(6f))
    for (i in 0 until 8) {
        val a = t * 0.3f + i * 0.7854f
        drawLine(Color.White, fc, Offset(fc.x + cos(a) * 130f, fc.y + sin(a) * 130f), 4f)
    }
    val bld = listOf(Offset(-900f, 300f), Offset(-500f, 380f), Offset(500f, 330f))
    for (b in bld) {
        drawRect(Color(0xFF37474F), b, Size(300f, 200f))
        drawRect(Color(0xFFE040FB), b, Size(300f, 200f), style = Stroke(8f))
    }
    for (i in 0 until 4) {
        val u = Offset(-200f + i * 160f, 60f)
        drawCircle(if (i % 2 == 0) Color(0xFFEF5350) else Color.White, 40f, u)
    }
    for (p in PALMS) {
        for (i in 0 until 6) {
            val a = i * 1.0472f + 0.3f
            drawLine(Color(0xFF2E7D32), p, Offset(p.x + cos(a) * 80f, p.y + sin(a) * 80f), 16f)
        }
        drawCircle(Color(0xFF6D4C41), 14f, p)
    }
}

@Composable
fun Joystick(g: Game) {
    Box(
        Modifier.size(110.dp).background(Color(0x66000000), CircleShape).pointerInput(Unit) {
            detectDragGestures(
                onDragEnd = { g.jx = 0f; g.jy = 0f },
                onDragCancel = { g.jx = 0f; g.jy = 0f }
            ) { change, _ ->
                change.consume()
                val r = size.width / 2f
                val vx = (change.position.x - r) / r
                val vy = (change.position.y - r) / r
                val len = sqrt(vx * vx + vy * vy)
                val k = if (len > 1f) 1f / len else 1f
                g.jx = vx * k
                g.jy = vy * k
            }
        }
    ) {
        Box(
            Modifier.align(Alignment.Center)
                .offset { IntOffset((g.jx * 36.dp.toPx()).roundToInt(), (g.jy * 36.dp.toPx()).roundToInt()) }
                .size(44.dp).background(Color(0xAAFFFFFF), CircleShape)
        )
    }
}

@Composable
fun Buy(label: String, price: Double, g: Game, onBuy: () -> Unit) {
    Button(
        onClick = { g.money -= price; onBuy() },
        enabled = g.money >= price,
        modifier = Modifier.fillMaxWidth()
    ) { Text("$label — ${fmt(price)}", fontSize = 13.sp) }
}

@Composable
fun Panel(panel: String, g: Game) {
    when (panel) {
        "shop" -> {
            Text("Магазин", fontWeight = FontWeight.Bold)
            Text("VIP: доход x2, осталось дней: ${g.vipDays}", fontSize = 12.sp)
            Buy("💎 VIP на 14 дней", 500000.0, g) { g.vipDays += 14 }
        }
        "biz" -> {
            Text("Бизнесы", fontWeight = FontWeight.Bold)
            BIZ.forEachIndexed { i, b ->
                Buy("${b.name} (ур. ${g.bizLevel[i]}, +${fmt(b.income)}/сек)", b.price * (g.bizLevel[i] + 1), g) {
                    g.bizLevel[i] = g.bizLevel[i] + 1
                }
            }
        }
        "crypto" -> {
            Text("Крипта", fontWeight = FontWeight.Bold)
            Text("Курс: ${fmt(g.price)}")
            Text("Монет: ${String.format("%.3f", g.coins)} (${fmt(g.coins * g.price)})")
            Button(
                onClick = { g.coins += g.money / g.price; g.money = 0.0 },
                enabled = g.money > 0,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Купить на все деньги") }
            Button(
                onClick = { g.money += g.coins * g.price; g.coins = 0.0 },
                enabled = g.coins > 0,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Продать всё") }
        }
        "clothes" -> {
            Text("Одежда", fontWeight = FontWeight.Bold)
            OUTFITS.forEachIndexed { i, o ->
                if (g.owned[i]) {
                    Button(
                        onClick = { g.outfit = i },
                        enabled = g.outfit != i,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Надеть: ${o.name} (x${o.mult})", fontSize = 13.sp) }
                } else {
                    Buy("${o.name} (x${o.mult})", o.price, g) { g.owned[i] = true; g.outfit = i }
                }
            }
        }
    }
}

@Composable
fun GameScreen(g: Game, onBack: () -> Unit) {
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
        Canvas(
            Modifier.fillMaxSize().pointerInput(Unit) {
                detectDragGestures { _, d -> g.cam += d.x * 0.25f }
            }
        ) {
            val c = Offset(size.width / 2f, size.height / 2f)
            withTransform({
                translate(c.x, c.y)
                rotate(g.cam, Offset.Zero)
                translate(-g.px, -g.py)
            }) { drawWorld(g.clock.toFloat()) }
            drawCircle(Color(0x44000000), 24f, Offset(c.x, c.y + 18f))
            drawRect(OUTFITS[g.outfit].color, Offset(c.x - 18f, c.y - 10f), Size(36f, 34f))
            drawCircle(Color(0xFFFFCC99), 14f, Offset(c.x, c.y - 18f))
            drawRect(Color.Black, Offset(c.x - 14f, c.y - 34f), Size(28f, 10f))
        }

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
