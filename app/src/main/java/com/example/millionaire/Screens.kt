package com.example.millionaire

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

data class CompanyType(val name: String, val price: Double)
data class Stock(val name: String, val start: Double)
data class Estate(val name: String, val price: Double)
data class Car(val name: String, val cls: String, val price: Double, val bonus: Double)

val COMPANIES = listOf(
    CompanyType("☕ Кофейня", 30_000.0),
    CompanyType("🛒 Магазин", 120_000.0),
    CompanyType("🍽 Ресторан", 500_000.0),
    CompanyType("🏨 Отель", 2_000_000.0),
    CompanyType("🏭 Завод", 8_000_000.0),
    CompanyType("🏦 Банк", 30_000_000.0)
)
val STOCKS = listOf(
    Stock("TechNova", 120.0),
    Stock("AquaFood", 60.0),
    Stock("SunEnergy", 200.0),
    Stock("MegaBuild", 90.0),
    Stock("StarAir", 300.0)
)
val ESTATES = listOf(
    Estate("🏠 Домик у моря", 1_200_000.0),
    Estate("🏡 Дом в пригороде", 2_400_000.0),
    Estate("🏢 Квартира в центре", 6_000_000.0),
    Estate("🌴 Вилла", 15_000_000.0),
    Estate("🏙 Пентхаус", 40_000_000.0)
)
val CARS = listOf(
    Car("Городской хэтчбек", "Эконом", 400_000.0, 0.01),
    Car("Седан Комфорт", "Комфорт", 1_500_000.0, 0.02),
    Car("Внедорожник", "Бизнес", 4_000_000.0, 0.03),
    Car("Спорткар Турбо", "Спорт", 12_000_000.0, 0.05),
    Car("Электро-купе", "Премиум", 25_000_000.0, 0.07),
    Car("Гиперкар", "Люкс", 80_000_000.0, 0.10)
)

object Eco {
    const val CO = 0.002
    const val RENT = 0.0006
    const val DIV = 0.0001

    val companies = mutableStateListOf<Int>()
    val stockPrice = mutableStateListOf<Double>()
    val stockCount = mutableStateListOf<Int>()
    val estates = mutableStateListOf<Boolean>()
    val cars = mutableStateListOf<Boolean>()
    var limit by mutableStateOf(10)

    fun reset() {
        limit = 10
        companies.clear()
        stockPrice.clear()
        stockCount.clear()
        for (s in STOCKS) { stockPrice.add(s.start); stockCount.add(0) }
        estates.clear()
        for (e in ESTATES) estates.add(false)
        cars.clear()
        for (c in CARS) cars.add(false)
    }

    init { reset() }

    fun companyIncome(): Double {
        var s = 0.0
        for (i in companies) s += COMPANIES[i].price * CO
        return s
    }

    fun stocksValue(): Double {
        var s = 0.0
        for (i in STOCKS.indices) s += stockPrice[i] * stockCount[i]
        return s
    }

    fun estateIncome(): Double {
        var s = 0.0
        for (i in ESTATES.indices) if (estates[i]) s += ESTATES[i].price * RENT
        return s
    }

    fun garageBonus(): Double {
        var s = 0.0
        for (i in CARS.indices) if (cars[i]) s += CARS[i].bonus
        return s
    }

    fun passiveIncome(): Double = companyIncome() + estateIncome() + stocksValue() * DIV

    fun tick(g: Game, dt: Double) {
        g.money += (passiveIncome() + g.income * garageBonus()) * dt
        for (i in STOCKS.indices) {
            val p = stockPrice[i] * (1 + Random.nextDouble(-0.015, 0.015))
            stockPrice[i] = p.coerceIn(STOCKS[i].start * 0.2, STOCKS[i].start * 8)
        }
    }
}

@Composable
fun TT(text: String, size: Int = 14, bold: Boolean = false, color: Color = Color.White) {
    Text(
        text,
        color = color,
        fontSize = size.sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
    )
}

