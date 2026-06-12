package com.drawingmate.presentation.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.ArrowForwardIos
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.border
import com.drawingmate.domain.model.Couple
import com.drawingmate.domain.model.DrawingSummary
import com.drawingmate.domain.model.User
import com.drawingmate.presentation.ui.theme.LightPrimary
import com.drawingmate.presentation.ui.theme.LightSecondary
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel,
    user: User,
    couple: Couple,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(user, couple) {
        viewModel.initialize(user, couple)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("달력", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(imageVector = Icons.Rounded.ArrowBack, contentDescription = "뒤로 가기")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            modifier = modifier
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                // Month Controller
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(onClick = { viewModel.previousMonth() }) {
                        Icon(imageVector = Icons.Rounded.ArrowBackIosNew, contentDescription = "이전 달", tint = MaterialTheme.colorScheme.primary)
                    }
                    Text(
                        text = uiState.displayMonthName,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                    IconButton(onClick = { viewModel.nextMonth() }) {
                        Icon(imageVector = Icons.Rounded.ArrowForwardIos, contentDescription = "다음 달", tint = MaterialTheme.colorScheme.primary)
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Calendar Grid
                CalendarGrid(
                    yearMonth = uiState.currentYearMonth,
                    summaries = uiState.summaries,
                    onDateClick = { viewModel.selectDate(it) }
                )
            }
        }
    }

    // Bottom Sheet for selected date
    if (uiState.selectedDate != null) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.clearSelectedDate() },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            DailyDrawingsBottomSheet(
                date = uiState.selectedDate!!,
                drawings = uiState.selectedDateDrawings,
                currentUserId = user.uid
            )
        }
    }
}

@Composable
fun CalendarGrid(
    yearMonth: String,
    summaries: List<DrawingSummary>,
    onDateClick: (String) -> Unit
) {
    if (yearMonth.length != 6) return

    val year = yearMonth.substring(0, 4).toInt()
    val month = yearMonth.substring(4, 6).toInt() - 1 // Calendar is 0-indexed

    val calendar = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month)
        set(Calendar.DAY_OF_MONTH, 1)
    }

    val daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK) - 1 // 0 = Sunday

    val days = listOf("일", "월", "화", "수", "목", "금", "토")

    Column {
        // Days of week header
        Row(modifier = Modifier.fillMaxWidth()) {
            days.forEach { day ->
                Text(
                    text = day,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold,
                    color = if (day == "일") Color.Red.copy(alpha = 0.6f) else if (day == "토") Color.Blue.copy(alpha = 0.6f) else Color.Gray,
                    fontSize = 14.sp
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        // Grid
        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            modifier = Modifier.fillMaxWidth()
        ) {
            // Empty cells before first day
            items(firstDayOfWeek) {
                Box(modifier = Modifier.aspectRatio(0.8f))
            }

            // Days
            items(daysInMonth) { index ->
                val day = index + 1
                val dateStr = String.format("%04d%02d%02d", year, month + 1, day)
                val summary = summaries.find { it.date == dateStr }

                CalendarCell(
                    day = day,
                    summary = summary,
                    onClick = { onDateClick(dateStr) }
                )
            }
        }
    }
}

@Composable
fun CalendarCell(
    day: Int,
    summary: DrawingSummary?,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .aspectRatio(0.8f)
            .padding(2.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(4.dp)
    ) {
        Text(
            text = day.toString(),
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium
        )
        
        Spacer(modifier = Modifier.weight(1f))

        if (summary != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                if (summary.hasMyMission && summary.hasPartnerMission) {
                    Text("💖", fontSize = 12.sp)
                } else if (summary.hasMyMission || summary.hasPartnerMission) {
                    Text("✏️", fontSize = 12.sp)
                }
                
                if (summary.quizCount > 0) {
                    Text("❓", fontSize = 12.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyDrawingsBottomSheet(
    date: String,
    drawings: List<com.drawingmate.domain.model.Drawing>,
    currentUserId: String
) {
    val displayDate = "${date.substring(0, 4)}년 ${date.substring(4, 6)}월 ${date.substring(6, 8)}일"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = displayDate,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(24.dp))

        if (drawings.isEmpty()) {
            Text(
                text = "이날은 등록된 그림이 없어요 😢",
                color = Color.Gray,
                modifier = Modifier.padding(vertical = 32.dp)
            )
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(drawings) { drawing ->
                    val isMine = drawing.userId == currentUserId
                    val title = if (drawing.isQuiz) {
                        if (isMine) "내가 낸 퀴즈" else "파트너의 퀴즈"
                    } else {
                        if (isMine) "내 그림" else "파트너 그림"
                    }

                    Card(
                        modifier = Modifier
                            .width(160.dp)
                            .height(200.dp),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(title, fontSize = 12.sp, color = Color.Gray, fontWeight = FontWeight.Medium)
                            Spacer(modifier = Modifier.height(8.dp))
                            com.drawingmate.presentation.main.StaticDrawingCanvas(
                                drawing = drawing,
                                modifier = Modifier
                                    .size(100.dp)
                                    .background(Color.White, RoundedCornerShape(12.dp))
                                    .border(1.dp, Color(0xFFEEEEEE), RoundedCornerShape(12.dp))
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                drawing.prompt,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(32.dp))
    }
}
