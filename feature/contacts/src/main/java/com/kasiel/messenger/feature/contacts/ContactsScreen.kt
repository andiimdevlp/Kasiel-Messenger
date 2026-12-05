package com.kasiel.messenger.feature.contacts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kasiel.messenger.core.designsystem.component.KasielAvatar
import com.kasiel.messenger.core.designsystem.component.StatusBarIcons
import com.kasiel.messenger.core.designsystem.theme.KasielTheme
import com.kasiel.messenger.core.designsystem.theme.kasielElevation

private data class Contact(
    val id: String,
    val name: String,
    val status: String,
    val color: Color,
    val online: Boolean,
)

@Composable
fun ContactsRoute(onOpenChat: (id: String, name: String) -> Unit) {
    val contacts = listOf(
        Contact("ana", "Ana Lima", "online", Color(0xFFFF9F6B), true),
        Contact("pedro", "Pedro Costa", "visto há 2 h", Color(0xFF5AA9FF), false),
        Contact("marina", "Marina", "online", Color(0xFF4CC9A6), true),
        Contact("joao", "João Souza", "visto ontem", Color(0xFFE879A4), false),
        Contact("carla", "Carla Mendes", "vista há 3 dias", Color(0xFF9B7BFF), false),
        Contact("equipe", "Equipe Projeto", "8 membros", Color(0xFF6D8BFF), false),
    )
    ContactsScreen(contacts = contacts, onOpenChat = onOpenChat)
}

@Composable
private fun ContactsScreen(
    contacts: List<Contact>,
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
                    text = "12 pessoas · 4 online",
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
            LazyColumn(contentPadding = PaddingValues(vertical = 4.dp)) {
                items(contacts, key = { it.id }) { contact ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(72.dp)
                            .clickable { onOpenChat(contact.id, contact.name) }
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        KasielAvatar(
                            letter = contact.name,
                            color = contact.color,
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
                                text = contact.status,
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
                    if (contact != contacts.last()) {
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