@Composable
fun BoxScope.PhoneButton(g: Game) {
    var open by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        Eco.reset()
        while (true) {
            delay(100)
            Eco.tick(g, 0.1)
        }
    }
    Button(
        onClick = { g.jx = 0f; g.jy = 0f; open = true },
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)
    ) { Text("📱 Телефон") }
    if (open) PhoneScreen(g) { open = false }
}

@Composable
fun PhoneScreen(g: Game, onClose: () -> Unit) {
    var tab by remember { mutableStateOf(2) }
    val total = g.income + Eco.passiveIncome() + g.income * Eco.garageBonus()
    Column(
        Modifier.fillMaxSize().background(Color(0xFF1E1F24))
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                fmt(g.money),
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            TT("Доход: ${fmt(total)}/сек", 12, false, Color(0xFF9E9E9E))
            Spacer(Modifier.width(8.dp))
            TextButton(onClick = onClose) { Text("✕ Закрыть") }
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (tab) {
                0 -> BusinessTab(g)
                1 -> InvestTab(g)
                2 -> HomeTab(g)
                3 -> GoodsTab(g)
                else -> ProfileTab(g)
            }
            Spacer(Modifier.height(8.dp))
        }
        Row(
            Modifier.fillMaxWidth().background(Color(0xFF2B2D35)).padding(2.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            val names = listOf("💼 Бизнес", "📈 Инвест", "🏠 Главная", "🛍 Товары", "👤 Профиль")
            names.forEachIndexed { i, n ->
                TextButton(onClick = { tab = i }) {
                    Text(
                        n,
                        fontSize = 12.sp,
                        color = if (tab == i) Color(0xFF9C8CFF) else Color.LightGray,
                        fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
fun HomeTab(g: Game) {
    val gain = 100 + g.income * 0.2
    TT("ГЛАВНЫЙ ЭКРАН", 18, true)
    TT("VERZU CARD", 12, false, Color(0xFF9E9E9E))
    TT("Баланс: ${fmt(g.money)}", 22, true)
    TT("Основной доход: ${fmt(g.income)}/сек", 13, false, Color(0xFFB39DFF))
    TT("Бизнесы и недвижимость: ${fmt(Eco.companyIncome() + Eco.estateIncome())}/сек", 13, false, Color(0xFFB39DFF))
    TT("Дивиденды: ${fmt(Eco.stocksValue() * Eco.DIV)}/сек", 13, false, Color(0xFFB39DFF))
    Button(onClick = { g.money += gain }, modifier = Modifier.fillMaxWidth()) {
        Text("👆 Кликай и получай +${fmt(gain)}", fontSize = 15.sp)
    }
}

@Composable
fun BusinessTab(g: Game) {
    TT("БИЗНЕС", 18, true)
    TT("Доход в час: ${fmt(Eco.companyIncome() * 3600)}", 14, false, Color(0xFFB39DFF))
    TT("Мои компании: ${Eco.companies.size}/${Eco.limit}", 13)
    Eco.companies.forEach { t ->
        TT("${COMPANIES[t].name}: +${fmt(COMPANIES[t].price * Eco.CO)}/сек", 13, false, Color(0xFFCFD8DC))
    }
    TT("Открыть бизнес:", 14, true)
    if (Eco.companies.size >= Eco.limit) {
        TT("Лимит достигнут. Расширь его ниже.", 12, false, Color(0xFFFFB74D))
    }
    COMPANIES.forEachIndexed { i, c ->
        Button(
            onClick = { g.money -= c.price; Eco.companies.add(i) },
            enabled = g.money >= c.price && Eco.companies.size < Eco.limit,
            modifier = Modifier.fillMaxWidth()
        ) { Text("${c.name} — ${fmt(c.price)} (+${fmt(c.price * Eco.CO)}/сек)", fontSize = 13.sp) }
    }
    Buy("📋 Расширение: +10 к лимиту", 5_000_000.0, g) { Eco.limit += 10 }
}

@Composable
fun InvestTab(g: Game) {
    var sub by remember { mutableStateOf(0) }
    TT("ИНВЕСТИЦИИ", 18, true)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("Акции", "Недвижимость", "Крипта").forEachIndexed { i, n ->
            Button(
                onClick = { sub = i },
                enabled = sub != i,
                contentPadding = PaddingValues(8.dp)
            ) { Text(n, fontSize = 12.sp) }
        }
    }
    when (sub) {
        0 -> {
            TT("Портфель: ${fmt(Eco.stocksValue())}", 15, true, Color(0xFFB39DFF))
            TT("Дивиденды: ${fmt(Eco.stocksValue() * Eco.DIV * 3600)} в час", 12, false, Color(0xFF81C784))
            STOCKS.forEachIndexed { i, s ->
                val p = Eco.stockPrice[i]
                TT("${s.name}: ${fmt(p)} (у тебя: ${Eco.stockCount[i]})", 13)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = { g.money -= p; Eco.stockCount[i] = Eco.stockCount[i] + 1 },
                        enabled = g.money >= p,
                        contentPadding = PaddingValues(8.dp)
                    ) { Text("Купить 1", fontSize = 12.sp) }
                    Button(
                        onClick = { g.money += p * Eco.stockCount[i]; Eco.stockCount[i] = 0 },
                        enabled = Eco.stockCount[i] > 0,
                        contentPadding = PaddingValues(8.dp)
                    ) { Text("Продать все", fontSize = 12.sp) }
                }
            }
        }
        1 -> {
            ESTATES.forEachIndexed { i, e ->
                if (Eco.estates[i]) {
                    TT("✅ ${e.name}: аренда +${fmt(e.price * Eco.RENT * 3600)}/час", 13, false, Color(0xFF81C784))
                } else {
                    Buy("${e.name} (+${fmt(e.price * Eco.RENT * 3600)}/час)", e.price, g) { Eco.estates[i] = true }
                }
            }
        }
        else -> {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White, contentColor = Color.Black)
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Panel("crypto", g)
                }
            }
        }
    }
}

