package com.fokusnik

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fokusnik.model.PlayingCard
import com.fokusnik.model.Suit

private val Felt = Color(0xFF071B17)
private val Gold52 = Color(0xFFE7BD68)
private val Cream52 = Color(0xFFFFF8E9)
private val Muted52 = Color(0xFFB8C5BE)

class Deck52Activity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(7, 27, 23)
        window.navigationBarColor = android.graphics.Color.rgb(7, 27, 23)
        setContent { Deck52App(onExit = { finish() }) }
    }
}

private enum class DeckStage { INTRO, PILES, REVEAL }

private fun fresh52Deck(): List<PlayingCard> {
    val ranks = listOf("A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K")
    return Suit.entries.flatMap { suit -> ranks.map { rank -> PlayingCard(rank, suit) } }
}

private fun deal52(cards: List<PlayingCard>): List<List<PlayingCard>> =
    List(2) { pile -> cards.filterIndexed { index, _ -> index % 2 == pile } }

@Composable
private fun Deck52App(onExit: () -> Unit) {
    var stage by remember { mutableStateOf(DeckStage.INTRO) }
    var deck by remember { mutableStateOf(fresh52Deck()) }
    var piles by remember { mutableStateOf(emptyList<List<PlayingCard>>()) }
    var round by remember { mutableIntStateOf(1) }
    var chosen by remember { mutableIntStateOf(-1) }
    var reveal by remember { mutableStateOf<PlayingCard?>(null) }

    fun restart() {
        deck = fresh52Deck()
        piles = emptyList()
        round = 1
        chosen = -1
        reveal = null
        stage = DeckStage.INTRO
    }

    BackHandler { onExit() }

    MaterialTheme(colorScheme = darkColorScheme(primary = Gold52, background = Felt, surface = Color(0xFF102A23))) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF12352B), Felt, Color(0xFF06130F)))).padding(18.dp)) {
            AnimatedContent(stage, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "deck52-stage") { screen ->
                when (screen) {
                    DeckStage.INTRO -> Intro52(deck, onContinue = {
                        piles = deal52(deck)
                        stage = DeckStage.PILES
                    }, onExit = onExit)
                    DeckStage.PILES -> Piles52(piles, round, onChoose = { index ->
                        if (chosen == -1) {
                            chosen = index
                            val selected = piles[index]
                            if (round == 6) {
                                reveal = selected.firstOrNull()
                                stage = DeckStage.REVEAL
                            } else {
                                deck = selected
                                piles = deal52(selected)
                                round += 1
                                chosen = -1
                            }
                        }
                    })
                    DeckStage.REVEAL -> Reveal52(reveal, onAgain = ::restart, onExit = onExit)
                }
            }
        }
    }
}

@Composable
private fun Intro52(deck: List<PlayingCard>, onContinue: () -> Unit, onExit: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val landscape = maxWidth > maxHeight
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("52 КАРТЫ", color = Gold52, fontSize = 13.sp, letterSpacing = 5.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(5.dp))
            Text("Выбери одну карту в уме", color = Color.White, fontSize = if (landscape) 27.sp else 23.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text("Запомни её. Не касайся экрана и никому не говори, какую карту выбрал.", color = Muted52, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 7.dp, bottom = 12.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(if (landscape) 13 else 4),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                items(deck) { card -> CardFace52(card, Modifier.fillMaxWidth().aspectRatio(0.72f)) }
            }
            Spacer(Modifier.height(12.dp))
            Button(onClick = onContinue, modifier = Modifier.fillMaxWidth().height(54.dp), colors = ButtonDefaults.buttonColors(containerColor = Gold52, contentColor = Color(0xFF201708))) {
                Text("Я ЗАПОМНИЛ КАРТУ", fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
            }
            TextButton(onClick = onExit) { Text("ВЕРНУТЬСЯ НАЗАД", color = Muted52) }
        }
    }
}

