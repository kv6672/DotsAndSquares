package com.kavishgoyal.dotsandsquares

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kavishgoyal.dotsandsquares.ui.theme.DotsAndSquaresTheme
import kotlinx.coroutines.delay
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DotsAndSquaresTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainNavigation()
                }
            }
        }
    }
}

enum class Screen { LAUNCH, MENU, GAME }
enum class GameMode { PVP, PVE }

@Composable
fun MainNavigation() {
    var currentScreen by remember { mutableStateOf(Screen.LAUNCH) }
    var gameMode by remember { mutableStateOf(GameMode.PVP) }

    Crossfade(targetState = currentScreen, animationSpec = tween(800), label = "screen_transition") { screen ->
        when (screen) {
            Screen.LAUNCH -> LaunchScreen { currentScreen = Screen.MENU }
            Screen.MENU -> MenuScreen(onModeSelected = { mode ->
                gameMode = mode
                currentScreen = Screen.GAME
            })
            Screen.GAME -> DotsAndSquaresGame(gameMode) { currentScreen = Screen.MENU }
        }
    }
}

@Composable
fun LaunchScreen(onTimeout: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(2000)
        onTimeout()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF2196F3), Color(0xFF21CBF3))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Dots & Squares",
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Made by Kavish Goyal",
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
fun MenuScreen(onModeSelected: (GameMode) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Select Mode",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(48.dp))
        
        ModeButton(title = "Local PvP", subtitle = "Play with a friend", color = Color(0xFF3F51B5)) {
            onModeSelected(GameMode.PVP)
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        ModeButton(title = "Vs Computer", subtitle = "Test your skills", color = Color(0xFFF44336)) {
            onModeSelected(GameMode.PVE)
        }
    }
}

@Composable
fun ModeButton(title: String, subtitle: String, color: Color, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(100.dp),
        shape = RoundedCornerShape(20.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = title, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(text = subtitle, fontSize = 14.sp, fontWeight = FontWeight.Normal, color = Color.White.copy(alpha = 0.8f))
        }
    }
}

