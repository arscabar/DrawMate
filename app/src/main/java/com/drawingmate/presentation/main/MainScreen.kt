package com.drawingmate.presentation.main

import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.toComposePathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke as DrawScopeStroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.drawingmate.domain.model.Couple
import com.drawingmate.domain.model.Drawing
import com.drawingmate.domain.model.Stroke
import com.drawingmate.domain.model.User
import com.drawingmate.presentation.canvas.createBezierPath
import com.drawingmate.presentation.ui.theme.LightPrimary
import com.drawingmate.presentation.ui.theme.LightSecondary
import kotlinx.coroutines.delay
import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: MainViewModel,
    user: User,
    couple: Couple,
    onDrawMissionClick: () -> Unit,
    onDrawQuizClick: () -> Unit,
    onCalendarClick: () -> Unit,
    onDisconnectClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    
    var selectedQuiz by remember { mutableStateOf<Drawing?>(null) }
    var selectedMyQuiz by remember { mutableStateOf<Drawing?>(null) }
    var showDisconnectDialog by remember { mutableStateOf(false) }
    var activePingEmoji by remember { mutableStateOf<String?>(null) }
    val shakeRotation = remember { Animatable(0f) }
    val scale = remember { Animatable(0f) }

    LaunchedEffect(user, couple) {
        viewModel.observeDrawingsAndPings(user, couple)
    }

    val lastPingReceived = uiState.lastPingReceived
    val lastPingTime = uiState.lastPingTime
    
    LaunchedEffect(lastPingReceived, lastPingTime) {
        if (lastPingReceived != null) {
            activePingEmoji = lastPingReceived
        }
    }

    LaunchedEffect(activePingEmoji) {
        if (activePingEmoji != null) {
            scale.snapTo(0f)
            shakeRotation.snapTo(0f)
            scale.animateTo(1.2f, animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium))
            scale.animateTo(1.0f, animationSpec = spring(dampingRatio = 0.6f))
            
            repeat(3) {
                shakeRotation.animateTo(15f, animationSpec = tween(70, easing = LinearEasing))
                shakeRotation.animateTo(-15f, animationSpec = tween(70, easing = LinearEasing))
            }
            shakeRotation.animateTo(0f, animationSpec = tween(70, easing = LinearEasing))
            
            delay(800)
            scale.animateTo(0f, animationSpec = tween(200))
            activePingEmoji = null
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("드로잉 메이트", fontWeight = FontWeight.ExtraBold) },
                    actions = {
                        IconButton(onClick = onCalendarClick) {
                            Icon(imageVector = Icons.Rounded.DateRange, contentDescription = "달력", tint = MaterialTheme.colorScheme.primary)
                        }
                        TextButton(onClick = { showDisconnectDialog = true }) {
                            Icon(imageVector = Icons.Rounded.BrokenImage, contentDescription = "연결 끊기", tint = MaterialTheme.colorScheme.error)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("연결끊기", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            modifier = modifier
        ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // Mission banner
            item {
                MissionBanner(missionText = uiState.dailyMission)
            }

            // Drawings Section
            item {
                DrawingsSection(
                    myDrawing = uiState.myMissionDrawing,
                    partnerDrawing = uiState.partnerMissionDrawing,
                    onDrawClick = onDrawMissionClick
                )
            }

            // Quizzes Section
            item {
                QuizzesSection(
                    quizzes = uiState.quizDrawings,
                    currentUserId = user.uid,
                    onCreateQuizClick = onDrawQuizClick,
                    onQuizClick = { drawing ->
                        if (drawing.userId == user.uid) {
                            selectedMyQuiz = drawing
                        } else if (!drawing.isGuessed) {
                            selectedQuiz = drawing
                        }
                    }
                )
            }

            // Emotion Ping Section
            item {
                PingSection(
                    lastPingReceived = uiState.lastPingReceived,
                    isSending = uiState.isSendingPing,
                    onSendPing = { emoji ->
                        viewModel.sendEmotionPing(couple.id, user.uid, emoji)
                        activePingEmoji = emoji
                    }
                )
            }
        }
    }
    }

    // Emoji Shaking Overlay
    if (activePingEmoji != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.15f))
                .clickable(enabled = false) {},
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = when(activePingEmoji) {
                    "HEART" -> Icons.Rounded.Favorite
                    "STAR" -> Icons.Rounded.Star
                    "FACE" -> Icons.Rounded.Face
                    "THUMB" -> Icons.Rounded.ThumbUp
                    else -> Icons.Rounded.Favorite
                },
                contentDescription = null,
                tint = when(activePingEmoji) {
                    "HEART" -> Color(0xFFFF5252)
                    "STAR" -> Color(0xFFFFD700)
                    "FACE" -> Color(0xFF81C784)
                    "THUMB" -> Color(0xFF64B5F6)
                    else -> Color.White
                },
                modifier = Modifier
                    .size(72.dp)
                    .graphicsLayer(
                        scaleX = scale.value,
                        scaleY = scale.value,
                        rotationZ = shakeRotation.value
                    )
            )
        }
    }

    // Quiz Guessing Dialog
    selectedQuiz?.let { quiz ->
        QuizGuessDialog(
            drawing = quiz,
            onDismiss = { selectedQuiz = null },
            onGuessSubmit = { guess ->
                val cleanPrompt = quiz.prompt.replace("\\s".toRegex(), "")
                val cleanGuess = guess.replace("\\s".toRegex(), "")
                if (cleanPrompt.equals(cleanGuess, ignoreCase = true)) {
                    viewModel.markAsGuessed(quiz.id)
                    android.widget.Toast.makeText(context, "정답입니다! 🎉", android.widget.Toast.LENGTH_SHORT).show()
                    selectedQuiz = null
                } else {
                    viewModel.addFailedGuess(quiz.id, guess)
                    android.widget.Toast.makeText(context, "틀렸습니다! 다시 시도해보세요.", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    // My Quiz Stats Dialog
    selectedMyQuiz?.let { quiz ->
        QuizStatsDialog(
            drawing = quiz,
            onDismiss = { selectedMyQuiz = null }
        )
    }

    // Disconnect Confirmation Dialog
    if (showDisconnectDialog) {
        AlertDialog(
            onDismissRequest = { showDisconnectDialog = false },
            title = { Text("연결 끊기", fontWeight = FontWeight.Bold) },
            text = { Text("상대방과의 연결을 끊으시겠습니까?\n이 작업은 되돌릴 수 없으며, 모든 기록이 삭제됩니다.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDisconnectDialog = false
                        onDisconnectClick()
                    }
                ) {
                    Text("확인", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDisconnectDialog = false }) {
                    Text("취소")
                }
            }
        )
    }
}

@Composable
fun MissionBanner(missionText: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(12.dp, RoundedCornerShape(32.dp)),
        shape = RoundedCornerShape(32.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(LightPrimary, LightSecondary)
                    )
                )
                .padding(24.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "오늘의 그리기 미션",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.9f)
                )
                Text(
                    text = missionText,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    lineHeight = 28.sp
                )
            }
        }
    }
}

