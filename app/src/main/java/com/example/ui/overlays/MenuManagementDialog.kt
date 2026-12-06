package com.example.ui.overlays

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ConsoleMenu
import com.example.ui.components.consoleTouchSheen
import com.example.ui.components.rememberConsoleFocusInteraction
import com.example.ui.theme.ConsoleError
import com.example.ui.theme.ConsoleIceCyan
import com.example.ui.theme.ConsoleObsidian
import com.example.ui.theme.ConsoleSurfaceElevated
import com.example.ui.theme.ConsoleTextPrimary
import com.example.ui.theme.ConsoleTextSecondary

@Composable
fun AddManualMenuDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    var title by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .imePadding()
            .padding(24.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xF5151820),
                            Color(0xF80B0C10)
                        )
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(24.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.add_manual_menu),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = ConsoleTextPrimary
            )
            Text(
                text = "Buat tab menu baru di bagian atas (misalnya: Game, Media, Kerja).",
                style = MaterialTheme.typography.bodyMedium,
                color = ConsoleTextSecondary
            )
            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 20) title = it },
                placeholder = { Text("Nama menu…", color = ConsoleTextSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ConsoleIceCyan,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.24f),
                    focusedTextColor = ConsoleTextPrimary,
                    unfocusedTextColor = ConsoleTextPrimary,
                    focusedContainerColor = ConsoleSurfaceElevated.copy(alpha = 0.72f),
                    unfocusedContainerColor = ConsoleSurfaceElevated.copy(alpha = 0.56f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("manual_menu_name_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val (cancelSource, _) = rememberConsoleFocusInteraction()
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
                        .consoleTouchSheen(cancelSource)
                        .clickable(
                            interactionSource = cancelSource,
                            indication = LocalIndication.current,
                            onClick = onDismiss
                        )
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Batal",
                        style = MaterialTheme.typography.labelLarge,
                        color = ConsoleTextSecondary
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                val isEnabled = title.isNotBlank()
                val (confirmSource, _) = rememberConsoleFocusInteraction()
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (isEnabled) ConsoleTextPrimary
                            else Color.White.copy(alpha = 0.18f)
                        )
                        .consoleTouchSheen(confirmSource, enabled = isEnabled)
                        .clickable(
                            interactionSource = confirmSource,
                            indication = LocalIndication.current,
                            enabled = isEnabled
                        ) {
                            onConfirm(title.trim())
                            onDismiss()
                        }
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                        .testTag("confirm_add_menu_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Tambah",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (isEnabled) ConsoleObsidian else ConsoleTextSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun EditManualMenuDialog(
    menu: ConsoleMenu,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    var title by remember(menu.id) { mutableStateOf(menu.title) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .imePadding()
            .padding(24.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xF5151820),
                            Color(0xF80B0C10)
                        )
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(24.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Kelola Menu",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = ConsoleTextPrimary
            )
            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 20) title = it },
                label = { Text("Nama Menu", color = ConsoleTextSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ConsoleIceCyan,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.24f),
                    focusedTextColor = ConsoleTextPrimary,
                    unfocusedTextColor = ConsoleTextPrimary,
                    focusedContainerColor = ConsoleSurfaceElevated.copy(alpha = 0.72f),
                    unfocusedContainerColor = ConsoleSurfaceElevated.copy(alpha = 0.56f)
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val (deleteSource, _) = rememberConsoleFocusInteraction()
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .background(ConsoleError.copy(alpha = 0.16f))
                        .border(1.dp, ConsoleError.copy(alpha = 0.36f), RoundedCornerShape(50))
                        .consoleTouchSheen(deleteSource)
                        .clickable(
                            interactionSource = deleteSource,
                            indication = LocalIndication.current
                        ) {
                            onDelete()
                            onDismiss()
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Hapus",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = ConsoleError
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val (cancelSource, _) = rememberConsoleFocusInteraction()
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
                            .consoleTouchSheen(cancelSource)
                            .clickable(
                                interactionSource = cancelSource,
                                indication = LocalIndication.current,
                                onClick = onDismiss
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Batal",
                            style = MaterialTheme.typography.labelLarge,
                            color = ConsoleTextSecondary
                        )
                    }

                    val isEnabled = title.isNotBlank()
                    val (saveSource, _) = rememberConsoleFocusInteraction()
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (isEnabled) ConsoleTextPrimary
                                else Color.White.copy(alpha = 0.18f)
                            )
                            .consoleTouchSheen(saveSource, enabled = isEnabled)
                            .clickable(
                                interactionSource = saveSource,
                                indication = LocalIndication.current,
                                enabled = isEnabled
                            ) {
                                onRename(title.trim())
                                onDismiss()
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Simpan",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (isEnabled) ConsoleObsidian else ConsoleTextSecondary
                        )
                    }
                }
            }
        }
    }
}
