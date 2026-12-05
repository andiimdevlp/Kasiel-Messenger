package com.kasiel.messenger.feature.contacts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kasiel.messenger.core.data.model.User
import com.kasiel.messenger.core.designsystem.component.KasielAvatar
import com.kasiel.messenger.core.designsystem.component.StatusBarIcons
import com.kasiel.messenger.core.designsystem.theme.KasielTheme
import com.kasiel.messenger.core.designsystem.theme.kasielElevation
import kotlin.math.abs

@Composable
fun ContactsRoute(
    onOpenChat: (id: String, name: String) -> Unit,
    viewModel: ContactsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ContactsScreen(
        state = state,
        onRetry = viewModel::load,
        onOpenChat = onOpenChat,
    )
}

@Composable
private fun ContactsScreen(
    state: ContactsUiState,
    onRetry: () -> Unit,
    onOpenChat: (String, String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val extras = KasielTheme.extra
    StatusBarIcons(background = extras.heroStart)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .background(
                        Brush.linearGradient(listOf(extras.heroStart, extras.heroEnd)),
                    ),
            )
            Column(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(start = 24.dp, top = 20.dp),
            ) {
                Text(
                    text = "Contatos",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (state.loading && state.contacts.isEmpty()) {
                        "Carregando..."
                    } else {
                        val online = state.contacts.count { it.online }
                        "${state.contacts.size} pessoas · $online online"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.92f),
                )
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .heightIn(max = 480.dp)
                .padding(horizontal = 18.dp, vertical = 12.dp),
            shape = MaterialTheme.shapes.large,
            color = colors.surface,
            shadowElevation = kasielElevation(),
        ) {
            when {
                state.loading && state.contacts.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = colors.primary)
                    }
                }

                state.error != null && state.contacts.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = state.error,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = onRetry) {
                            Text("Tentar novamente")
                        }
                    }
                }

                state.contacts.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Nenhum contato por aqui ainda.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }

                else -> {
                    LazyColumn(contentPadding = PaddingValues(vertical = 4.dp)) {
                        items(state.contacts, key = { it.id }) { contact ->
                            ContactRow(
                                contact = contact,
                                onClick = { onOpenChat(contact.id, contact.name) },
                            )
                            if (contact != state.contacts.last()) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 78.dp, end = 16.dp),
                                    color = colors.outlineVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactRow(
    contact: User,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val extras = KasielTheme.extra
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KasielAvatar(
            letter = contact.initial,
            color = colorFor(contact),
            online = contact.online,
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = contact.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (contact.online) "online" else "visto recentemente",
                style = MaterialTheme.typography.bodySmall,
                color = if (contact.online) extras.online else colors.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

private val fallbackColors = listOf(
    Color(0xFFFF9F6B),
    Color(0xFF5AA9FF),
    Color(0xFF9B7BFF),
    Color(0xFF4CC9A6),
    Color(0xFFE879A4),
)

private fun colorFor(user: User): Color {
    val fallback = fallbackColors[abs(user.id.hashCode()) % fallbackColors.size]
    val hex = user.colorHex ?: return fallback
    return runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)
}
