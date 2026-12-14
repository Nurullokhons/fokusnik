package com.fokusnik

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.fokusnik.engine.MagicEngine
import com.fokusnik.model.PlayingCard

private val Night = Color(0xFF090A0F)
private val Panel = Color(0xFF151821)
private val Gold = Color(0xFFE7BD68)
private val Muted = Color(0xFF9DA3B2)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(9, 10, 15)
        window.navigationBarColor = android.graphics.Color.rgb(9, 10, 15)
        setContent { FokusnikApp() }
    }
}

private enum class Stage { HOME, INTRO, PILES, REVEAL }

@Composable
private fun FokusnikApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var stage by remember { mutableStateOf(Stage.HOME) }
    var deck by remember { mutableStateOf(MagicEngine.newDeck()) }
    var round by remember { mutableIntStateOf(1) }
    var piles by remember { mutableStateOf(emptyList<List<PlayingCard>>()) }
    var revealed by remember { mutableStateOf<PlayingCard?>(null) }
    var selectedPile by remember { mutableStateOf<Int?>(null) }
    var roundBanner by remember { mutableIntStateOf(0) }

    fun start() {
        deck = MagicEngine.newDeck()
        round = 1
        piles = emptyList()
        revealed = null
        selectedPile = null
        roundBanner = 0
        stage = Stage.INTRO
    }

    LaunchedEffect(selectedPile) {
        val chosen = selectedPile ?: return@LaunchedEffect
        delay(700)
        deck = MagicEngine.collect(piles, chosen)
        if (round == 3) {
            revealed = MagicEngine.reveal(deck)
            stage = Stage.REVEAL
        } else {
            round += 1
            piles = MagicEngine.dealIntoPiles(deck)
            selectedPile = null
            roundBanner = round
        }
    }

    LaunchedEffect(roundBanner) {
        if (roundBanner != 0) {
            delay(1150)
            roundBanner = 0
        }
    }

    BackHandler(enabled = stage != Stage.HOME) {
        selectedPile = null
        roundBanner = 0
        stage = Stage.HOME
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Gold, background = Night, surface = Panel,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Box(Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF17131A), Night, Color(0xFF090D13)))
        )) {
            AnimatedContent(
                targetState = stage,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "screen"
            ) { current ->
                when (current) {
                    Stage.HOME -> HomeScreen(onStart = ::start, on52Cards = { context.startActivity(android.content.Intent(context, Deck52Activity::class.java)) })
                    Stage.INTRO -> IntroScreen(deck = deck, onContinue = {
                        piles = MagicEngine.dealIntoPiles(deck)
                        stage = Stage.PILES
                    })
                    Stage.PILES -> PilesScreen(
                        piles = piles,
                        round = round,
                        selectedPile = selectedPile,
                        interactionLocked = roundBanner != 0,
                        onChoose = { chosen -> if (selectedPile == null && roundBanner == 0) selectedPile = chosen }
                    )
                    Stage.REVEAL -> RevealScreen(revealed, onAgain = ::start, onExit = { stage = Stage.HOME })
                }
            }

            if (roundBanner != 0) RoundAnnouncement(roundBanner)
        }
    }
}

