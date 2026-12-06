package com.kasiel.messenger.feature.contacts

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kasiel.messenger.core.data.contacts.DeviceContact
import com.kasiel.messenger.core.data.model.User
import com.kasiel.messenger.core.designsystem.component.KasielAvatar
import com.kasiel.messenger.core.designsystem.component.StatusBarIcons
import com.kasiel.messenger.core.designsystem.theme.KasielTheme
import com.kasiel.messenger.core.designsystem.theme.kasielElevation
import kotlin.math.abs

@Composable
fun ContactsRoute(
    onOpenChat: (id: String) -> Unit,
    viewModel: ContactsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showDeviceContacts by remember { mutableStateOf(false) }

    val contactsPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.loadDeviceContacts()
            showDeviceContacts = true
        }
    }

    ContactsScreen(
        state = state,
        onRetry = viewModel::load,
        onOpenChat = onOpenChat,
        onInviteContacts = {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_CONTACTS,
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                viewModel.loadDeviceContacts()
                showDeviceContacts = true
            } else {
                contactsPermission.launch(Manifest.permission.READ_CONTACTS)
            }
        },
    )

    if (showDeviceContacts) {
        DeviceContactsDialog(
            state = state,
            onDismiss = {
                showDeviceContacts = false
                viewModel.clearDeviceContacts()
            },
            onInvite = { contact -> shareInvite(context, contact) },
        )
    }
}

@Composable
private fun ContactsScreen(
    state: ContactsUiState,
    onRetry: () -> Unit,
    onOpenChat: (String) -> Unit,
    onInviteContacts: () -> Unit,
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
                .padding(horizontal = 18.dp, vertical = 4.dp),
            shape = MaterialTheme.shapes.large,
            color = colors.surface,
            shadowElevation = kasielElevation(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onInviteContacts)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = null,
                    tint = colors.primary,
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Convidar para o Kasiel",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurface,
                    )
                    Text(
                        text = "Use os contatos do celular",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                Text(
                    text = "Convidar",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primary,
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
                                onClick = { onOpenChat(contact.id) },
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

@Composable
private fun DeviceContactsDialog(
    state: ContactsUiState,
    onDismiss: () -> Unit,
    onInvite: (DeviceContact) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = colors.surface,
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Contatos do celular",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${state.deviceContacts.size} contato(s)",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))

                when {
                    state.deviceLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = colors.primary)
                        }
                    }

                    state.deviceError != null -> {
                        Text(
                            text = state.deviceError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 16.dp),
                        )
                    }

                    state.deviceContacts.isEmpty() -> {
                        Text(
                            text = "Nenhum contato encontrado no celular.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 16.dp),
                        )
                    }

                    else -> {
                        LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                            items(state.deviceContacts, key = { it.id }) { contact ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = contact.name,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = colors.onSurface,
                                        )
                                        Text(
                                            text = contact.phone,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant,
                                        )
                                    }
                                    TextButton(onClick = { onInvite(contact) }) {
                                        Text("Convidar")
                                    }
                                }
                                HorizontalDivider(color = colors.outlineVariant)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Fechar")
                    }
                }
            }
        }
    }
}

private fun shareInvite(context: Context, contact: DeviceContact) {
    val text = "Estou no Kasiel Messenger! Baixe em https://kasiel.app e me chame: ${contact.phone}"
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Convidar ${contact.name}"))
}