@Composable
fun GoodsTab(g: Game) {
    TT("ТОВАРЫ", 18, true)
    TT("Автосалон", 15, true)
    CARS.forEachIndexed { i, c ->
        val pct = (c.bonus * 100).roundToInt()
        if (Eco.cars[i]) {
            TT("✅ ${c.name} (${c.cls}): бонус +$pct%", 13, false, Color(0xFF81C784))
        } else {
            Buy("🚗 ${c.name} · ${c.cls} (+$pct%)", c.price, g) { Eco.cars[i] = true }
        }
    }
    TT("Гараж: ${Eco.cars.count { it }}/${CARS.size}, бонус к доходу +${(Eco.garageBonus() * 100).roundToInt()}%", 13, false, Color(0xFFB39DFF))
    TT("✈ Ангар и 🛥 Бухта — скоро", 13, false, Color.Gray)
    TT("Коллекции (марки, картины, часы) — скоро", 13, false, Color.Gray)
}

@Composable
fun ProfileTab(g: Game) {
    TT("ПРОФИЛЬ", 18, true)
    TT("Режим: ${if (g.mode == 1) "1 ₽/сек или 1 млн/мес" else "Стать миллионером"}", 13)
    TT("VIP: ${g.vipDays} дн.", 13)
    TT("Одежда: ${OUTFITS[g.outfit].name}", 13)
    TT("Бизнесы: ${Eco.companies.size}", 13)
    TT("Недвижимость: ${Eco.estates.count { it }}", 13)
    TT("Машины: ${Eco.cars.count { it }}", 13)
    TT("Лучший доход: ${fmt(max(g.income, 0.0))}/сек", 13)
}