@Composable
private fun HomeScreen(onStart: () -> Unit, on52Cards: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().padding(22.dp)) {
        val landscape = maxWidth > maxHeight
        if (landscape) {
            Row(
                Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(34.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MagicHatMark(Modifier.weight(1f).fillMaxHeight())
                Column(
                    Modifier.weight(1.25f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    HomeTitle()
                    Spacer(Modifier.height(24.dp))
                    GoldButton("НАЧАТЬ ФОКУС · 21 КАРТА", onStart)
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = on52Cards, modifier = Modifier.fillMaxWidth().height(50.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Gold), colors = ButtonDefaults.outlinedButtonColors(contentColor = Gold)) { Text("НОВЫЙ ФОКУС · 52 КАРТЫ", fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp) }
                    Spacer(Modifier.height(12.dp))
                    Text("Один выбор. Три раунда. Одна тайна.", color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center)
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                HomeTitle()
                Spacer(Modifier.height(30.dp))
                MagicHatMark(Modifier.weight(0.9f).fillMaxWidth())
                Spacer(Modifier.height(25.dp))
                GoldButton("НАЧАТЬ ФОКУС · 21 КАРТА", onStart)
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = on52Cards, modifier = Modifier.fillMaxWidth().height(50.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Gold), colors = ButtonDefaults.outlinedButtonColors(contentColor = Gold)) { Text("НОВЫЙ ФОКУС · 52 КАРТЫ", fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp) }
                Spacer(Modifier.height(12.dp))
                Text("Один выбор. Три раунда. Одна тайна.", color = Muted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun HomeTitle() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("✦", color = Gold, fontSize = 30.sp)
        Text("ФОКУСНИК", color = Gold, fontSize = 31.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp)
        Text("ИСКУССТВО НЕВОЗМОЖНОГО", color = Muted, fontSize = 9.sp, letterSpacing = 2.sp)
    }
}

@Composable
private fun MagicHatMark(modifier: Modifier = Modifier) {
    Box(
        modifier.border(1.dp, Gold.copy(alpha = .65f), RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF351A25), Color(0xFF10131C))), RoundedCornerShape(18.dp)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("✧", color = Gold, fontSize = 32.sp)
            Text("♠", color = Color.White, fontSize = 72.sp)
            Text("21", color = Gold, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text("THE MAGIC TRICK", color = Muted, fontSize = 9.sp, letterSpacing = 2.sp)
        }
    }
}

@Composable
private fun IntroScreen(deck: List<PlayingCard>, onContinue: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        val landscape = maxWidth > maxHeight
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("ПЕРВЫЙ ШАГ", color = Gold, fontSize = 11.sp, letterSpacing = 3.sp)
            Spacer(Modifier.height(5.dp))
            Text(
                "Выбери карту в уме",
                color = Color.White,
                fontSize = if (landscape) 21.sp else 25.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                "Внимательно посмотри на все 21 карты. Выбери одну и запомни её. Не нажимай на неё и никому не говори, какая это карта.",
                color = Muted,
                fontSize = if (landscape) 11.sp else 13.sp,
                lineHeight = if (landscape) 15.sp else 19.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 5.dp, bottom = 8.dp)
            )
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(if (landscape) 5.dp else 7.dp)
            ) {
                deck.chunked(if (landscape) 7 else 3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        row.forEach { card ->
                            Box(Modifier.weight(1f)) { FullCard(card, compact = landscape) }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            GoldButton("Я ЗАПОМНИЛ КАРТУ", onContinue)
            Text("Карта должна остаться только в твоей памяти", color = Muted, fontSize = 9.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun FullCard(card: PlayingCard, compact: Boolean) {
    val ink = if (card.suit.red) Color(0xFFD52F43) else Color(0xFF20232B)
    Column(
        Modifier.fillMaxWidth().height(if (compact) 55.dp else 67.dp)
            .border(1.dp, Color(0xFFE2D8C8), RoundedCornerShape(8.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFFFFDF7), Color(0xFFE9E0D0))), RoundedCornerShape(8.dp))
            .padding(horizontal = 5.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(card.rank, color = ink, fontSize = if (compact) 14.sp else 17.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 17.sp)
        Text(card.suit.symbol, color = ink, fontSize = if (compact) 20.sp else 25.sp, lineHeight = 23.sp)
    }
}

@Composable
private fun PilesScreen(
    piles: List<List<PlayingCard>>,
    round: Int,
    selectedPile: Int?,
    interactionLocked: Boolean,
    onChoose: (Int) -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val landscape = maxWidth > maxHeight
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text("РАУНД $round ИЗ 3", color = Gold, fontSize = 12.sp, letterSpacing = 3.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(7.dp))
        Text("В какой стопке твоя карта?", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Text("Найди свою карту и нажми на соответствующую стопку.", color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 5.dp, bottom = 10.dp))
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            piles.forEachIndexed { pileIndex, cards ->
                val isSelected = selectedPile == pileIndex
                val lift by androidx.compose.animation.core.animateDpAsState(
                    targetValue = if (isSelected) (-18).dp else 0.dp,
                    label = "pile-lift-$pileIndex"
                )
                Column(
                    Modifier.weight(1f).fillMaxHeight().offset(y = lift)
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) Gold else Gold.copy(alpha = .45f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .background(if (isSelected) Color(0xFF393020) else Panel.copy(alpha = .8f), RoundedCornerShape(12.dp))
                        .clickable(enabled = selectedPile == null && !interactionLocked) { onChoose(pileIndex) }
                        .padding(horizontal = 5.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Text(listOf("I", "II", "III")[pileIndex], color = Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    cards.forEach { MiniCard(it, landscape) }
                    Text(if (isSelected) "ВЫБРАНА ✓" else "ВЫБРАТЬ", color = Gold, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            if (selectedPile != null) "Стопка выбрана..." else "Нажми на одну из трёх стопок",
            color = if (selectedPile != null) Gold else Muted,
            fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
        )
        }
    }
}

@Composable
private fun RoundAnnouncement(round: Int) {
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.55f, stiffness = 220f),
        label = "round-announcement"
    )
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .84f)), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("✦", color = Gold, fontSize = 34.sp)
            Spacer(Modifier.height(8.dp))
            Text("РАУНД", color = Muted, fontSize = 16.sp, letterSpacing = 7.sp)
            Text("$round", color = Gold, fontSize = 96.sp, fontWeight = FontWeight.Black, modifier = Modifier.scale(scale))
            Text("СМОТРИ ВНИМАТЕЛЬНО", color = Color.White, fontSize = 11.sp, letterSpacing = 3.sp)
            Spacer(Modifier.height(14.dp))
            Text("✧     ✦     ✧", color = Gold.copy(alpha = .8f), fontSize = 22.sp)
        }
    }
}

