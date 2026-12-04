package com.example.millionaire

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class Remote(var x: Float, var y: Float, var a: Float) {
    var tx = x
    var ty = y
    var ta = a
    var name = "Игрок"
    var col = 0
    var lastSeen = 0L
}

object Net {
    const val DB_URL = "https://verzu-game-default-rtdb.firebaseio.com"

    val remotes = ConcurrentHashMap<String, Remote>()
    private val lastTs = ConcurrentHashMap<String, Long>()
    var room by mutableStateOf("")
    var status by mutableStateOf("")
    var friends by mutableStateOf("")
    var myName by mutableStateOf("Игрок" + Random.nextInt(100, 999))
    var myCol = 0
    private val myId = "p" + Random.nextInt(100000, 999999)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    private val base: Array<CharArray> = genMap()
    private var shadow: Array<CharArray> = genMap()

    fun configured(): Boolean = DB_URL.startsWith("https://")

    private fun http(method: String, path: String, body: String? = null): String? {
        return try {
            val c = URL(DB_URL.trimEnd('/') + "/" + path + ".json").openConnection() as HttpURLConnection
            c.connectTimeout = 5000
            c.readTimeout = 5000
            c.requestMethod = method
            if (body != null) {
                c.doOutput = true
                c.setRequestProperty("Content-Type", "application/json")
                c.outputStream.use { it.write(body.toByteArray()) }
            }
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }
            c.disconnect()
            if (code in 200..299) text else null
        } catch (e: Exception) {
            null
        }
    }

    private fun copyMap(m: Array<CharArray>): Array<CharArray> = Array(MH) { m[it].copyOf() }

    private fun diffJson(from: Array<CharArray>, to: Array<CharArray>): JSONObject {
        val o = JSONObject()
        for (y in 0 until MH) for (x in 0 until MW) {
            if (from[y][x] != to[y][x]) o.put("${x}_$y", to[y][x].toString())
        }
        return o
    }

    private fun applyRemote(text: String?) {
        if (text == null) return
        val rem = copyMap(base)
        if (text.trim() != "null") {
            val o = JSONObject(text)
            for (k in o.keys()) {
                val p = k.split("_")
                if (p.size != 2) continue
                val x = p[0].toIntOrNull() ?: continue
                val y = p[1].toIntOrNull() ?: continue
                val s = o.optString(k, "")
                if (x in 0 until MW && y in 0 until MH && s.isNotEmpty()) rem[y][x] = s[0]
            }
        }
        var changed = false
        val m = World.map
        val ex = World.px.toInt()
        val ey = World.py.toInt()
        for (y in 0 until MH) for (x in 0 until MW) {
            if (x == ex && y == ey) continue
            if (shadow[y][x] == m[y][x] && rem[y][x] != m[y][x]) {
                m[y][x] = rem[y][x]
                shadow[y][x] = rem[y][x]
                changed = true
            }
        }
        if (changed) World.version++
    }

    private fun pushLocalBlocks(code: String) {
        val m = World.map
        val diffs = ArrayList<IntArray>()
        for (y in 0 until MH) for (x in 0 until MW) {
            if (m[y][x] != shadow[y][x]) diffs.add(intArrayOf(x, y))
        }
        if (diffs.isEmpty()) return
        if (diffs.size > 20) {
            val d = diffJson(base, m)
            val r = http("PUT", "rooms/$code/blocks", if (d.length() == 0) "{}" else d.toString())
            if (r != null) shadow = copyMap(m)
            return
        }
        for (d in diffs) {
            val c = m[d[1]][d[0]]
            val r = http("PUT", "rooms/$code/blocks/${d[0]}_${d[1]}", JSONObject.quote(c.toString()))
            if (r != null) shadow[d[1]][d[0]] = c
        }
    }

    private fun parsePlayers(text: String?) {
        if (text == null) return
        val now = System.currentTimeMillis()
        if (text.trim() != "null") {
            val o = JSONObject(text)
            for (id in o.keys()) {
                if (id == myId) continue
                val p = o.optJSONObject(id) ?: continue
                val t = p.optLong("t", 0L)
                val known = remotes[id]
                if (known == null && lastTs[id] == t) continue
                val px = p.optDouble("x", 0.0).toFloat()
                val py = p.optDouble("y", 0.0).toFloat()
                val pa = p.optDouble("a", 0.0).toFloat()
                val r = known ?: Remote(px, py, pa).also { remotes[id] = it }
                if (lastTs[id] != t) {
                    lastTs[id] = t
                    r.lastSeen = now
                }
                r.tx = px
                r.ty = py
                r.ta = pa
                r.name = p.optString("n", "Игрок")
                r.col = p.optInt("c", 0)
            }
        }
        val it = remotes.entries.iterator()
        while (it.hasNext()) {
            if (now - it.next().value.lastSeen > 6000) it.remove()
        }
    }

    private fun startLoop() {
        job?.cancel()
        job = scope.launch {
            var n = 0
            while (isActive && room.isNotEmpty()) {
                val code = room
                try {
                    val body = "{\"x\":${World.px},\"y\":${World.py},\"a\":${World.pa},\"n\":${JSONObject.quote(myName)},\"c\":$myCol,\"t\":{\".sv\":\"timestamp\"}}"
                    val put = http("PUT", "rooms/$code/players/$myId", body)
                    pushLocalBlocks(code)
                    val ps = http("GET", "rooms/$code/players")
                    if (n % 16 == 0) applyRemote(http("GET", "rooms/$code/blocks"))
                    if (put == null || ps == null) {
                        status = "Нет связи или база закрыта (проверь правила)"
                    } else {
                        status = ""
                        parsePlayers(ps)
                    }
                    friends = remotes.values.joinToString(", ") { it.name }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                }
                n++
                delay(120)
            }
        }
    }

    fun create() {
        if (!configured()) { status = "Не вставлена ссылка Firebase"; return }
        if (room.isNotEmpty()) return
        status = "Создаю комнату…"
        scope.launch {
            var code = ""
            for (i in 0 until 5) {
                val c = Random.nextInt(1000, 10000).toString()
                val ex = http("GET", "rooms/$c/meta")
                if (ex == null) {
                    status = "Нет связи или база закрыта (проверь ссылку и правила)"
                    return@launch
                }
                if (ex.trim() == "null") { code = c; break }
            }
            if (code.isEmpty()) { status = "Не удалось создать комнату"; return@launch }
            val meta = http("PUT", "rooms/$code/meta", "{\"c\":{\".sv\":\"timestamp\"}}")
            if (meta == null) { status = "Не удалось создать комнату"; return@launch }
            val d = diffJson(base, World.map)
            http("PUT", "rooms/$code/blocks", if (d.length() == 0) "{}" else d.toString())
            shadow = copyMap(World.map)
            status = ""
            room = code
            startLoop()
        }
    }

    fun join(code: String) {
        if (!configured()) { status = "Не вставлена ссылка Firebase"; return }
        if (room.isNotEmpty()) return
        status = "Подключаюсь…"
        scope.launch {
            val meta = http("GET", "rooms/$code/meta")
            if (meta == null) {
                status = "Нет связи или база закрыта (проверь ссылку и правила)"
                return@launch
            }
            if (meta.trim() == "null") { status = "Комната не найдена"; return@launch }
            val bl = http("GET", "rooms/$code/blocks")
            World.reset()
            shadow = copyMap(World.map)
            applyRemote(bl)
            status = ""
            room = code
            startLoop()
        }
    }

    fun leave() {
        val code = room
        job?.cancel()
        job = null
        room = ""
        friends = ""
        remotes.clear()
        lastTs.clear()
        if (code.isNotEmpty()) Thread { http("DELETE", "rooms/$code/players/$myId") }.start()
    }
}

