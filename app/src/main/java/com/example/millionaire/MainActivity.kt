package com.example.millionaire

import android.content.Context
import android.os.Bundle
import android.util.LongSparseArray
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { App() } }
    }

    fun supportedGameRefreshRates(): List<Int> {
        if (android.os.Build.VERSION.SDK_INT < 23) return listOf(60)
        val current = display?.mode ?: return listOf(60)
        return (display?.supportedModes ?: emptyArray())
            .filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
            .map { it.refreshRate.roundToInt() }
            .distinct()
            .sorted()
    }

    fun setGameRefreshRate(rate: Int) {
        if (android.os.Build.VERSION.SDK_INT < 23) return
        val current = display?.mode ?: return
        val modes = display?.supportedModes ?: return
        val matching = modes.filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
        val chosen = if (rate == 0) null else {
            matching.minByOrNull { kotlin.math.abs(it.refreshRate - rate) }
        }
        window.attributes = window.attributes.apply {
            preferredDisplayModeId = chosen?.modeId ?: 0
        }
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
    var jx by mutableStateOf(0f)
    var jy by mutableStateOf(0f)
    var sprint by mutableStateOf(false)

    val owned = mutableStateListOf(true, false, false, false)
    val bizLevel = mutableStateListOf(0, 0, 0)

    val mult: Double
        get() = OUTFITS[outfit].mult * (if (vipDays > 0) 2.0 else 1.0)

    val income: Double
        get() {
            var s = base
            for (i in BIZ.indices) s += bizLevel[i] * BIZ[i].income
            return s * mult
        }

    fun start(m: Int, o: Int) {
        mode = m
        money = 0.0
        clock = 0.0
        monthT = 0.0
        vipDays = 0
        vipT = 0.0
        outfit = 0
        coins = 0.0
        price = 100.0
        jx = 0f
        jy = 0f
        base = 0.0
        monthly = 0.0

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
            if (monthT >= 720) {
                monthT -= 720
                money += monthly * mult
            }
        }

        if (vipDays > 0) {
            vipT += dt
            if (vipT >= 60) {
                vipT = 0.0
                vipDays -= 1
            }
        }

        price = (price * (1 + Random.nextDouble(-0.01, 0.01)))
            .coerceIn(10.0, 100000.0)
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
            "menu" -> {
                Scenery()
                MenuScreen(
                    onPlay = { screen = "modes" },
                    onCarPreview = { screen = "car_preview" }
                )
            }

            "modes" -> {
                Scenery()
                ModesScreen(
                    g,
                    { screen = "game" },
                    { screen = "menu" }
                )
            }

            "car_preview" -> {
                CarPreviewScreen {
                    screen = "menu"
                }
            }

            else -> FirstPersonScreen(g) {
                screen = "menu"
            }
        }
    }
}

@Composable
fun Scenery() {
    val t by rememberInfiniteTransition(label = "wave").animateFloat(
        initialValue = 0f,
        targetValue = 6.28f,
        animationSpec = infiniteRepeatable(
            tween(4000, easing = LinearEasing),
            RepeatMode.Restart
        ),
        label = "t"
    )

    Canvas(Modifier.fillMaxSize()) {
        drawRect(Color(0xFFFF8A65))
        drawRect(
            Color(0xFFFFB74D),
            Offset(0f, size.height * 0.25f),
            Size(size.width, size.height * 0.2f)
        )

        val c = Offset(size.width * 0.5f, size.height * 0.5f)
        drawCircle(Color(0xFFFFF176), size.height * 0.12f, c)

        val sea = size.height * 0.5f
        drawRect(
            Color(0xFF1E88E5),
            Offset(0f, sea),
            Size(size.width, size.height - sea)
        )

        var x = 0f
        while (x < size.width) {
            drawCircle(
                Color(0x66FFFFFF),
                6f,
                Offset(x, sea + 20f + sin(x / 40f + t) * 8f)
            )
            x += 30f
        }

        drawRect(
            Color(0xFFE8B96B),
            Offset(0f, size.height * 0.85f),
            Size(size.width, size.height * 0.15f)
        )
    }
}

@Composable
fun MenuScreen(
    onPlay: () -> Unit,
    onCarPreview: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        Arrangement.Center,
        Alignment.CenterHorizontally
    ) {
        Text(
            "VERZU",
            fontSize = 48.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )

        Text(
            "ROLEPLAY",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFD50000)
        )

        Spacer(Modifier.height(16.dp))

        Button(onClick = onPlay) {
            Text("Играть", fontSize = 22.sp)
        }

        Spacer(Modifier.height(10.dp))

        Button(onClick = onCarPreview) {
            Text("BMW M5 CS", fontSize = 20.sp)
        }
    }
}

@Composable
fun ModesScreen(g: Game, onStart: () -> Unit, onBack: () -> Unit) {
    val cc = CardDefaults.cardColors(
        containerColor = Color(0xDDFFFFFF),
        contentColor = Color.Black
    )

    Row(
        Modifier.fillMaxSize().padding(24.dp),
        Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        Alignment.CenterVertically
    ) {
        Card(Modifier.width(260.dp), colors = cc) {
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Режим 1: что выберешь?", fontWeight = FontWeight.Bold)

                Button(
                    onClick = { g.start(1, 0); onStart() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("1 ₽ в секунду")
                }

                Button(
                    onClick = { g.start(1, 1); onStart() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("1 млн в месяц")
                }
            }
        }

        Card(Modifier.width(260.dp), colors = cc) {
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Режим 2: а что если ты попробуешь стать миллионером?",
                    fontWeight = FontWeight.Bold
                )

                Button(
                    onClick = { g.start(2, 0); onStart() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Попробовать")
                }

                TextButton(onClick = onBack) {
                    Text("Назад")
                }
            }
        }
    }
}