@Composable
private fun Piles52(piles: List<List<PlayingCard>>, round: Int, onChoose: (Int) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val landscape = maxWidth > maxHeight
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("РАУНД $round ИЗ 6", color = Gold52, fontSize = 13.sp, letterSpacing = 4.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("В какой стопке твоя карта?", color = Color.White, fontSize = if (landscape) 27.sp else 21.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text("Найди свою карту и нажми на всю стопку.", color = Muted52, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp, bottom = 14.dp))
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                piles.forEachIndexed { index, cards ->
                    Column(
                        Modifier.weight(1f).fillMaxHeight()
                            .border(1.dp, Gold52.copy(alpha = .65f), RoundedCornerShape(12.dp))
                            .background(Color(0xFF102A23).copy(alpha = .8f), RoundedCornerShape(12.dp))
                            .clickable { onChoose(index) }
                            .padding(horizontal = 5.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(if (cards.size > 7) 2.dp else 7.dp)
                    ) {
                        Text(listOf("I", "II")[index], color = Gold52, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        cards.forEach { card ->
                            Row(
                                Modifier.weight(1f).fillMaxWidth()
                                    .border(1.dp, Color(0xFFE7DDC9), RoundedCornerShape(3.dp))
                                    .background(Cream52, RoundedCornerShape(3.dp))
                                    .padding(horizontal = 3.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(card.rank, color = if (card.suit.red) Color(0xFFC72E43) else Color(0xFF17221D), fontSize = if (cards.size > 12) 10.sp else 13.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 12.sp)
                                Spacer(Modifier.width(3.dp))
                                Text(card.suit.symbol, color = if (card.suit.red) Color(0xFFC72E43) else Color(0xFF17221D), fontSize = if (cards.size > 12) 11.sp else 15.sp, lineHeight = 15.sp)
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text("ВЫБРАТЬ", color = Gold52, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("В каждом раунде выбирай одну из двух стопок, где находится твоя карта.", color = Muted52, fontSize = 12.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun CardFace52(card: PlayingCard, modifier: Modifier = Modifier) {
    val ink = if (card.suit.red) Color(0xFFC72E43) else Color(0xFF17221D)
    Column(
        modifier.border(1.dp, Color(0xFFE7DDC9), RoundedCornerShape(6.dp))
            .background(Cream52, RoundedCornerShape(6.dp)).padding(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(card.rank, color = ink, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 14.sp)
        Text(card.suit.symbol, color = ink, fontSize = 18.sp, lineHeight = 19.sp)
    }
}

@Composable
private fun Reveal52(card: PlayingCard?, onAgain: () -> Unit, onExit: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val landscape = maxWidth > maxHeight
        val ink = if (card?.suit?.red == true) Color(0xFFC72E43) else Color(0xFF17221D)
        if (landscape) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(35.dp)) {
                Box(Modifier.weight(1f).fillMaxHeight(.9f), contentAlignment = Alignment.Center) {
                    CardFace52(card ?: PlayingCard("?", Suit.SPADES), Modifier.fillMaxHeight().aspectRatio(.72f))
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text("ТАЙНА РАСКРЫТА", color = Gold52, fontSize = 15.sp, letterSpacing = 5.sp)
                    Spacer(Modifier.height(15.dp))
                    Text("Твоя карта...", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                    Text(card?.label ?: "", color = if (card?.suit?.red == true) Color(0xFFFF6676) else Color.White, fontSize = 48.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.height(25.dp))
                    Button(onClick = onAgain, modifier = Modifier.fillMaxWidth().height(56.dp), colors = ButtonDefaults.buttonColors(containerColor = Gold52, contentColor = Color(0xFF201708))) { Text("ЕЩЁ РАЗ", fontWeight = FontWeight.ExtraBold) }
                    TextButton(onClick = onExit) { Text("В ГЛАВНОЕ МЕНЮ", color = Muted52) }
                }
            }
        } else {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text("ТАЙНА РАСКРЫТА", color = Gold52, fontSize = 14.sp, letterSpacing = 4.sp)
                Spacer(Modifier.height(22.dp))
                CardFace52(card ?: PlayingCard("?", Suit.SPADES), Modifier.height(280.dp).aspectRatio(.72f))
                Spacer(Modifier.height(20.dp))
                Text("Твоя карта!", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(20.dp))
                Button(onClick = onAgain, modifier = Modifier.fillMaxWidth().height(54.dp), colors = ButtonDefaults.buttonColors(containerColor = Gold52, contentColor = Color(0xFF201708))) { Text("ЕЩЁ РАЗ", fontWeight = FontWeight.ExtraBold) }
                TextButton(onClick = onExit) { Text("В ГЛАВНОЕ МЕНЮ", color = Muted52) }
            }
        }
    }
}
