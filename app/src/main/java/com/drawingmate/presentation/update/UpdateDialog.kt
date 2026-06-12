package com.drawingmate.presentation.update

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.drawingmate.presentation.ui.theme.LightPrimary
import com.drawingmate.util.AppVersionInfo
import com.drawingmate.util.UpdateState

@Composable
fun UpdateDialog(
    updateState: UpdateState,
    onDownloadClick: (String) -> Unit,
    onInstallClick: (android.net.Uri) -> Unit,
    onDismiss: () -> Unit
) {
    if (updateState is UpdateState.Idle || updateState is UpdateState.Checking) return

    val info = (updateState as? UpdateState.Available)?.info
    val isForce = info?.forceUpdate ?: false

    Dialog(
        onDismissRequest = { if (!isForce) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = !isForce,
            dismissOnClickOutside = !isForce
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, RoundedCornerShape(32.dp)),
            shape = RoundedCornerShape(32.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val titleText = if (updateState is UpdateState.Error) "업데이트 오류" else "새로운 버전이 나왔어요!"
                val iconTint = if (updateState is UpdateState.Error) MaterialTheme.colorScheme.error else LightPrimary

                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(iconTint.copy(alpha = 0.2f), RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (updateState is UpdateState.Error) Icons.Rounded.Error else Icons.Rounded.SystemUpdate,
                        contentDescription = "아이콘",
                        tint = iconTint,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Text(
                    text = titleText,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                when (updateState) {
                    is UpdateState.Available -> {
                        Text(
                            text = "버전 ${updateState.info.versionName}\n${updateState.info.releaseNotes}",
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (!isForce) {
                                TextButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("나중에", color = Color.Gray)
                                }
                            }
                            Button(
                                onClick = { onDownloadClick(updateState.info.downloadUrl) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = LightPrimary)
                            ) {
                                Text("업데이트")
                            }
                        }
                    }
                    is UpdateState.Downloading -> {
                        Text(
                            text = "업데이트 파일을 다운로드 중입니다...\n잠시만 기다려 주세요.",
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = LightPrimary,
                            trackColor = LightPrimary.copy(alpha = 0.2f)
                        )
                    }
                    is UpdateState.ReadyToInstall -> {
                        Text(
                            text = "다운로드가 완료되었습니다!\n이제 설치를 진행해 주세요.",
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                        Button(
                            onClick = { onInstallClick(updateState.fileUri) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = LightPrimary)
                        ) {
                            Text("설치하기")
                        }
                    }
                    is UpdateState.Error -> {
                        Text(
                            text = updateState.message,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.error
                        )
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("닫기")
                        }
                    }
                    else -> {}
                }
            }
        }
    }
}
