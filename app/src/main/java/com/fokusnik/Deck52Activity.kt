package com.fokusnik

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.fadeIn
import androidx.compose.animation.core.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fokusnik.model.PlayingCard
import com.fokusnik.model.Suit
import kotlinx.coroutines.delay

private val Felt = Color(0xFF071B17)
private val Gold52 = Color(0xFFE7BD68)
private val Cream52 = Color(0xFFFFF8E9)
private val Muted52 = Color(0xFFB8C5BE)
private val Ink52 = Color(0xFF17221D)

class Deck52Activity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(7, 27, 23)
        window.navigationBarColor = android.graphics.Color.rgb(7, 27, 23)
        setContent { Deck52App(onExit = { finish() }) }
    }
}

private enum class DeckStage { INTRO, PILES, REVEAL }

/** A visible card is either part of the trick's live set or only fills a visual slot. */
private data class CardSlot(val card: PlayingCard, val isReal: Boolean)

/**
 * Keeps REAL cards in their original sequence. They are dealt round-robin into four piles.
 * FILLER cards are the remaining unique cards and are shuffled for every new round.
 * REAL cards are spread through each pile; fillers occupy every remaining position.
 */
private fun deal52(realCards: List<PlayingCard>, fullDeck: List<PlayingCard>): List<List<CardSlot>> {
    require(realCards.isNotEmpty() && realCards.size <= 52)
    require(realCards.distinct().size == realCards.size)
    require(fullDeck.size == 52 && fullDeck.distinct().size == 52)

    val realSet = realCards.toSet()
    require(fullDeck.containsAll(realSet))

    val piles = List(4) { MutableList<CardSlot?>(13) { null } }
    val counts = IntArray(4)
    val realByPile = List(4) { mutableListOf<PlayingCard>() }

    realCards.forEachIndexed { index, card ->
        val pile = index % 4
        realByPile[pile].add(card)
        counts[pile]++
    }

    for (pileIndex in 0 until 4) {
        val cards = realByPile[pileIndex]
        val count = cards.size
        cards.forEachIndexed { cardIndex, card ->
            val position = (((cardIndex + 1) * 13.0) / (count + 1)).toInt().coerceIn(0, 12)
            var freePosition = position
            while (piles[pileIndex][freePosition] != null) {
                freePosition = (freePosition + 1) % 13
            }
            piles[pileIndex][freePosition] = CardSlot(card, true)
        }
    }

    val fillers = fullDeck.filterNot { it in realSet }.shuffled().iterator()
    for (pileIndex in 0 until 4) {
        for (position in 0 until 13) {
            if (piles[pileIndex][position] == null) {
                check(fillers.hasNext())
                piles[pileIndex][position] = CardSlot(fillers.next(), false)
            }
        }
    }

    check(!fillers.hasNext())
    val result = piles.map { pile -> pile.map { requireNotNull(it) } }
    check(result.sumOf { it.size } == 52)
    check(result.flatten().map { it.card }.toSet().size == 52)
    check(result.flatten().count { it.isReal } == realCards.size)
    return result
}

@Composable
private fun Deck52App(onExit: () -> Unit) {
    var stage by remember { mutableStateOf(DeckStage.INTRO) }
    var fullDeck by remember { mutableStateOf(fresh52Deck().shuffled()) }
    var realCards by remember { mutableStateOf(fullDeck) }
    var piles by remember { mutableStateOf(emptyList<List<CardSlot>>()) }
    var round by remember { mutableIntStateOf(1) }
    var selectedPile by remember { mutableIntStateOf(-1) }
    var roundBanner by remember { mutableIntStateOf(0) }
    var revealCard by remember { mutableStateOf<PlayingCard?>(null) }

    fun restart() {
        fullDeck = fresh52Deck().shuffled()
        realCards = fullDeck
        piles = emptyList()
        round = 1
        selectedPile = -1
        roundBanner = 0
        revealCard = null
        stage = DeckStage.INTRO
    }

    LaunchedEffect(selectedPile) {
        val chosen = selectedPile
        if (chosen !in 0..3 || stage != DeckStage.PILES) return@LaunchedEffect
        delay(700)
        val nextRealCards = piles[chosen].filter { it.isReal }.map { it.card }
        check(nextRealCards.isNotEmpty())

        if (round == 3) {
            check(nextRealCards.size == 1) { "После третьего выбора должна остаться одна REAL-карта" }
            realCards = nextRealCards
            revealCard = nextRealCards.single()
            stage = DeckStage.REVEAL
        } else {
            realCards = nextRealCards
            round += 1
            piles = deal52(realCards, fullDeck)
            selectedPile = -1
            roundBanner = round
        }
    }

    LaunchedEffect(roundBanner) {
        if (roundBanner != 0) {
            delay(1050)
            roundBanner = 0
        }
    }

    BackHandler(enabled = true) { onExit() }

    MaterialTheme(colorScheme = darkColorScheme(primary = Gold52, background = Felt, surface = Color(0xFF102A23))) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0xFF12352B), Felt, Color(0xFF06130F)))
            ).padding(14.dp)
        ) {
            AnimatedContent(
                targetState = stage,
                transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(250)) },
                label = "deck52-stage"
            ) { screen ->
                when (screen) {
                    DeckStage.INTRO -> Intro52(
                        deck = fullDeck,
                        onContinue = {
                            realCards = fullDeck
                            round = 1
                            piles = deal52(realCards, fullDeck)
                            stage = DeckStage.PILES
                        },
                        onExit = onExit
                    )
                    DeckStage.PILES -> Piles52(
                        piles = piles,
                        round = round,
                        selectedPile = selectedPile,
                        interactionLocked = roundBanner != 0,
                        onChoose = { index ->
                            if (selectedPile == -1 && roundBanner == 0) selectedPile = index
                        }
                    )
                    DeckStage.REVEAL -> Reveal52(revealCard, onAgain = ::restart, onExit = onExit)
                }
            }

            if (roundBanner != 0) RoundAnnouncement52(roundBanner)
        }
    }
}