@Composable
fun PlayersOverlay() {
    var tick by remember { mutableStateOf(0L) }
    val paint = remember {
        android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            textAlign = android.graphics.Paint.Align.CENTER
            isAntiAlias = true
            setShadowLayer(4f, 0f, 0f, android.graphics.Color.BLACK)
        }
    }
    LaunchedEffect(Unit) {
        val pif = PI.toFloat()
        var last = 0L
        while (true) {
            if (Net.room.isEmpty()) {
                last = 0L
                delay(300)
            } else {
                withFrameNanos { now ->
                    val dt = if (last == 0L) 0f else ((now - last) / 1_000_000_000f).coerceAtMost(0.1f)
                    last = now
                    val k = (dt * 8f).coerceIn(0f, 1f)
                    for (r in Net.remotes.values) {
                        r.x += (r.tx - r.x) * k
                        r.y += (r.ty - r.y) * k
                        var da = r.ta - r.a
                        while (da > pif) da -= 2 * pif
                        while (da < -pif) da += 2 * pif
                        r.a += da * k
                    }
                    tick = now
                }
            }
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        if (tick < 0L || Net.remotes.isEmpty()) return@Canvas
        val w = size.width
        val h = size.height
        val horizon = h * 0.5f
        val pa = World.pa
        val dirX = cos(pa)
        val dirY = sin(pa)
        val list = Net.remotes.values.sortedByDescending {
            val ddx = it.x - World.px
            val ddy = it.y - World.py
            ddx * ddx + ddy * ddy
        }
        for (r in list) {
            val dx = r.x - World.px
            val dy = r.y - World.py
            val a = dx * dirX + dy * dirY
            if (a < 0.3f) continue
            val camX = ((dirX * dy - dirY * dx) / 0.66f) / a
            if (abs(camX) > 1.3f) continue
            val dist = sqrt(dx * dx + dy * dy)
            var hidden = false
            var t = 0.2f
            while (t < dist - 0.3f) {
                val cx = World.px + dx / dist * t
                val cy = World.py + dy / dist * t
                if (World.cell(cx.toInt(), cy.toInt()) != '.') { hidden = true; break }
                t += 0.1f
            }
            if (hidden) continue
            val sx = w / 2f * (1f + camX)
            val lineH = h / a
            val bottom = horizon + lineH * 0.5f
            val u = lineH * 0.75f
            val body = OUTFITS[r.col.coerceIn(0, OUTFITS.size - 1)].color
            drawRect(Color(0xFF263238), Offset(sx - 0.13f * u, bottom - 0.35f * u), Size(0.26f * u, 0.35f * u))
            drawRect(body, Offset(sx - 0.17f * u, bottom - 0.68f * u), Size(0.34f * u, 0.33f * u))
            drawCircle(Color(0xFFFFCC99), 0.11f * u, Offset(sx, bottom - 0.8f * u))
            drawRect(Color(0xFF212121), Offset(sx - 0.11f * u, bottom - 0.93f * u), Size(0.22f * u, 0.06f * u))
            paint.textSize = (lineH * 0.12f).coerceIn(18f, 48f)
            drawIntoCanvas { c -> c.nativeCanvas.drawText(r.name, sx, bottom - 1.0f * u, paint) }
        }
    }
}