@Composable
private fun ColumnScope.MiniCard(card: PlayingCard, landscape: Boolean) {
    val ink = if (card.suit.red) Color(0xFFD64A55) else Color(0xFF20232B)
    Box(
        Modifier.weight(1f).fillMaxWidth().padding(vertical = 1.dp)
            .background(Color(0xFFF7F2E9), RoundedCornerShape(4.dp)).padding(horizontal = 3.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center
    ) {
        if (landscape) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Text(card.rank, color = ink, fontSize = 11.sp, fontWeight = FontWeight.Bold, lineHeight = 12.sp)
                Spacer(Modifier.width(3.dp))
                Text(card.suit.symbol, color = ink, fontSize = 12.sp, lineHeight = 13.sp)
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text(card.rank, color = ink, fontSize = 10.sp, fontWeight = FontWeight.Bold, lineHeight = 10.sp)
                Text(card.suit.symbol, color = ink, fontSize = 13.sp, lineHeight = 13.sp)
            }
        }
    }
}

@Composable
private fun RevealScreen(card: PlayingCard?, onAgain: () -> Unit, onExit: () -> Unit) {
    val flip = remember { Animatable(0f) }
    val density = LocalDensity.current

    LaunchedEffect(card) {
        flip.snapTo(0f)
        delay(650)
        flip.animateTo(180f, animationSpec = tween(1250))
    }

    BoxWithConstraints(Modifier.fillMaxSize().padding(18.dp)) {
        val landscape = maxWidth > maxHeight
        val showFace = flip.value >= 90f
        val ink = if (card?.suit?.red == true) Color(0xFFD52F43) else Color(0xFF171923)
        val cardBrush = if (showFace) {
            Brush.verticalGradient(listOf(Color(0xFFFFFDF7), Color(0xFFE9E0D0)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFF351A25), Color(0xFF10131C)))
        }
        val cardModifier = Modifier
            .graphicsLayer {
                rotationY = flip.value
                cameraDistance = 14f * density.density
            }
            .border(2.dp, Gold, RoundedCornerShape(18.dp))
            .background(cardBrush, RoundedCornerShape(18.dp))

        if (landscape) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(30.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).fillMaxHeight(.9f), contentAlignment = Alignment.Center) {
                    Box(cardModifier.fillMaxHeight().aspectRatio(.72f), contentAlignment = Alignment.Center) {
                        if (showFace && card != null) {
                            Column(
                                Modifier.graphicsLayer { rotationY = 180f }.fillMaxSize().padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(card.label, color = ink, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                                Text(card.suit.symbol, color = ink, fontSize = 80.sp)
                            }
                        } else {
                            Text("✦", color = Gold, fontSize = 92.sp)
                        }
                    }
                }
                Column(Modifier.weight(1.2f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text("ТАЙНА РАСКРЫТА", color = Gold, fontSize = 12.sp, letterSpacing = 4.sp)
                    Spacer(Modifier.height(10.dp))
                    Text(if (showFace) "Твоя карта!" else "Я знаю, что ты выбрал...", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(10.dp))
                    if (showFace) {
                        Text("Совпала?", color = Gold, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                        Text("Магия была рядом всё это время.", color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center)
                    }
                    Spacer(Modifier.height(22.dp))
                    GoldButton("ПОВТОРИТЬ ФОКУС", onAgain)
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onExit,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Gold),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Gold)
                    ) { Text("В ГЛАВНОЕ МЕНЮ", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                }
            }
        } else {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text("ТАЙНА РАСКРЫТА", color = Gold, fontSize = 12.sp, letterSpacing = 4.sp)
                Spacer(Modifier.height(12.dp))
                Text(if (showFace) "Твоя карта!" else "Я знаю, что ты выбрал...", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Spacer(Modifier.height(18.dp))
                Box(cardModifier.height(250.dp).width(178.dp), contentAlignment = Alignment.Center) {
                    if (showFace && card != null) {
                        Column(
                            Modifier.graphicsLayer { rotationY = 180f }.fillMaxSize().padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(card.label, color = ink, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            Text(card.suit.symbol, color = ink, fontSize = 80.sp)
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("✦", color = Gold, fontSize = 68.sp)
                            Text("ФОКУСНИК", color = Color.White, fontSize = 12.sp, letterSpacing = 3.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
                if (showFace) {
                    Text("Совпала?", color = Gold, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    Text("Магия была рядом всё это время.", color = Muted, fontSize = 13.sp)
                    Spacer(Modifier.height(18.dp))
                }
                GoldButton("ПОВТОРИТЬ ФОКУС", onAgain)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onExit,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Gold),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Gold)
                ) { Text("В ГЛАВНОЕ МЕНЮ", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
private fun GoldButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(54.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Color(0xFF17120A))
    ) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.1.sp)
    }
}