@Composable
fun DotsAndSquaresGame(gameMode: GameMode, onBack: () -> Unit) {
    val dotCount = 4
    val boxCount = dotCount - 1
    
    var horizontalLines by remember { mutableStateOf(List(dotCount) { List(boxCount) { -1 } }) }
    var verticalLines by remember { mutableStateOf(List(boxCount) { List(dotCount) { -1 } }) }
    var boxes by remember { mutableStateOf(List(boxCount) { List(boxCount) { -1 } }) }
    var currentPlayer by remember { mutableStateOf(0) }
    var scores by remember { mutableStateOf(listOf(0, 0)) }
    val isGameOver = boxes.all { row -> row.all { it != -1 } }

    val player1Color = Color(0xFF3F51B5)
    val player2Color = Color(0xFFF44336)
    val inactiveColor = MaterialTheme.colorScheme.outlineVariant
    val dotColor = MaterialTheme.colorScheme.onSurfaceVariant

    fun makeMove(type: LineType, r: Int, c: Int) {
        if (isGameOver) return
        if (type == LineType.HORIZONTAL && horizontalLines[r][c] != -1) return
        if (type == LineType.VERTICAL && verticalLines[r][c] != -1) return

        val newHorizontalLines = if (type == LineType.HORIZONTAL) {
            horizontalLines.mapIndexed { ri, row ->
                if (ri == r) row.toMutableList().also { it[c] = currentPlayer } else row
            }
        } else horizontalLines

        val newVerticalLines = if (type == LineType.VERTICAL) {
            verticalLines.mapIndexed { ri, row ->
                if (ri == r) row.toMutableList().also { it[c] = currentPlayer } else row
            }
        } else verticalLines

        val affectedBoxes = if (type == LineType.HORIZONTAL) {
            listOfNotNull(if (r > 0) r - 1 to c else null, if (r < boxCount) r to c else null)
        } else {
            listOfNotNull(if (c > 0) r to c - 1 else null, if (c < boxCount) r to c else null)
        }

        var boxesMadeCount = 0
        val newBoxes = boxes.mapIndexed { ri, row ->
            row.mapIndexed { ci, owner ->
                if (owner == -1 && affectedBoxes.contains(ri to ci)) {
                    val isComplete = newHorizontalLines[ri][ci] != -1 &&
                                     newHorizontalLines[ri + 1][ci] != -1 &&
                                     newVerticalLines[ri][ci] != -1 &&
                                     newVerticalLines[ri][ci + 1] != -1
                    if (isComplete) {
                        boxesMadeCount++
                        currentPlayer
                    } else owner
                } else owner
            }
        }

        horizontalLines = newHorizontalLines
        verticalLines = newVerticalLines
        if (boxesMadeCount > 0) {
            boxes = newBoxes
            scores = scores.toMutableList().also { it[currentPlayer] += boxesMadeCount }
        } else {
            currentPlayer = 1 - currentPlayer
        }
    }

    if (gameMode == GameMode.PVE && currentPlayer == 1 && !isGameOver) {
        LaunchedEffect(currentPlayer, boxes) {
            delay(800)
            val move = findBestMove(horizontalLines, verticalLines, boxCount)
            if (move != null) {
                makeMove(move.type, move.r, move.c)
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = onBack) {
                Text("← Back", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
            Text(
                text = if (gameMode == GameMode.PVP) "Local PvP" else "Vs Computer",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.width(48.dp))
        }

        Card(
            modifier = Modifier.fillMaxWidth().padding(16.dp).shadow(8.dp, RoundedCornerShape(16.dp)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ScoreItem(name = "Player 1", score = scores[0], color = player1Color, isActive = currentPlayer == 0 && !isGameOver)
                Box(modifier = Modifier.height(40.dp).width(1.dp).background(inactiveColor))
                ScoreItem(name = if (gameMode == GameMode.PVP) "Player 2" else "Computer", score = scores[1], color = player2Color, isActive = currentPlayer == 1 && !isGameOver)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (isGameOver) {
            val winnerText = if (scores[0] > scores[1]) "Player 1 Wins!" else if (scores[1] > scores[0]) (if (gameMode == GameMode.PVP) "Player 2 Wins!" else "Computer Wins!") else "It's a Draw!"
            Text(text = winnerText, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground)
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    horizontalLines = List(dotCount) { List(boxCount) { -1 } }
                    verticalLines = List(boxCount) { List(dotCount) { -1 } }
                    boxes = List(boxCount) { List(boxCount) { -1 } }
                    currentPlayer = 0
                    scores = listOf(0, 0)
                },
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Play Again", fontSize = 18.sp)
            }
        } else {
            Surface(
                color = (if (currentPlayer == 0) player1Color else player2Color).copy(alpha = 0.15f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Text(
                    text = if (currentPlayer == 1 && gameMode == GameMode.PVE) "Computer is thinking..." else "Player ${currentPlayer + 1}'s Turn",
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (currentPlayer == 0) player1Color else player2Color
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        BoxWithConstraints(
            modifier = Modifier.aspectRatio(1f).padding(32.dp).shadow(4.dp, RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp)).padding(24.dp)
        ) {
            val boardSize = constraints.maxWidth.toFloat()
            val spacing = boardSize / (dotCount - 1)

            Canvas(modifier = Modifier.fillMaxSize().pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (isGameOver || (gameMode == GameMode.PVE && currentPlayer == 1)) return@detectTapGestures
                    val line = findClosestLine(offset, spacing, dotCount)
                    if (line != null) {
                        makeMove(line.type, line.r, line.c)
                    }
                }
            }) {
                for (r in 0 until boxCount) {
                    for (c in 0 until boxCount) {
                        val owner = boxes[r][c]
                        if (owner != -1) {
                            drawRoundRect(
                                color = (if (owner == 0) player1Color else player2Color).copy(alpha = 0.25f),
                                topLeft = Offset(c * spacing + 4f, r * spacing + 4f),
                                size = androidx.compose.ui.geometry.Size(spacing - 8f, spacing - 8f),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(12f, 12f)
                            )
                        }
                    }
                }

                for (r in 0 until dotCount) {
                    for (c in 0 until boxCount) {
                        val owner = horizontalLines[r][c]
                        drawLine(
                            color = if (owner == -1) inactiveColor else if (owner == 0) player1Color else player2Color,
                            start = Offset(c * spacing + 10f, r * spacing),
                            end = Offset((c + 1) * spacing - 10f, r * spacing),
                            strokeWidth = if (owner == -1) 12f else 22f,
                            cap = androidx.compose.ui.graphics.StrokeCap.Round
                        )
                    }
                }

                for (r in 0 until boxCount) {
                    for (c in 0 until dotCount) {
                        val owner = verticalLines[r][c]
                        drawLine(
                            color = if (owner == -1) inactiveColor else if (owner == 0) player1Color else player2Color,
                            start = Offset(c * spacing, r * spacing + 10f),
                            end = Offset(c * spacing, (r + 1) * spacing - 10f),
                            strokeWidth = if (owner == -1) 12f else 22f,
                            cap = androidx.compose.ui.graphics.StrokeCap.Round
                        )
                    }
                }

                for (r in 0 until dotCount) {
                    for (c in 0 until dotCount) {
                        drawCircle(
                            color = dotColor,
                            radius = 12f,
                            center = Offset(c * spacing, r * spacing)
                        )
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.weight(1f))
    }
}

@Composable
fun ScoreItem(name: String, score: Int, color: Color, isActive: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = name,
            fontSize = 14.sp,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
            color = if (isActive) color else Color.Gray
        )
        Text(
            text = score.toString(),
            fontSize = 36.sp,
            fontWeight = FontWeight.Black,
            color = color
        )
        if (isActive) {
            Box(modifier = Modifier.size(24.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(color))
        } else {
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

enum class LineType { HORIZONTAL, VERTICAL }
data class LineInfo(val type: LineType, val r: Int, val c: Int)

fun findClosestLine(offset: Offset, spacing: Float, dotCount: Int): LineInfo? {
    val boxCount = dotCount - 1
    val x = offset.x
    val y = offset.y
    val threshold = spacing * 0.45f
    var closestLine: LineInfo? = null
    var minDistance = Float.MAX_VALUE

    for (r in 0 until dotCount) {
        for (c in 0 until boxCount) {
            val lineY = r * spacing
            val startX = c * spacing
            val endX = (c + 1) * spacing
            if (x in (startX - 10f)..(endX + 10f)) {
                val dist = kotlin.math.abs(y - lineY)
                if (dist < threshold && dist < minDistance) {
                    minDistance = dist
                    closestLine = LineInfo(LineType.HORIZONTAL, r, c)
                }
            }
        }
    }

    for (r in 0 until boxCount) {
        for (c in 0 until dotCount) {
            val lineX = c * spacing
            val startY = r * spacing
            val endY = (r + 1) * spacing
            if (y in (startY - 10f)..(endY + 10f)) {
                val dist = kotlin.math.abs(x - lineX)
                if (dist < threshold && dist < minDistance) {
                    minDistance = dist
                    closestLine = LineInfo(LineType.VERTICAL, r, c)
                }
            }
        }
    }
    return closestLine
}

fun findBestMove(hLines: List<List<Int>>, vLines: List<List<Int>>, boxCount: Int): LineInfo? {
    val availableLines = mutableListOf<LineInfo>()
    val completionMoves = mutableListOf<LineInfo>()
    val safeMoves = mutableListOf<LineInfo>()

    fun countBoxSides(ri: Int, ci: Int): Int {
        var count = 0
        if (hLines[ri][ci] != -1) count++
        if (hLines[ri + 1][ci] != -1) count++
        if (vLines[ri][ci] != -1) count++
        if (vLines[ri][ci + 1] != -1) count++
        return count
    }

    for (r in 0..boxCount) {
        for (c in 0 until boxCount) {
            if (hLines[r][c] == -1) {
                val line = LineInfo(LineType.HORIZONTAL, r, c)
                availableLines.add(line)
                val resultsIn3Sides = mutableListOf<Int>()
                if (r > 0) resultsIn3Sides.add(countBoxSides(r - 1, c))
                if (r < boxCount) resultsIn3Sides.add(countBoxSides(r, c))
                if (resultsIn3Sides.any { it == 3 }) completionMoves.add(line)
                else if (resultsIn3Sides.all { it < 2 }) safeMoves.add(line)
            }
        }
    }

    for (r in 0 until boxCount) {
        for (c in 0..boxCount) {
            if (vLines[r][c] == -1) {
                val line = LineInfo(LineType.VERTICAL, r, c)
                availableLines.add(line)
                val resultsIn3Sides = mutableListOf<Int>()
                if (c > 0) resultsIn3Sides.add(countBoxSides(r, c - 1))
                if (c < boxCount) resultsIn3Sides.add(countBoxSides(r, c))
                if (resultsIn3Sides.any { it == 3 }) completionMoves.add(line)
                else if (resultsIn3Sides.all { it < 2 }) safeMoves.add(line)
            }
        }
    }

    return when {
        completionMoves.isNotEmpty() -> completionMoves.random()
        safeMoves.isNotEmpty() -> safeMoves.random()
        availableLines.isNotEmpty() -> availableLines.random()
        else -> null
    }
}