@Composable
fun BoxScope.MultiplayerLayer(g: Game) {
    var open by remember { mutableStateOf(false) }
    var code by remember { mutableStateOf("") }
    val ctx = LocalContext.current
    SideEffect { Net.myCol = g.outfit }
    DisposableEffect(Unit) { onDispose { Net.leave() } }

    Button(
        onClick = { open = !open },
        modifier = Modifier.align(Alignment.TopEnd).padding(top = 104.dp, end = 8.dp)
    ) { Text(if (Net.room.isEmpty()) "👥 Друг" else "👥 Комната ${Net.room}") }

    if (open) {
        Card(
            Modifier.align(Alignment.Center).width(300.dp).heightIn(max = 260.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xF2FFFFFF), contentColor = Color.Black)
        ) {
            Column(
                Modifier.padding(12.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Играть с другом", fontWeight = FontWeight.Bold)
                if (!Net.configured()) {
                    Text("Не вставлена ссылка Firebase в Multiplayer.kt", color = Color.Red, fontSize = 12.sp)
                }
                if (Net.room.isEmpty()) {
                    OutlinedTextField(
                        value = Net.myName,
                        onValueChange = { Net.myName = it.take(12) },
                        label = { Text("Твой ник") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(onClick = { Net.create() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Создать комнату")
                    }
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("Код комнаты друга") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { Net.join(code) },
                        enabled = code.length == 4,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Войти") }
                } else {
                    Text("Код комнаты: ${Net.room}", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(if (Net.friends.isEmpty()) "Друзей пока нет" else "В комнате: ${Net.friends}")
                    Button(
                        onClick = {
                            val i = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "Заходи ко мне в VERZU! Код комнаты: ${Net.room}")
                            }
                            ctx.startActivity(Intent.createChooser(i, "Пригласить друга"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("📨 Пригласить друга") }
                    Button(onClick = { Net.leave() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Выйти из комнаты")
                    }
                }
                if (Net.status.isNotEmpty()) {
                    Text(Net.status, color = Color(0xFFB71C1C), fontSize = 12.sp)
                }
                TextButton(onClick = { open = false }) { Text("Закрыть") }
            }
        }
    }
}
