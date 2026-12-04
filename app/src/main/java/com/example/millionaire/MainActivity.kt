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
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { App() } }
    }
}

data class Outfit(val name: String, val price: Double, val mult: Double, val color: Color)

val OUTFITS = listOf(
    Outfit("Футболка", 0.0, 1.0, Color(0xFF42A5F5)),
    Outfit("Худи", 500.0, 1.1, Color(0xFF66BB6A)),
    Outfit("Пиджак", 3000.0, 1.3, Color(0xFF424242)),
    Outfit("Золотой костюм", 20000.0, 1.6, Color(0xFFFFC107))
)

fun fmt(v: Double): String = String.format("%,.0f ₽", v)

class Game {
    var money by mutableStateOf(0.0)
    var mode by mutableStateOf(1)
    var option by mutableStateOf(0)
    var hours by mutableStateOf(0)
    var tapPower by mutableStateOf(1.0)
    var passive by mutableStateOf(0.0)
    var biz by mutableStateOf(1.0)
    var outfit by mutableStateOf(0)
    var coins by mutableStateOf(0.0)
    var price by mutableStateOf(100.0)
    val owned = mutableStateListOf(true, false, false, false)

    val mult: Double get() = biz * OUTFITS[outfit].mult

    fun start(m: Int, o: Int) {
        mode = m; option = o; money = 0.0; hours = 0
        tapPower = 1.0; passive = 0.0; biz = 1.0; outfit = 0
        coins = 0.0; price = 100.0
        for (i in owned.indices) owned[i] = i == 0
    }

    fun tick() {
        price = (price * (1 + Random.nextDouble(-0.06, 0.06))).coerceIn(10.0, 100000.0)
        money += passive * mult / 10
        if (mode == 1) {
            hours++
            if (option == 0) money += 3600 * mult
            else if (hours % 720 == 0) money += 1_000_000 * mult
        }
    }
}

@Composable
fun App() {
    val g = remember { Game() }
    var screen by remember { mutableStateOf("menu") }
    LaunchedEffect(screen) {
        while (screen == "game") {
            delay(100)
            g.tick()
        }
    }
    Box(Modifier.fillMaxSize()) {
        Scenery()
        when (screen) {
            "menu" -> MenuScreen { screen = "modes" }
            "modes" -> ModesScreen(g, { screen = "game" }, { screen = "menu" })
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
        drawRect(Color(0xFF87CEEB))
        val c = Offset(size.width * 0.8f, size.height * 0.12f)
        val r = size.width * 0.09f
        for (i in 0 until 12) {
            val a = i * 0.5236f
            drawLine(
                Color(0xFFFFD54F),
                Offset(c.x + cos(a) * r * 1.3f, c.y + sin(a) * r * 1.3f),
                Offset(c.x + cos(a) * r * 1.8f, c.y + sin(a) * r * 1.8f),
                6f
            )
        }
        drawCircle(Color(0xFFFFD54F), r, c)
        val sea = size.height * 0.62f
        drawRect(Color(0xFF1E88E5), Offset(0f, sea), Size(size.width, size.height - sea))
        val p = Path()
        p.moveTo(0f, sea)
        var x = 0f
        while (x <= size.width) {
            p.lineTo(x, sea + sin(x / 60f + t) * 12f)
            x += 10f
        }
        p.lineTo(size.width, sea + 40f)
        p.lineTo(0f, sea + 40f)
        p.close()
        drawPath(p, Color(0x8890CAF9))
    }
}

@Composable
fun MenuScreen(onPlay: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        Arrangement.Center,
        Alignment.CenterHorizontally
    ) {
        Text("МИЛЛИОНЕР", fontSize = 44.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0D47A1))
        Spacer(Modifier.height(24.dp))
        Button(onClick = onPlay) { Text("Играть", fontSize = 24.sp) }
    }
}

@Composable
fun ModesScreen(g: Game, onStart: () -> Unit, onBack: () -> Unit) {
    val cc = CardDefaults.cardColors(containerColor = Color(0xCCFFFFFF), contentColor = Color.Black)
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        Arrangement.Center,
        Alignment.CenterHorizontally
    ) {
        Text("Выбери режим", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0D47A1))
        Spacer(Modifier.height(16.dp))
        Card(Modifier.fillMaxWidth(), colors = cc) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Режим 1: что выберешь?", fontWeight = FontWeight.Bold)
                Button(onClick = { g.start(1, 0); onStart() }, modifier = Modifier.fillMaxWidth()) {
                    Text("1 ₽ в секунду")
                }
                Button(onClick = { g.start(1, 1); onStart() }, modifier = Modifier.fillMaxWidth()) {
                    Text("1 000 000 ₽ в месяц")
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Card(Modifier.fillMaxWidth(), colors = cc) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Режим 2: а что если ты попробуешь стать миллионером?", fontWeight = FontWeight.Bold)
                Button(onClick = { g.start(2, 0); onStart() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Попробовать")
                }
            }
        }
        TextButton(onClick = onBack) { Text("Назад") }
    }
}