@Composable
fun Joystick(g: Game) {
    Box(
        Modifier
            .size(110.dp)
            .background(Color(0x66000000), CircleShape)
            .pointerInput(Unit) {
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
            Modifier
                .align(Alignment.Center)
                .offset {
                    IntOffset(
                        (g.jx * 36.dp.toPx()).roundToInt(),
                        (g.jy * 36.dp.toPx()).roundToInt()
                    )
                }
                .size(44.dp)
                .background(Color(0xAAFFFFFF), CircleShape)
        )
    }
}

@Composable
fun Buy(label: String, price: Double, g: Game, onBuy: () -> Unit) {
    Button(
        onClick = {
            g.money -= price
            onBuy()
        },
        enabled = g.money >= price,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("$label — ${fmt(price)}", fontSize = 13.sp)
    }
}

@Composable
fun Panel(panel: String, g: Game) {
    when (panel) {
        "shop" -> {
            Text("Магазин", fontWeight = FontWeight.Bold)
            Text("VIP: доход x2, осталось дней: ${g.vipDays}", fontSize = 12.sp)

            Buy("💎 VIP на 14 дней", 500000.0, g) {
                g.vipDays += 14
            }
        }

        "biz" -> {
            Text("Бизнесы", fontWeight = FontWeight.Bold)

            BIZ.forEachIndexed { i, b ->
                Buy(
                    "${b.name} (ур. ${g.bizLevel[i]}, +${fmt(b.income)}/сек)",
                    b.price * (g.bizLevel[i] + 1),
                    g
                ) {
                    g.bizLevel[i] = g.bizLevel[i] + 1
                }
            }
        }

        "crypto" -> {
            Text("Крипта", fontWeight = FontWeight.Bold)
            Text("Курс: ${fmt(g.price)}")
            Text("Монет: ${String.format("%.3f", g.coins)} (${fmt(g.coins * g.price)})")

            Button(
                onClick = {
                    g.coins += g.money / g.price
                    g.money = 0.0
                },
                enabled = g.money > 0,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Купить на все деньги")
            }

            Button(
                onClick = {
                    g.money += g.coins * g.price
                    g.coins = 0.0
                },
                enabled = g.coins > 0,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Продать всё")
            }
        }

        "clothes" -> {
            Text("Одежда", fontWeight = FontWeight.Bold)

            OUTFITS.forEachIndexed { i, o ->
                if (g.owned[i]) {
                    Button(
                        onClick = { g.outfit = i },
                        enabled = g.outfit != i,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Надеть: ${o.name} (x${o.mult})", fontSize = 13.sp)
                    }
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

// ---------------------------------------------------------------- МИР

const val RAYS = 180
const val FLOOR_COLS = 90
const val ROW_STEP = 8f
const val MAXD = 36f

val HAZE = Color(0xFFFFE0B2)

val PALETTE = listOf(
    'a', 'm', 's', 'g', 'd', 'p', 'w',
    '1', '7', '6', '4', '5', '2', '8', 'Y', 'T', '3',
    '9', 'A', 'C', 'D', 'E', 'F', 'G', 'H', 'I', 'J', 'K', 'L'
)

val BCOLORS = listOf(
    Color(0xFFB0BEC5),
    Color(0xFFD7A86E),
    Color(0xFF8D6E63),
    Color(0xFF78909C),
    Color(0xFFECEFF1),
    Color(0xFF5C6BC0)
)

fun hsh(x: Int, y: Int): Int {
    var h = x * 374761393 + y * 668265263
    h = (h xor (h ushr 13)) * 1274126177
    return h xor (h ushr 16)
}

fun fmod(a: Int, b: Int): Int = ((a % b) + b) % b
fun fdiv(a: Int, b: Int): Int = Math.floorDiv(a, b)
fun wkey(x: Int, y: Int): Long =
    (x.toLong() shl 32) or (y.toLong() and 0xFFFFFFFFL)

fun isFlat(c: Char): Boolean = "amsgdpw".indexOf(c) >= 0

fun heightOf(c: Char, x: Int, y: Int): Float = when (c) {
    'B' -> 2f + ((hsh(fdiv(x, 16), fdiv(y, 16)) ushr 8) and 7).toFloat()
    '1', '2', '4', '5', '6', '7', '8' -> 1f
    'T', 'Y' -> 4f
    '3' -> 2.2f
    '9', 'A', 'C', 'D', 'E', 'F', 'G', 'H', 'I', 'J', 'K', 'L' -> 1f
    else -> 0f
}

fun baseBlock(x: Int, y: Int): Char {
    if (y < -9) return 'w'

    if (y < 0) {
        val h = hsh(x, y)
        return if (y >= -7 && y <= -2 && (h and 15) == 0) '3' else 'd'
    }

    val cx = fmod(x, 16)
    val cy = fmod(y, 16)
    val roadX = cx < 3
    val roadY = cy < 3

    if (roadX || roadY) {
        if (roadX && roadY) return 'a'
        if (roadX && cx == 1) return 'm'
        if (roadY && cy == 1) return 'm'
        return 'a'
    }

    if (cx == 3 || cy == 3 || cx == 15 || cy == 15) return 's'

    val lot = hsh(fdiv(x, 16), fdiv(y, 16))
    val kind = (lot ushr 3) and 7
    val inner = cx in 5..13 && cy in 5..13

    return when {
        kind < 4 -> if (inner) 'B' else 's'
        kind < 6 -> if (cx % 4 == 0 && cy % 4 == 0) '3' else 'g'
        else -> 'p'
    }
}

fun baseFloor(x: Int, y: Int): Char {
    val b = baseBlock(x, y)

    return when {
        isFlat(b) -> b
        b == '3' -> if (y < 0) 'd' else 'g'
        else -> 's'
    }
}

fun blockAt(x: Int, y: Int): Char =
    World.edits.get(wkey(x, y)) ?: baseBlock(x, y)

fun floorOf(x: Int, y: Int): Char {
    val c = blockAt(x, y)
    return if (isFlat(c)) c else baseFloor(x, y)
}

fun fpShade(c: Color, k: Float): Color {
    val m = k.coerceIn(0f, 1f)
    return Color(c.red * m, c.green * m, c.blue * m, 1f)
}

fun mix(a: Color, b: Color, t: Float): Color {
    val k = t.coerceIn(0f, 1f)

    return Color(
        a.red + (b.red - a.red) * k,
        a.green + (b.green - a.green) * k,
        a.blue + (b.blue - a.blue) * k,
        1f
    )
}

fun wallColor(c: Char, x: Int, y: Int): Color = when (c) {
    'B' -> BCOLORS[((hsh(fdiv(x, 16), fdiv(y, 16)) ushr 12) and 255) % BCOLORS.size]
    '1' -> Color(0xFFB0B0B0)
    '2' -> Color(0xFF7B1FA2)
    '4' -> Color(0xFF81D4FA)
    '5' -> Color(0xFF8D6E63)
    '6' -> Color(0xFFC62828)
    '7' -> Color(0xFFECEFF1)
    '8' -> Color(0xFFFFC107)
    'T' -> Color(0xFF4FC3F7)
    'Y' -> Color(0xFFB71C1C)
    '3' -> Color(0xFF2E7D32)
    '9' -> Color(0xFF455A64)
    'A' -> Color(0xFFB0BEC5)
    'C' -> Color(0xFF263238)
    'D' -> Color(0xFF795548)
    'E' -> Color(0xFF00BCD4)
    'F' -> Color(0xFF00E5FF)
    'G' -> Color(0xFFE91E63)
    'H' -> Color(0xFF7C4DFF)
    'I' -> Color(0xFF43A047)
    'J' -> Color(0xFFFFB300)
    'K' -> Color(0xFF90CAF9)
    'L' -> Color(0xFFEF6C00)
    else -> Color(0xFF546E7A)
}

fun floorColor(c: Char, wx: Float, wy: Float, t: Float): Color {
    val ix = floor(wx).toInt()
    val iy = floor(wy).toInt()
    val fx = wx - ix
    val fy = wy - iy
    val n = 0.85f + (hsh(ix, iy) and 7) / 7f * 0.15f

    return when (c) {
        'a' -> fpShade(Color(0xFF454B52), n)
        'm' -> if (((ix + iy) and 1) == 0) Color(0xFFFFD54F) else fpShade(Color(0xFF454B52), n)
        's' -> if (fx < 0.06f || fy < 0.06f) Color(0xFF8D9399) else fpShade(Color(0xFFC4C9CE), n)
        'g' -> fpShade(Color(0xFF4CAF50), n)
        'd' -> fpShade(Color(0xFFE8C98A), n)
        'p' -> if (fx < 0.05f || fy < 0.05f) Color(0xFF9E8F7A)
        else if (((ix + iy) and 1) == 0) fpShade(Color(0xFFD9C7A3), n)
        else fpShade(Color(0xFFC9B48C), n)
        'w' -> {
            val s = sin((wx + wy) * 1.6f + t * 2f) * 0.5f + 0.5f
            mix(Color(0xFF1565C0), Color(0xFF4FC3F7), s * 0.5f)
        }
        else -> Color(0xFFE8C98A)
    }
}

fun swatch(c: Char): Color =
    if (isFlat(c)) floorColor(c, 0.5f, 0.5f, 0f) else wallColor(c, 0, 0)

fun blockName(c: Char): String = when (c) {
    'a' -> "Асфальт"
    'm' -> "Разметка"
    's' -> "Тротуар"
    'g' -> "Трава"
    'd' -> "Песок"
    'p' -> "Плитка"
    'w' -> "Вода"
    '1' -> "Бетон"
    '2' -> "Неон"
    '4' -> "Стекло"
    '5' -> "Дерево"
    '6' -> "Кирпич"
    '7' -> "Белая стена"
    '8' -> "Золото"
    'T' -> "Стеклянная башня (4 эт.)"
    'Y' -> "Кирпичный дом (4 эт.)"
    '3' -> "Пальма"
    '9' -> "Тёмный металл"
    'A' -> "Светлый металл"
    'C' -> "Чёрный бетон"
    'D' -> "Тёмное дерево"
    'E' -> "Бирюзовый блок"
    'F' -> "Неоновый голубой"
    'G' -> "Неоновый розовый"
    'H' -> "Фиолетовый неон"
    'I' -> "Изумрудный блок"
    'J' -> "Золотой блок"
    'K' -> "Лёд"
    'L' -> "Лава"
    else -> "?"
}

object World {
    val edits = LongSparseArray<Char>()
    var version by mutableStateOf(0)
    var px by mutableStateOf(24.5f)
    var py by mutableStateOf(-4.5f)
    var pa by mutableStateOf(-1.5708f)
    var pitch by mutableStateOf(0f)
    var eh by mutableStateOf(0.5f)
    var flying by mutableStateOf(false)
    var vz = 0f
    var time by mutableStateOf(0f)
    var selected by mutableStateOf('6')
    var targetFps by mutableStateOf(0)
    val verticalEdits = mutableMapOf<Triple<Int, Int, Int>, Char>()

    fun spawn() {
        px = 24.5f
        py = -4.5f
        pa = -1.5708f
        pitch = 0f
        eh = 0.5f
        flying = false
        vz = 0f
    }

    fun set(x: Int, y: Int, c: Char) {
        edits.put(wkey(x, y), c)
        version++
    }

    fun setVertical(x: Int, y: Int, z: Int, c: Char) {
        verticalEdits[Triple(x, y, z)] = c
        version++
    }

    fun removeVertical(x: Int, y: Int, z: Int) {
        if (verticalEdits.remove(Triple(x, y, z)) != null) version++
    }

    fun reset() {
        edits.clear()
        verticalEdits.clear()
        spawn()
        version++
    }

    fun serialize(): String {
        val sb = StringBuilder()

        for (i in 0 until edits.size()) {
            val k = edits.keyAt(i)
            sb.append(k shr 32)
                .append(',')
                .append(k.toInt())
                .append(',')
                .append(edits.valueAt(i))
                .append('\n')
        }

        verticalEdits.forEach { (p, c) ->
            sb.append("v,").append(p.first).append(',')
                .append(p.second).append(',').append(p.third)
                .append(',').append(c).append('\n')
        }

        return sb.toString()
    }

    fun load(s: String?) {
        edits.clear()
        verticalEdits.clear()

        if (s != null) {
            for (line in s.lineSequence()) {
                val p = line.split(",")

                if (p.size == 3 && p[2].isNotEmpty()) {
                    val x = p[0].toIntOrNull()
                    val y = p[1].toIntOrNull()

                    if (x != null && y != null) edits.put(wkey(x, y), p[2][0])
                } else if (p.size == 5 && p[0] == "v" && p[4].isNotEmpty()) {
                    val x = p[1].toIntOrNull()
                    val y = p[2].toIntOrNull()
                    val z = p[3].toIntOrNull()
                    if (x != null && y != null && z != null) {
                        verticalEdits[Triple(x, y, z)] = p[4][0]
                    }
                }
            }
        }

        spawn()
        version++
    }

    fun diffs(shadow: Map<Long, Char>, max: Int): List<Pair<Long, Char>> {
        val out = ArrayList<Pair<Long, Char>>()

        for (i in 0 until edits.size()) {
            val k = edits.keyAt(i)
            val c = edits.valueAt(i)

            if (shadow[k] != c) {
                out.add(Pair(k, c))
                if (out.size >= max) break
            }
        }

        return out
    }

    fun groundH(x: Float, y: Float): Float {
        val ix = floor(x).toInt()
        val iy = floor(y).toInt()
        return heightOf(blockAt(ix, iy), ix, iy)
    }

    fun canStand(x: Float, y: Float, feet: Float, fly: Boolean): Boolean {
        if (fly) return true
        val ix = floor(x).toInt()
        val iy = floor(y).toInt()
        val c = blockAt(ix, iy)
        if (c == 'w') return false
        return heightOf(c, ix, iy) <= feet + 1.01f
    }

    fun place() {
        val dx = cos(pa)
        val dy = sin(pa)

        var tx = floor(px + dx * 1.6f).toInt()
        var ty = floor(py + dy * 1.6f).toInt()

        if (tx == floor(px).toInt() && ty == floor(py).toInt()) {
            tx = floor(px + dx * 2.2f).toInt()
            ty = floor(py + dy * 2.2f).toInt()
        }

        val level = floor(eh).toInt()
        if (level >= 2 || level <= -1) setVertical(tx, ty, level, selected)
        else set(tx, ty, selected)
    }

    fun breakBlock() {
        val dx = cos(pa)
        val dy = sin(pa)

        var bx = floor(px + dx * 1.5f).toInt()
        var by = floor(py + dy * 1.5f).toInt()
        var t = 0.4f

        while (t < 5f) {
            val ix = floor(px + dx * t).toInt()
            val iy = floor(py + dy * t).toInt()

            if (heightOf(blockAt(ix, iy), ix, iy) > 0f) {
                bx = ix
                by = iy
                break
            }

            t += 0.1f
        }

        val level = floor(eh).toInt()
        if (level >= 2 || level <= -1) removeVertical(bx, by, level)
        else set(bx, by, baseFloor(bx, by))
    }
}

fun DrawScope.drawHit(
    xs: Float,
    cw: Float,
    h: Float,
    horizon: Float,
    eh: Float,
    bh: Float,
    dIn: Float,
    dOut: Float,
    c: Char,
    mx: Int,
    my: Int,
    side: Int,
    u: Float
) {
    val unit = h / dIn
    val yTop = horizon - (bh - eh) * unit
    val yBot = horizon + eh * unit
    val fogT = (dIn / MAXD) * (dIn / MAXD) * 0.75f
    val k = (1f / (1f + dIn * 0.06f)).coerceIn(0.4f, 1f) *
        (if (side == 1) 0.82f else 1f)

    val wdt = cw + 1f

    fun col(base: Color): Color =
        mix(fpShade(base, k), HAZE, fogT)

    if (c == '3') {
        val yT = horizon - (1.3f - eh) * unit

        if (u > 0.4f && u < 0.6f) {
            drawRect(
                col(Color(0xFF6D4C41)),
                Offset(xs, yT),
                Size(wdt, yBot - yT)
            )
        }

        if (u > 0.08f && u < 0.92f) {
            drawRect(
                col(Color(0xFF2E7D32)),
                Offset(xs, yTop),
                Size(wdt, yT - yTop)
            )
        }

        return
    }

    val base = wallColor(c, mx, my)

    if (eh > bh) {
        val roofTop = horizon + (eh - bh) * h / dOut

        if (yTop > roofTop) {
            drawRect(
                col(mix(base, Color(0xFF263238), 0.45f)),
                Offset(xs, roofTop),
                Size(wdt, yTop - roofTop)
            )
        }
    }

    drawRect(
        col(base),
        Offset(xs, yTop),
        Size(wdt, yBot - yTop)
    )

    when (c) {
        'B', 'T', '4' -> if (unit > 12f) {
            val floors = bh.toInt().coerceAtLeast(1)
            val per = if (c == 'T') 5f else 3f
            val fu = u * per - floor(u * per)

            if (fu > 0.2f && fu < 0.8f) {
                val cellI = floor(u * per).toInt()

                for (f in 0 until floors) {
                    val y1 = horizon - ((f + 0.75f) - eh) * unit
                    val y0 = horizon - ((f + 0.3f) - eh) * unit
                    val lit = (hsh(mx * 7 + f, my * 13 + cellI + side) and 3) != 0
                    val wc = if (lit) Color(0xFFFFF59D) else Color(0xFF37474F)

                    drawRect(
                        col(wc),
                        Offset(xs, y1),
                        Size(wdt, y0 - y1)
                    )
                }
            }
        }

        '6', 'Y' -> if (unit > 10f) {
            val lines = (bh / 0.25f).toInt().coerceAtMost(20)
            val th = (unit * 0.03f).coerceAtLeast(1f)

            for (l in 1 until lines) {
                val yy = horizon - (l * 0.25f - eh) * unit
                drawRect(
                    col(Color(0xFFD7CCC8)),
                    Offset(xs, yy),
                    Size(wdt, th)
                )
            }
        }

        '5' -> {
            val fu = u * 4f - floor(u * 4f)

            if (fu < 0.08f) {
                drawRect(
                    col(Color(0xFF5D4037)),
                    Offset(xs, yTop),
                    Size(wdt, yBot - yTop)
                )
            }
        }

        '2' -> {
            drawRect(
                col(Color(0xFFE040FB)),
                Offset(xs, yTop),
                Size(wdt, (unit * 0.06f).coerceAtLeast(2f))
            )
        }

        '8' -> if (u > 0.45f && u < 0.55f) {
            drawRect(
                col(Color(0xFFFFF59D)),
                Offset(xs, yTop),
                Size(wdt, yBot - yTop)
            )
        }
    }
}

@Composable
fun FirstPersonView(g: Game) {
    val pif = PI.toFloat()
    val hD = remember { FloatArray(64) }
    val hO = remember { FloatArray(64) }
    val hH = remember { FloatArray(64) }
    val hU = remember { FloatArray(64) }
    val hC = remember { CharArray(64) }
    val hX = remember { IntArray(64) }
    val hY = remember { IntArray(64) }
    val hS = remember { IntArray(64) }

    LaunchedEffect(Unit) {
        var last = 0L

        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    val dt = ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                    World.time += dt

                    val fly = World.flying
                    val fwd = -g.jy
                    val str = g.jx
                    val sp = (if (g.sprint) 4.5f else 2.5f) * dt * (if (fly) 2f else 1f)
                    val a = World.pa
                    val dx = (cos(a) * fwd - sin(a) * str) * sp
                    val dy = (sin(a) * fwd + cos(a) * str) * sp
                    val feet = World.eh - 0.5f
                    val cx = World.px
                    val cy = World.py
                    val mxm = if (dx > 0f) 0.2f else -0.2f
                    val mym = if (dy > 0f) 0.2f else -0.2f

                    if (World.canStand(cx + dx + mxm, cy, feet, fly)) {
                        World.px = cx + dx
                    }

                    if (World.canStand(World.px, cy + dy + mym, feet, fly)) {
                        World.py = cy + dy
                    }

                    val gh = World.groundH(World.px, World.py)

                    if (fly) {
                        World.eh = (World.eh + World.vz * 6f * dt)
                            .coerceIn(-200f, 300f)
                    } else {
                        World.eh += (0.5f + gh - World.eh) *
                            (dt * 8f).coerceAtMost(1f)
                    }
                }

                last = now
            }
        }
    }

    Canvas(
        Modifier.fillMaxSize().pointerInput(Unit) {
            detectDragGestures { change, d ->
                change.consume()
                World.pa += d.x * 0.006f
                World.pitch = (World.pitch - d.y * 0.0012f)
                    .coerceIn(-0.45f, 0.45f)
            }
        }
    ) {
        val ver = World.version
        if (ver < 0) return@Canvas

        val x = World.px
        val y = World.py
        val ang = World.pa
        val eh = World.eh
        val tm = World.time
        val w = size.width
        val h = size.height
        val horizon = h * (0.5f + World.pitch)
        val hz = horizon.coerceIn(0f, h)

        if (hz > 1f) {
            drawRect(
                Brush.verticalGradient(
                    listOf(Color(0xFFFF7043), Color(0xFFFFB74D), HAZE),
                    0f,
                    hz
                ),
                Offset(0f, 0f),
                Size(w, hz)
            )
        }

        var sd = -1.5708f - ang

        while (sd > pif) sd -= 2 * pif
        while (sd < -pif) sd += 2 * pif

        if (abs(sd) < 1.2f) {
            val sxp = w / 2f + tan(sd) / 0.66f * (w / 2f)
            val syp = horizon - h * 0.12f
            drawCircle(Color(0x44FFF176), h * 0.16f, Offset(sxp, syp))
            drawCircle(Color(0xFFFFF176), h * 0.08f, Offset(sxp, syp))
        }

        drawRect(HAZE, Offset(0f, hz), Size(w, h - hz))

        val dirX = cos(ang)
        val dirY = sin(ang)
        val plX = -dirY * 0.66f
        val plY = dirX * 0.66f

        val fw = w / FLOOR_COLS
        var yy = (horizon + 2f).coerceAtLeast(0f)

        while (yy < h) {
            val yc = yy + ROW_STEP / 2f
            val dy0 = yc - horizon

            if (dy0 > 1f) {
                val d = eh * h / dy0

                if (d < MAXD) {
                    val tt = (d / MAXD) * (d / MAXD) * 0.75f
                    val kk = (1f / (1f + d * 0.04f)).coerceIn(0.5f, 1f)

                    for (j in 0 until FLOOR_COLS) {
                        val cam = 2f * (j + 0.5f) / FLOOR_COLS - 1f
                        val wx = x + (dirX + plX * cam) * d
                        val wy = y + (dirY + plY * cam) * d
                        val c = floorOf(floor(wx).toInt(), floor(wy).toInt())
                        val colr = mix(fpShade(floorColor(c, wx, wy, tm), kk), HAZE, tt)

                        drawRect(
                            colr,
                            Offset(j * fw, yy),
                            Size(fw + 1f, ROW_STEP + 1f)
                        )
                    }
                }
            }

            yy += ROW_STEP
        }

        val cw = w / RAYS

        for (i in 0 until RAYS) {
            val camX = 2f * i / RAYS - 1f
            val rdx = dirX + plX * camX
            val rdy = dirY + plY * camX
            var mx = floor(x).toInt()
            var my = floor(y).toInt()
            val ddx = if (rdx == 0f) 1e9f else abs(1f / rdx)
            val ddy = if (rdy == 0f) 1e9f else abs(1f / rdy)

            val stx: Int
            val sty: Int
            var sdx: Float
            var sdy: Float

            if (rdx < 0f) {
                stx = -1
                sdx = (x - mx) * ddx
            } else {
                stx = 1
                sdx = (mx + 1f - x) * ddx
            }

            if (rdy < 0f) {
                sty = -1
                sdy = (y - my) * ddy
            } else {
                sty = 1
                sdy = (my + 1f - y) * ddy
            }

            var nh = 0
            var guard = 0

            while (guard < 80 && nh < 60) {
                val side: Int
                val d0: Float

                if (sdx < sdy) {
                    d0 = sdx
                    sdx += ddx
                    mx += stx
                    side = 0
                } else {
                    d0 = sdy
                    sdy += ddy
                    my += sty
                    side = 1
                }

                if (d0 > MAXD) break

                val c = blockAt(mx, my)
                val bh = heightOf(c, mx, my)

                if (bh > 0f) {
                    if (
                        nh > 0 &&
                        c != '3' &&
                        hC[nh - 1] == c &&
                        hH[nh - 1] == bh &&
                        abs(hO[nh - 1] - d0) < 1e-4f
                    ) {
                        hO[nh - 1] = min(sdx, sdy)
                    } else {
                        val dIn = if (d0 < 0.05f) 0.05f else d0
                        hD[nh] = dIn
                        hO[nh] = min(sdx, sdy)
                        hH[nh] = bh
                        hC[nh] = c
                        hX[nh] = mx
                        hY[nh] = my
                        hS[nh] = side

                        hU[nh] = if (side == 0) {
                            val wy = y + rdy * dIn
                            wy - floor(wy)
                        } else {
                            val wx = x + rdx * dIn
                            wx - floor(wx)
                        }

                        nh++

                        if (c != '3' && horizon - (bh - eh) * h / dIn <= 0f) {
                            break
                        }
                    }
                }

                guard++
            }

            val xs = i * cw

            for (q in nh - 1 downTo 0) {
                drawHit(
                    xs, cw, h, horizon, eh,
                    hH[q], hD[q], hO[q],
                    hC[q], hX[q], hY[q], hS[q], hU[q]
                )
            }
        }
    }
}

@Composable
fun FirstPersonScreen(g: Game, onBack: () -> Unit) {
    var panel by remember { mutableStateOf("shop") }
    var tabletOpen by remember { mutableStateOf(false) }
    var won by remember { mutableStateOf(false) }
    var build by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    var fpsOpen by remember { mutableStateOf(false) }
    var modsOpen by remember { mutableStateOf(false) }

    val ctx = LocalContext.current

    val cc = CardDefaults.cardColors(
        containerColor = Color(0xEEFFFFFF),
        contentColor = Color.Black
    )

    val menuMod = Modifier.width(140.dp).height(36.dp)
    val pad = PaddingValues(4.dp)

    fun save() {
        if (Net.room.isNotEmpty()) return

        ctx.getSharedPreferences("verzu", Context.MODE_PRIVATE)
            .edit()
            .putString("edits", World.serialize())
            .apply()
    }

    LaunchedEffect(Unit) {
        World.load(
            ctx.getSharedPreferences("verzu", Context.MODE_PRIVATE)
                .getString("edits", null)
        )
    }

    if (g.mode == 2 && g.money >= 1_000_000 && !won) {
        AlertDialog(
            onDismissRequest = { won = true },
            confirmButton = {
                TextButton(onClick = { won = true }) {
                    Text("Играть дальше")
                }
            },
            title = { Text("Ты миллионер!") },
            text = { Text("Ты накопил 1 000 000 ₽") }
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        World.reset()
                        save()
                        confirmReset = false
                    }
                ) {
                    Text("Сбросить")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) {
                    Text("Отмена")
                }
            },
            title = { Text("Сбросить город?") },
            text = { Text("Все твои постройки пропадут") }
        )
    }

    Box(Modifier.fillMaxSize()) {
        ThreeDWorld(g)
        PlayersOverlay()

        if (panel.isEmpty()) {
            Text(
                "+",
                Modifier.align(Alignment.Center),
                color = Color.White,
                fontSize = 26.sp
            )
        }

        Row(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = 8.dp)
                .background(Color(0xDD1B5E20), RoundedCornerShape(14.dp))
                .border(2.dp, Color(0xFF00E676), RoundedCornerShape(14.dp))
                .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                fmt(g.money),
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.width(10.dp))

        }

        if (g.monthly > 0) {
            Text(
                "Выплата через ${(720 - g.monthT).toInt()} сек",
                Modifier.align(Alignment.TopCenter).padding(top = 56.dp),
                color = Color.White,
                fontSize = 12.sp
            )
        }

        Button(
            onClick = { build = !build },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 56.dp, end = 8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (build) Color(0xFFFF6F00)
                else MaterialTheme.colorScheme.primary
            )
        ) {
            Text(if (build) "🔨 Строить: ВКЛ" else "🔨 Строить")
        }

        Button(
            onClick = { modsOpen = !modsOpen },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 204.dp, end = 8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (modsOpen) Color(0xFF6A1B9A) else Color(0xFF283593)
            )
        ) {
            Text(if (modsOpen) "МОДЫ ✕" else "МОДЫ")
        }

        Button(
            onClick = {
                World.flying = !World.flying
                World.vz = 0f
            },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 152.dp, end = 8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (World.flying) Color(0xFF0288D1)
                else MaterialTheme.colorScheme.primary
            )
        ) {
            Text(if (World.flying) "🕊 Полёт: ВКЛ" else "🕊 Полёт")
        }

        Column(
            Modifier
                .align(Alignment.TopStart)
                .padding(start = 8.dp, top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = onBack,
                modifier = Modifier.width(100.dp).height(32.dp),
                contentPadding = pad
            ) {
                Text("← Выход", fontSize = 12.sp)
            }

            Spacer(Modifier.height(2.dp))

            Button(
                onClick = { tabletOpen = !tabletOpen },
                modifier = Modifier.width(112.dp).height(38.dp),
                contentPadding = PaddingValues(4.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF263238)
                )
            ) {
                Text(if (tabletOpen) "▣ Планшет ✕" else "▣ Планшет", fontSize = 13.sp)
            }

            Button(
                onClick = { fpsOpen = !fpsOpen },
                modifier = Modifier.width(112.dp).height(34.dp),
                contentPadding = PaddingValues(4.dp)
            ) {
                Text("⚙ FPS: " + if (World.targetFps == 0) "Авто" else World.targetFps.toString() + " Гц", fontSize = 12.sp)
            }
        }

        if (fpsOpen) {
            Card(
                Modifier.align(Alignment.CenterStart).padding(start = 12.dp).width(190.dp),
                colors = cc
            ) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Частота экрана", fontWeight = FontWeight.Bold)
                    (listOf(0) + ((ctx as? MainActivity)?.supportedGameRefreshRates() ?: listOf(60, 90, 120))).distinct().forEach { rate ->
                        Button(
                            onClick = {
                                World.targetFps = rate
                                (ctx as? MainActivity)?.setGameRefreshRate(rate)
                                fpsOpen = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (rate == 0) "Авто" else rate.toString() + " Гц")
                        }
                    }
                }
            }
        }

        if (modsOpen) {
            Card(
                Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 8.dp)
                    .widthIn(min = 210.dp, max = 270.dp)
                    .heightIn(max = 470.dp),
                colors = cc
            ) {
                Column(
                    Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("МОДЫ • БЛОКИ", fontWeight = FontWeight.Bold)
                        TextButton(onClick = { modsOpen = false }) { Text("✕") }
                    }
                    Text("Выбери блок для строительства", fontSize = 11.sp, color = Color.DarkGray)
                    Column(
                        Modifier.fillMaxWidth().heightIn(max = 390.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PALETTE.forEach { block ->
                            Row(
                                Modifier.fillMaxWidth()
                                    .background(
                                        if (World.selected == block) Color(0xFFE1BEE7) else Color(0xFFF3F3F3),
                                        RoundedCornerShape(7.dp)
                                    )
                                    .clickable {
                                        World.selected = block
                                        build = true
                                        modsOpen = false
                                    }
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier.size(22.dp)
                                        .background(swatch(block), RoundedCornerShape(4.dp))
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(blockName(block), fontSize = 12.sp)
                                Spacer(Modifier.weight(1f))
                                if (World.selected == block) Text("✓", color = Color(0xFF6A1B9A))
                            }
                        }
                    }
                }
            }
        }

        if (tabletOpen) {
            Card(
                Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth(0.88f)
                    .heightIn(max = 420.dp),
                colors = cc
            ) {
                Column(
                    Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("VERZU • ПЛАНШЕТ", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        TextButton(onClick = { tabletOpen = false }) { Text("✕") }
                    }

                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "shop" to "🛒 Магазин",
                            "biz" to "🏬 Бизнесы",
                            "clothes" to "👕 Одежда",
                            "crypto" to "₿ Крипта"
                        ).forEach { (key, title) ->
                            Button(
                                onClick = { panel = key },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (panel == key) Color(0xFF6A1B9A)
                                    else Color(0xFF455A64)
                                )
                            ) { Text(title, fontSize = 12.sp) }
                        }
                    }

                    Column(
                        Modifier.fillMaxWidth().heightIn(max = 330.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Panel(panel, g)
                    }
                }
            }
        }

        if (build) {
            Column(
                Modifier.align(Alignment.CenterEnd).padding(end = 160.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(onClick = { World.place(); save() }) {
                    Text("➕ Поставить", fontSize = 13.sp)
                }

                Button(onClick = { World.breakBlock(); save() }) {
                    Text("⛏ Сломать", fontSize = 13.sp)
                }

                Button(
                    onClick = { confirmReset = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFB71C1C)
                    )
                ) {
                    Text("🗑 Сброс", fontSize = 13.sp)
                }
            }

            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 52.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    blockName(World.selected),
                    color = Color.White,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .background(Color(0x99000000), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )

                Spacer(Modifier.height(4.dp))

                Row(
                    Modifier
                        .widthIn(max = 380.dp)
                        .background(Color(0x99000000), RoundedCornerShape(10.dp))
                        .horizontalScroll(rememberScrollState())
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PALETTE.forEach { c ->
                        val sel = World.selected == c

                        Box(
                            Modifier
                                .size(34.dp)
                                .background(swatch(c), RoundedCornerShape(6.dp))
                                .border(
                                    if (sel) 3.dp else 1.dp,
                                    if (sel) Color.White else Color(0x66FFFFFF),
                                    RoundedCornerShape(6.dp)
                                )
                                .clickable { World.selected = c }
                        )
                    }
                }
            }
        }

        if (World.flying) {
            Row(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 112.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    Modifier
                        .size(56.dp)
                        .background(Color(0x99000000), CircleShape)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    World.vz = 1f
                                    tryAwaitRelease()
                                    World.vz = 0f
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("▲", color = Color.White, fontSize = 22.sp)
                }

                Box(
                    Modifier
                        .size(56.dp)
                        .background(Color(0x99000000), CircleShape)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    World.vz = -1f
                                    tryAwaitRelease()
                                    World.vz = 0f
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("▼", color = Color.White, fontSize = 22.sp)
                }
            }
        }

        Box(
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = 24.dp, bottom = 52.dp)
        ) {
            Joystick(g)
        }

        Text(
            if (g.vipDays > 0) "💎 VIP активен: ${g.vipDays} дн."
            else "💎 VIP не куплен",
            Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
                .background(Color(0xCC4A148C), RoundedCornerShape(8.dp))
                .padding(8.dp),
            color = Color.White,
            fontSize = 12.sp
        )

        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
                .size(76.dp)
                .background(Color(0x99000000), CircleShape)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            g.sprint = true
                            tryAwaitRelease()
                            g.sprint = false
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Text("🏃", fontSize = 30.sp)
        }

        PhoneButton(g)
        MultiplayerLayer(g)
    }
}