@Composable
fun DrawingsSection(
    myDrawing: Drawing?,
    partnerDrawing: Drawing?,
    onDrawClick: () -> Unit
) {
    val bothSubmitted = myDrawing != null && partnerDrawing != null

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .background(LightPrimary.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Icon(imageVector = Icons.Rounded.Brush, contentDescription = null, tint = LightPrimary, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "오늘 우리들의 일기",
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = LightPrimary
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // My Drawing Box
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(text = "나의 일기", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                if (myDrawing != null) {
                    StaticDrawingCanvas(
                        drawing = myDrawing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .shadow(8.dp, RoundedCornerShape(32.dp))
                            .clip(RoundedCornerShape(32.dp))
                            .background(Color.White)
                            .border(3.dp, Color(0xFFFDFBF7), RoundedCornerShape(32.dp))
                    )
                } else {
                    EmptyDrawingCard(
                        onClick = onDrawClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                    )
                }
            }

            // Partner Drawing Box
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(text = "상대방의 일기", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                if (partnerDrawing != null) {
                    if (bothSubmitted) {
                        AnimatedDrawingCanvas(
                            drawing = partnerDrawing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .shadow(8.dp, RoundedCornerShape(32.dp))
                                .clip(RoundedCornerShape(32.dp))
                                .background(Color.White)
                                .border(3.dp, Color(0xFFFDFBF7), RoundedCornerShape(32.dp))
                        )
                    } else {
                        // Blind canvas since user themselves didn't draw yet
                        BlindDrawingCard(
                            reasonText = "내 그림을 제출하면\n상대방 그림이 공개됩니다!",
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                        )
                    }
                } else {
                    BlindDrawingCard(
                        reasonText = "상대방이 아직\n그림을 그리는 중입니다.",
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyDrawingCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .shadow(4.dp, RoundedCornerShape(32.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFBEA)) // Cute pastel yellow
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Brush,
                contentDescription = "그리기",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "그림 그리기",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun BlindDrawingCard(
    reasonText: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .shadow(4.dp, RoundedCornerShape(32.dp))
            .blur(if (reasonText.contains("공개")) 8.dp else 0.dp),
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF4F6F9)) // Soft gray-blue
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = "잠김",
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = reasonText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                textAlign = TextAlign.Center,
                lineHeight = 15.sp
            )
        }
    }
}

@Composable
fun StaticDrawingCanvas(
    drawing: Drawing,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition()
    val wigglePhase by infiniteTransition.animateValue(
        initialValue = 0,
        targetValue = 4,
        typeConverter = Int.VectorConverter,
        animationSpec = infiniteRepeatable(
            animation = tween(400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    Canvas(modifier = modifier) {
        drawing.strokes.forEach { stroke ->
            val path = createBezierPath(stroke.points, size)
            drawPath(
                path = path,
                color = Color(stroke.color),
                style = DrawScopeStroke(
                    width = stroke.width,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = android.graphics.DiscretePathEffect(
                        20f + wigglePhase,
                        3f + (wigglePhase * 0.5f)
                    ).toComposePathEffect()
                )
            )
        }
    }
}

@Composable
fun AnimatedDrawingCanvas(
    drawing: Drawing,
    modifier: Modifier = Modifier
) {
    val animatedStrokes = remember { mutableStateListOf<Stroke>() }
    var triggerReplay by remember { mutableStateOf(0) }
    
    val infiniteTransition = rememberInfiniteTransition()
    val wigglePhase by infiniteTransition.animateValue(
        initialValue = 0,
        targetValue = 4,
        typeConverter = Int.VectorConverter,
        animationSpec = infiniteRepeatable(
            animation = tween(400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    LaunchedEffect(drawing, triggerReplay) {
        animatedStrokes.clear()
        drawing.strokes.forEach { stroke ->
            val animatedPoints = mutableStateListOf<com.drawingmate.domain.model.Point>()
            val newStroke = stroke.copy(points = animatedPoints)
            animatedStrokes.add(newStroke)
            
            stroke.points.forEach { point ->
                animatedPoints.add(point)
                delay(10L) // Delay between points
            }
        }
    }

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            animatedStrokes.forEach { stroke ->
                val path = createBezierPath(stroke.points, size)
                drawPath(
                    path = path,
                    color = Color(stroke.color),
                    style = DrawScopeStroke(
                        width = stroke.width,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = android.graphics.DiscretePathEffect(
                            20f + wigglePhase,
                            3f + (wigglePhase * 0.5f)
                        ).toComposePathEffect()
                    )
                )
            }
        }
        
        // Replay button overlay
        IconButton(
            onClick = { triggerReplay++ },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(4.dp)
                .size(32.dp)
                .background(Color.Black.copy(alpha = 0.5f), CircleShape)
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = "다시 재생",
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun PingSection(
    lastPingReceived: String?,
    isSending: Boolean,
    onSendPing: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(32.dp)),
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.Start)
                .background(Color(0xFFFFB236).copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Icon(imageVector = Icons.Rounded.Favorite, contentDescription = null, tint = Color(0xFFFFB236), modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "지금 내 마음 보내기",
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFFFB236) // Pastel Orange
            )
        }

            // Received ping notify
            AnimatedVisibility(
                visible = lastPingReceived != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                lastPingReceived?.let { emoji ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(LightPrimary.copy(alpha = 0.12f))
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "상대방이 나에게 마음을 보냈어요!",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = LightPrimary
                        )
                    }
                }
            }

            val pingOptions = listOf(
                "HEART" to Icons.Rounded.Favorite,
                "STAR" to Icons.Rounded.Star,
                "FACE" to Icons.Rounded.Face,
                "THUMB" to Icons.Rounded.ThumbUp
            )
            val pingColors = mapOf(
                "HEART" to Color(0xFFFF5252),
                "STAR" to Color(0xFFFFD700),
                "FACE" to Color(0xFF81C784),
                "THUMB" to Color(0xFF64B5F6)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                pingOptions.forEach { (pingId, icon) ->
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .shadow(2.dp, CircleShape)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.background)
                            .clickable(enabled = !isSending) { onSendPing(pingId) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = icon, contentDescription = null, tint = pingColors[pingId]!!, modifier = Modifier.size(32.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun QuizzesSection(
    quizzes: List<Drawing>,
    currentUserId: String,
    onCreateQuizClick: () -> Unit,
    onQuizClick: (Drawing) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(LightSecondary.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Icon(imageVector = Icons.Rounded.Star, contentDescription = null, tint = LightSecondary, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "오늘의 그림 퀴즈 (${quizzes.size}/10)",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = LightSecondary
                )
            }
            
            if (quizzes.size < 10) {
                IconButton(onClick = onCreateQuizClick, modifier = Modifier.size(36.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape)) {
                    Icon(imageVector = Icons.Rounded.Add, contentDescription = "퀴즈 추가", tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }

        if (quizzes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "아직 등록된 퀴즈가 없습니다.\n첫 번째 퀴즈를 내보세요!", textAlign = TextAlign.Center, color = Color.Gray, fontSize = 14.sp)
            }
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) {
                items(quizzes) { quiz ->
                    val isMine = quiz.userId == currentUserId
                    val isGuessed = quiz.isGuessed

                    Card(
                        modifier = Modifier
                            .width(140.dp)
                            .height(160.dp)
                            .shadow(6.dp, RoundedCornerShape(32.dp))
                            .clickable(enabled = (!isMine && !isGuessed) || isMine) { onQuizClick(quiz) },
                        shape = RoundedCornerShape(32.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isGuessed) LightPrimary.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            if (isMine) {
                                Text("내가 낸 퀴즈", fontSize = 12.sp, color = Color.Gray, fontWeight = FontWeight.Medium)
                                Spacer(modifier = Modifier.height(8.dp))
                                StaticDrawingCanvas(
                                    drawing = quiz,
                                    modifier = Modifier.size(70.dp).background(Color.White, RoundedCornerShape(8.dp)).border(1.dp, Color(0xFFEEEEEE), RoundedCornerShape(8.dp))
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(quiz.prompt, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            } else {
                                Text("파트너 퀴즈", fontSize = 12.sp, color = Color.Gray, fontWeight = FontWeight.Medium)
                                Spacer(modifier = Modifier.height(8.dp))
                                if (isGuessed) {
                                    StaticDrawingCanvas(
                                        drawing = quiz,
                                        modifier = Modifier.size(70.dp).background(Color.White, RoundedCornerShape(8.dp)).border(1.dp, Color(0xFFEEEEEE), RoundedCornerShape(8.dp))
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(quiz.prompt, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = LightPrimary)
                                } else {
                                    Box(
                                        modifier = Modifier.size(70.dp).background(Color(0xFFF5F5F5), RoundedCornerShape(16.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(imageVector = Icons.Rounded.Lock, contentDescription = "잠금", tint = Color.LightGray)
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("맞춰보세요!", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuizGuessDialog(
    drawing: Drawing,
    onDismiss: () -> Unit,
    onGuessSubmit: (String) -> Unit
) {
    var guessText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "퀴즈 맞추기", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                AnimatedDrawingCanvas(
                    drawing = drawing,
                    modifier = Modifier
                        .size(200.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFEBEBEB), RoundedCornerShape(12.dp))
                )

                val hintText = if (drawing.failedGuesses.size >= 5) {
                    val chosung = com.drawingmate.util.ChosungUtil.getChosungHint(drawing.prompt)
                    "강력 힌트: $chosung"
                } else {
                    "제시어 힌트: _ _ _ (${drawing.prompt.length}글자)"
                }

                Text(
                    text = hintText,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 14.sp
                )

                if (drawing.failedGuesses.isNotEmpty()) {
                    Text(
                        text = "이전 오답: ${drawing.failedGuesses.takeLast(5).joinToString(", ")}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                
                OutlinedTextField(
                    value = guessText,
                    onValueChange = { guessText = it },
                    placeholder = { Text("정답 입력") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            Button(onClick = { if (guessText.isNotBlank()) onGuessSubmit(guessText) }) {
                Text("정답 확인")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("취소")
            }
        }
    )
}

@Composable
fun QuizStatsDialog(
    drawing: Drawing,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "상대방의 퀴즈 기록", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                AnimatedDrawingCanvas(
                    drawing = drawing,
                    modifier = Modifier
                        .size(150.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFEBEBEB), RoundedCornerShape(12.dp))
                )

                Text(
                    text = "정답: ${drawing.prompt}",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 16.sp
                )

                if (drawing.isGuessed) {
                    Text(
                        text = "🎉 ${drawing.failedGuesses.size + 1}번 만에 맞췄어요!",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Text(
                        text = "⏳ 아직 맞추는 중이에요. (현재 ${drawing.failedGuesses.size}번 틀림)",
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                }

                if (drawing.failedGuesses.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFFFF0F0), RoundedCornerShape(8.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "제출한 바보 같은 오답들 🤭",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        drawing.failedGuesses.takeLast(5).forEachIndexed { index, wrongGuess ->
                            Text(
                                text = "${index + 1}. $wrongGuess",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("확인")
            }
        }
    )
}