@Composable
fun SideBtn(text: String, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(4.dp)) {
        Text(text, fontSize = 13.sp)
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
fun Hero(color: Color) {
    Canvas(Modifier.size(120.dp, 150.dp)) {
        val w = size.width
        val h = size.height
        drawRect(color, Offset(w * 0.2f, h * 0.45f), Size(w * 0.6f, h * 0.55f))
        drawCircle(Color(0xFFFFCC99), w * 0.28f, Offset(w / 2, h * 0.28f))
        drawCircle(Color.Black, 5f, Offset(w * 0.42f, h * 0.26f))
        drawCircle(Color.Black, 5f, Offset(w * 0.58f, h * 0.26f))
        drawLine(Color(0xFF8D4B3B), Offset(w * 0.44f, h * 0.35f), Offset(w * 0.56f, h * 0.35f), 4f)
    }
}

@Composable
fun GameScreen(g: Game, onBack: () -> Unit) {
    var panel by remember { mutableStateOf("") }
    var won by remember { mutableStateOf(false) }
    val cc = CardDefaults.cardColors(containerColor = Color(0xDDFFFFFF), contentColor = Color.Black)

    if (g.mode == 2 && g.money >= 1_000_000 && !won) {
        AlertDialog(
            onDismissRequest = { won = true },
            confirmButton = { TextButton(onClick = { won = true }) { Text("Играть дальше") } },
            title = { Text("Ты миллионер!") },
            text = { Text("Ты накопил 1 000 000 ₽") }
        )
    }

    Row(Modifier.fillMaxSize().padding(8.dp)) {
        Column(Modifier.width(110.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SideBtn("🛒 Магазин") { panel = if (panel == "shop") "" else "shop" }
            SideBtn("₿ Крипта") { panel = if (panel == "crypto") "" else "crypto" }
            SideBtn("👕 Одежда") { panel = if (panel == "clothes") "" else "clothes" }
            SideBtn("← Выход") { onBack() }
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Card(Modifier.fillMaxWidth(), colors = cc) {
                Column(Modifier.padding(12.dp)) {
                    Text(fmt(g.money), fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    if (g.mode == 1) {
                        Text(if (g.option == 0) "1 ₽ в секунду: +3 600 ₽ в час" else "1 млн раз в 30 дней")
                        Text("День ${g.hours / 24}")
                    } else {
                        Text("Цель: 1 000 000 ₽")
                    }
                    Text("Бонус дохода: x${String.format("%.2f", g.mult)}", fontSize = 12.sp)
                }
            }
            Hero(OUTFITS[g.outfit].color)
            if (g.mode == 2) {
                Button(onClick = { g.money += g.tapPower * g.mult }, modifier = Modifier.fillMaxWidth()) {
                    Text("ЖМИ +${fmt(g.tapPower * g.mult)}", fontSize = 20.sp)
                }
            }
            if (panel.isNotEmpty()) {
                Card(Modifier.fillMaxWidth(), colors = cc) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        when (panel) {
                            "shop" -> {
                                Text("Магазин", fontWeight = FontWeight.Bold)
                                Buy("📱 +1 за тап", 100 * g.tapPower, g) { g.tapPower += 1 }
                                Buy("🏭 +10 ₽/сек", 500 + g.passive * 50, g) { g.passive += 10 }
                                Buy("💼 Бизнес x1.2", 5000 * g.biz, g) { g.biz *= 1.2 }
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
                            else -> {
                                Text("Одежда", fontWeight = FontWeight.Bold)
                                OUTFITS.forEachIndexed { i, o ->
                                    if (g.owned[i]) {
                                        Button(
                                            onClick = { g.outfit = i },
                                            enabled = g.outfit != i,
                                            modifier = Modifier.fillMaxWidth()
                                        ) { Text("Надеть: ${o.name} (x${o.mult})", fontSize = 13.sp) }
                                    } else {
                                        Buy("${o.name} (x${o.mult})", o.price, g) {
                                            g.owned[i] = true
                                            g.outfit = i
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