private fun fresh52Deck(): List<PlayingCard> {
    val ranks = listOf("A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K")
    return Suit.entries.flatMap { suit -> ranks.map { rank -> PlayingCard(rank, suit) } }
}

@Composable
private fun Intro52(deck: List<PlayingCard>, onContinue: () -> Unit, onExit: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val landscape = maxWidth > maxHeight
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("52 КАРТЫ", color = Gold52, fontSize = 12.sp, letterSpacing = 5.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(3.dp))
            Text(
                "Выбери одну карту в уме",
                color = Color.White,
                fontSize = if (landscape) 22.sp else 21.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                "Запомни её. Не касайся экрана и никому не говори, какую карту выбрал.",
                color = Muted52,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp, bottom = 7.dp)
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(if (landscape) 13 else 4),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(deck) { card ->
                    CardFace52(card, Modifier.fillMaxWidth().height(if (landscape) 43.dp else 42.dp))
                }
            }
            Spacer(Modifier.height(7.dp))
            Button(
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Gold52, contentColor = Color(0xFF201708))
            ) {
                Text("Я ЗАПОМНИЛ КАРТУ", fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp, fontSize = 12.sp)
            }
            TextButton(onClick = onExit, contentPadding = PaddingValues(vertical = 2.dp)) {
                Text("ВЕРНУТЬСЯ НАЗАД", color = Muted52, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun Piles52(
    piles: List<List<CardSlot>>,
    round: Int,
    selectedPile: Int,
    interactionLocked: Boolean,
    onChoose: (Int) -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val landscape = maxWidth > maxHeight
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("РАУНД $round ИЗ 3", color = Gold52, fontSize = 12.sp, letterSpacing = 4.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(5.dp))
            Text(
                "В какой стопке твоя карта?",
                color = Color.White,
                fontSize = if (landscape) 22.sp else 19.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                "Найди свою карту и нажми на соответствующую стопку.",
                color = Muted52,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
            )
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                piles.forEachIndexed { index, cards ->
                    val isSelected = selectedPile == index
                    val lift by animateDpAsState(
                        targetValue = if (isSelected) (-16).dp else 0.dp,
                        animationSpec = tween(420),
                        label = "pile-lift-$index"
                    )
                    Column(
                        Modifier.weight(1f).fillMaxHeight().offset(y = lift)
                            .border(
                                if (isSelected) 2.dp else 1.dp,
                                if (isSelected) Gold52 else Gold52.copy(alpha = .55f),
                                RoundedCornerShape(9.dp)
                            )
                            .background(
                                if (isSelected) Color(0xFF393020) else Color(0xFF102A23).copy(alpha = .82f),
                                RoundedCornerShape(9.dp)
                            )
                            .clickable(enabled = selectedPile == -1 && !interactionLocked) { onChoose(index) }
                            .padding(horizontal = 3.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Text(listOf("I", "II", "III", "IV")[index], color = Gold52, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        cards.forEach { slot -> MiniCard52(slot.card, landscape) }
                        Text(
                            if (isSelected) "ВЫБРАНА ✓" else "ВЫБРАТЬ",
                            color = Gold52,
                            fontSize = if (landscape) 8.sp else 7.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = .3.sp
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                if (selectedPile != -1) "Стопка выбрана..." else "Нажми на одну из четырёх стопок",
                color = if (selectedPile != -1) Gold52 else Muted52,
                fontSize = 10.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun RoundAnnouncement52(round: Int) {
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .84f)), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("✦", color = Gold52, fontSize = 32.sp)
            Spacer(Modifier.height(7.dp))
            Text("РАУНД", color = Muted52, fontSize = 15.sp, letterSpacing = 7.sp)
            Text("$round", color = Gold52, fontSize = 88.sp, fontWeight = FontWeight.Black)
            Text("СМОТРИ ВНИМАТЕЛЬНО", color = Color.White, fontSize = 10.sp, letterSpacing = 3.sp)
            Spacer(Modifier.height(12.dp))
            Text("✧     ✦     ✧", color = Gold52.copy(alpha = .85f), fontSize = 21.sp)
        }
    }
}

@Composable
private fun ColumnScope.MiniCard52(card: PlayingCard, landscape: Boolean) {
    val ink = if (card.suit.red) Color(0xFFC72E43) else Ink52
    Row(
        Modifier.fillMaxWidth().weight(1f)
            .padding(vertical = 1.dp)
            .background(Cream52, RoundedCornerShape(3.dp))
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(card.rank, color = ink, fontSize = if (landscape) 9.sp else 8.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 10.sp)
        Spacer(Modifier.width(2.dp))
        Text(card.suit.symbol, color = ink, fontSize = if (landscape) 11.sp else 10.sp, lineHeight = 11.sp)
    }
}

@Composable
private fun CardFace52(card: PlayingCard, modifier: Modifier = Modifier) {
    val ink = if (card.suit.red) Color(0xFFC72E43) else Ink52
    Column(
        modifier.border(1.dp, Color(0xFFE7DDC9), RoundedCornerShape(5.dp))
            .background(Cream52, RoundedCornerShape(5.dp)).padding(1.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(card.rank, color = ink, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 12.sp)
        Text(card.suit.symbol, color = ink, fontSize = 16.sp, lineHeight = 17.sp)
    }
}

@Composable
private fun Reveal52(card: PlayingCard?, onAgain: () -> Unit, onExit: () -> Unit) {
    val flip = remember { Animatable(0f) }
    val density = LocalDensity.current
    LaunchedEffect(card) {
        flip.snapTo(0f)
        delay(650)
        flip.animateTo(180f, animationSpec = tween(1250))
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val landscape = maxWidth > maxHeight
        val showFace = flip.value >= 90f
        val cardBrush = if (showFace) {
            Brush.verticalGradient(listOf(Cream52, Cream52))
        } else {
            Brush.verticalGradient(listOf(Color(0xFF294D40), Color(0xFF0A211A)))
        }
        val cardModifier = Modifier
            .graphicsLayer {
                rotationY = flip.value
                cameraDistance = 14f * density.density
            }
            .border(2.dp, Gold52, RoundedCornerShape(18.dp))
            .background(cardBrush, RoundedCornerShape(18.dp))

        if (landscape) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                Box(Modifier.weight(1f).fillMaxHeight(.88f), contentAlignment = Alignment.Center) {
                    Box(cardModifier.fillMaxHeight().aspectRatio(.72f), contentAlignment = Alignment.Center) {
                        if (showFace && card != null) {
                            Column(
                                Modifier.graphicsLayer { rotationY = 180f }.fillMaxSize().padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                val ink = if (card.suit.red) Color(0xFFC72E43) else Ink52
                                Text(card.rank, color = ink, fontSize = 42.sp, fontWeight = FontWeight.Black)
                                Text(card.suit.symbol, color = ink, fontSize = 100.sp)
                                Text(card.label, color = ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Text("✦", color = Gold52, fontSize = 92.sp)
                        }
                    }
                }
                Column(Modifier.weight(1.1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text("ТАЙНА РАСКРЫТА", color = Gold52, fontSize = 14.sp, letterSpacing = 5.sp)
                    Spacer(Modifier.height(12.dp))
                    Text(if (showFace) "Твоя карта!" else "Я знаю, что ты выбрал...", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(20.dp))
                    Button(onClick = onAgain, modifier = Modifier.fillMaxWidth().height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = Gold52, contentColor = Color(0xFF201708))) {
                        Text("ЕЩЁ РАЗ", fontWeight = FontWeight.ExtraBold)
                    }
                    TextButton(onClick = onExit) { Text("В ГЛАВНОЕ МЕНЮ", color = Muted52) }
                }
            }
        } else {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text("ТАЙНА РАСКРЫТА", color = Gold52, fontSize = 13.sp, letterSpacing = 4.sp)
                Spacer(Modifier.height(16.dp))
                Text(if (showFace) "Твоя карта!" else "Я знаю, что ты выбрал...", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Spacer(Modifier.height(18.dp))
                Box(cardModifier.height(245.dp).aspectRatio(.72f), contentAlignment = Alignment.Center) {
                    if (showFace && card != null) {
                        Column(
                            Modifier.graphicsLayer { rotationY = 180f }.fillMaxSize().padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            val ink = if (card.suit.red) Color(0xFFC72E43) else Ink52
                            Text(card.rank, color = ink, fontSize = 38.sp, fontWeight = FontWeight.Black)
                            Text(card.suit.symbol, color = ink, fontSize = 88.sp)
                            Text(card.label, color = ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("✦", color = Gold52, fontSize = 68.sp)
                            Text("ФОКУСНИК", color = Cream52, fontSize = 12.sp, letterSpacing = 3.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
                Button(onClick = onAgain, modifier = Modifier.fillMaxWidth().height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = Gold52, contentColor = Color(0xFF201708))) {
                    Text("ЕЩЁ РАЗ", fontWeight = FontWeight.ExtraBold)
                }
                TextButton(onClick = onExit) { Text("В ГЛАВНОЕ МЕНЮ", color = Muted52) }
            }
        }
    }
}
