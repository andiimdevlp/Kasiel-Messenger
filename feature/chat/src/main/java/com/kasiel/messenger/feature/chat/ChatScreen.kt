package com.kasiel.messenger.feature.chat

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.kasiel.messenger.feature.chat.R
import com.kasiel.messenger.core.data.model.Attachment
import com.kasiel.messenger.core.data.model.Message
import com.kasiel.messenger.core.data.model.MessageStatus
import com.kasiel.messenger.core.data.model.Poll
import com.kasiel.messenger.core.designsystem.component.KasielAvatar
import com.kasiel.messenger.core.designsystem.component.StatusBarIcons
import com.kasiel.messenger.core.designsystem.theme.kasielElevation
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs

@Composable
fun ChatRoute(
    onBack: () -> Unit,
    viewModel: ChatViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ChatScreen(
        state = state,
        onBack = onBack,
        onSend = viewModel::send,
        onRetry = viewModel::retry,
        onPickImage = viewModel::sendImage,
        onPickFile = viewModel::sendFile,
        onCreatePoll = viewModel::sendPoll,
        onVote = viewModel::vote,
        onStartRecording = viewModel::startRecording,
        onStopRecording = viewModel::stopRecording,
        onToggleMute = viewModel::toggleMute,
    )
}

@Composable
private fun ChatScreen(
    state: ChatUiState,
    onBack: () -> Unit,
    onSend: (String) -> Unit,
    onRetry: (String) -> Unit,
    onPickImage: (Uri) -> Unit,
    onPickFile: (Uri) -> Unit,
    onCreatePoll: (String, List<String>) -> Unit,
    onVote: (String, String) -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onToggleMute: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var viewerUrl by remember { mutableStateOf<String?>(null) }
    var pollDialogOpen by remember { mutableStateOf(false) }
    StatusBarIcons(background = colors.background)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(56.dp)
                .background(colors.surface)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
            }
            KasielAvatar(
                letter = state.title,
                color = colorFor(state.conversationId),
                size = 36.dp,
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                Text(
                    text = if (state.isGroup) "grupo" else "conversa",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
            }
            IconButton(onClick = onToggleMute) {
                Icon(
                    imageVector = Icons.Filled.Notifications,
                    contentDescription = if (state.muted) {
                        "Ativar notificações da conversa"
                    } else {
                        "Silenciar conversa"
                    },
                    tint = if (state.muted) colors.onSurfaceVariant else colors.primary,
                )
            }
        }

        HorizontalDivider(color = colors.outlineVariant)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            when {
                state.loading && state.messages.isEmpty() -> {
                    CircularProgressIndicator(
                        color = colors.primary,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                state.messages.isEmpty() -> {
                    EmptyChat(
                        title = state.title,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                else -> {
                    val listState = rememberLazyListState()
                    LaunchedEffect(state.messages.size) {
                        if (state.messages.isNotEmpty()) {
                            listState.animateScrollToItem(state.messages.lastIndex)
                        }
                    }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(state.messages, key = { it.id }) { message ->
                            MessageBubble(
                                message = message,
                                onRetry = onRetry,
                                onImageClick = { viewerUrl = it },
                                onVote = onVote,
                            )
                        }
                    }
                }
            }
        }

        state.error?.let { error ->
            Text(
                text = error,
                style = MaterialTheme.typography.labelSmall,
                color = colors.error,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
        }

        Composer(
            uploading = state.uploading,
            uploadProgress = state.uploadProgress,
            onSend = onSend,
            onPickImage = onPickImage,
            onPickFile = onPickFile,
            onCreatePollClick = { pollDialogOpen = true },
            recording = state.recording,
            recordSeconds = state.recordSeconds,
            onStartRecording = onStartRecording,
            onStopRecording = onStopRecording,
        )
    }

    viewerUrl?.let { url ->
        Dialog(
            onDismissRequest = { viewerUrl = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .clickable { viewerUrl = null },
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = url,
                    contentDescription = "Imagem",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    if (pollDialogOpen) {
        PollDialog(
            onDismiss = { pollDialogOpen = false },
            onCreate = { question, options ->
                onCreatePoll(question, options)
                pollDialogOpen = false
            },
        )
    }
}

@Composable
private fun EmptyChat(title: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(colors.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.MailOutline,
                contentDescription = null,
                tint = colors.onPrimaryContainer,
                modifier = Modifier.size(36.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Nenhuma mensagem ainda",
            style = MaterialTheme.typography.titleMedium,
            color = colors.onSurface,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Envie a primeira mensagem para $title.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun MessageBubble(
    message: Message,
    onRetry: (String) -> Unit,
    onImageClick: (String) -> Unit,
    onVote: (String, String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val mine = message.isMine
    val senderName = message.senderName
    val attachment = message.attachment
    val bubbleShape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (mine) 18.dp else 4.dp,
        bottomEnd = if (mine) 4.dp else 18.dp,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
    ) {
        Surface(
            shape = bubbleShape,
            color = if (mine) colors.primary else colors.surface,
            shadowElevation = if (mine) 0.dp else kasielElevation(),
            modifier = Modifier.widthIn(max = 280.dp),
        ) {
            val imageOnly = attachment != null &&
                (message.type == "image" || attachment.mimeType?.startsWith("image/") == true)
            Column(
                modifier = Modifier.padding(
                    if (imageOnly) PaddingValues(4.dp) else PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                ),
            ) {
                if (!mine && senderName != null) {
                    Text(
                        text = senderName,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.primary,
                    )
                }
                message.poll?.let { poll ->
                    PollContent(
                        poll = poll,
                        mine = mine,
                        onVote = { optionId -> onVote(message.id, optionId) },
                    )
                    if (message.body.isNotBlank()) Spacer(Modifier.height(6.dp))
                }
                if (message.type == "audio" && attachment != null) {
                    AudioContent(attachment = attachment, mine = mine)
                } else {
                    attachment?.let { item ->
                        AttachmentContent(
                            attachment = item,
                            type = message.type,
                            mine = mine,
                            onImageClick = onImageClick,
                        )
                    }
                }
                if (attachment != null && message.body.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                }
                if (message.body.isNotBlank()) {
                    Text(
                        text = message.body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (mine) colors.onPrimary else colors.onSurface,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (mine) {
                        when (message.status) {
                            MessageStatus.SENDING -> {
                                Text(
                                    text = "enviando…",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onPrimary.copy(alpha = 0.7f),
                                )
                                Spacer(Modifier.width(6.dp))
                            }

                            MessageStatus.FAILED -> {
                                Text(
                                    text = "falhou · tentar",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.error,
                                    modifier = Modifier.clickable {
                                        message.clientMessageId?.let(onRetry)
                                    },
                                )
                                Spacer(Modifier.width(6.dp))
                            }

                            MessageStatus.SENT -> Unit
                        }
                    }
                    Text(
                        text = formatTime(message.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (mine) {
                            colors.onPrimary.copy(alpha = 0.75f)
                        } else {
                            colors.onSurfaceVariant
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun Composer(
    uploading: Boolean,
    uploadProgress: Int,
    onSend: (String) -> Unit,
    onPickImage: (Uri) -> Unit,
    onPickFile: (Uri) -> Unit,
    onCreatePollClick: () -> Unit,
    recording: Boolean,
    recordSeconds: Int,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    var draft by rememberSaveable { mutableStateOf("") }
    var menuOpen by remember { mutableStateOf(false) }

    val audioPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> if (granted) onStartRecording() }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri -> uri?.let(onPickImage) }

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(onPickFile) }

    fun submit() {
        val text = draft.trim()
        if (text.isNotEmpty()) {
            onSend(text)
            draft = ""
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        shape = CircleShape,
        color = colors.surface,
        shadowElevation = kasielElevation(),
    ) {
        Row(
            modifier = Modifier
                .height(52.dp)
                .padding(start = 4.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box {
                IconButton(onClick = { menuOpen = true }, enabled = !uploading) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Anexar",
                        tint = colors.primary,
                    )
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Foto") },
                        onClick = {
                            menuOpen = false
                            imagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Documento") },
                        onClick = {
                            menuOpen = false
                            filePicker.launch(arrayOf("*/*"))
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Enquete") },
                        onClick = {
                            menuOpen = false
                            onCreatePollClick()
                        },
                    )
                }
            }
            BasicTextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier.weight(1f),
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { submit() }),
                decorationBox = { innerTextField ->
                    if (draft.isEmpty()) {
                        Text(
                            text = "Mensagem",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    innerTextField()
                },
            )
            if (uploading) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                        color = colors.primary,
                    )
                    Text(
                        text = "$uploadProgress%",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            } else if (recording) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(colors.error),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${recordSeconds}s",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.error,
                    )
                    IconButton(onClick = onStopRecording) {
                        Icon(
                            painter = painterResource(R.drawable.ic_stop),
                            contentDescription = "Parar gravação",
                            tint = colors.error,
                        )
                    }
                }
            } else if (draft.isBlank()) {
                IconButton(onClick = {
                    if (ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO,
                        ) == PackageManager.PERMISSION_GRANTED
                    ) {
                        onStartRecording()
                    } else {
                        audioPermission.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_mic),
                        contentDescription = "Gravar áudio",
                        tint = colors.primary,
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.primary)
                        .clickable { submit() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Enviar",
                        tint = colors.onPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AudioContent(attachment: Attachment, mine: Boolean) {
    val colors = MaterialTheme.colorScheme
    var playing by remember { mutableStateOf(false) }
    val player = remember { MediaPlayer() }
    val url = attachment.url

    DisposableEffect(Unit) {
        onDispose {
            runCatching { player.release() }
        }
    }

    fun toggle() {
        if (url == null) return
        if (playing) {
            runCatching { player.pause() }
            playing = false
            return
        }
        runCatching {
            if (player.currentPosition == 0) {
                player.reset()
                player.setDataSource(url)
                player.setOnPreparedListener {
                    it.start()
                    playing = true
                }
                player.setOnCompletionListener { playing = false }
                player.prepareAsync()
            } else {
                player.start()
                playing = true
            }
        }.onFailure { playing = false }
    }

    val textColor = if (mine) colors.onPrimary else colors.onSurface
    val barColor = if (mine) colors.onPrimary.copy(alpha = 0.65f) else colors.primary.copy(alpha = 0.65f)
    val buttonColor = if (mine) colors.onPrimary else colors.primary
    val buttonIcon = if (mine) colors.primary else colors.onPrimary

    Row(
        modifier = Modifier
            .widthIn(max = 250.dp)
            .clickable { toggle() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(buttonColor),
            contentAlignment = Alignment.Center,
        ) {
            if (playing) {
                Icon(
                    painter = painterResource(R.drawable.ic_pause),
                    contentDescription = "Pausar áudio",
                    tint = buttonIcon,
                    modifier = Modifier.size(20.dp),
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Ouvir áudio",
                    tint = buttonIcon,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (playing) "Reproduzindo" else "Áudio",
                style = MaterialTheme.typography.labelMedium,
                color = textColor,
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                listOf(6, 12, 18, 10, 16, 8, 14, 20, 10, 16, 12, 8).forEach { height ->
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .height(height.dp)
                            .clip(RoundedCornerShape(1.dp))
                            .background(barColor),
                    )
                    Spacer(Modifier.width(2.dp))
                }
            }
        }
        Text(
            text = formatDuration(attachment.durationMs),
            style = MaterialTheme.typography.labelSmall,
            color = if (mine) colors.onPrimary.copy(alpha = 0.75f) else colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun AttachmentContent(
    attachment: Attachment,
    type: String,
    mine: Boolean,
    onImageClick: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val isImage = type == "image" || attachment.mimeType?.startsWith("image/") == true
    if (isImage && attachment.url != null) {
        AsyncImage(
            model = attachment.url,
            contentDescription = attachment.name ?: "Imagem",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(220.dp)
                .height(150.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surfaceVariant)
                .clickable { attachment.url?.let(onImageClick) },
        )
    } else {
        Row(
            modifier = Modifier.widthIn(max = 240.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.List,
                contentDescription = null,
                tint = if (mine) colors.onPrimary else colors.primary,
                modifier = Modifier.size(28.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = attachment.name ?: "Arquivo",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (mine) colors.onPrimary else colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = formatSize(attachment.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (mine) colors.onPrimary.copy(alpha = 0.75f) else colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PollContent(
    poll: Poll,
    mine: Boolean,
    onVote: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val textColor = if (mine) colors.onPrimary else colors.onSurface
    val base = if (mine) colors.onPrimary.copy(alpha = 0.12f) else colors.surfaceVariant
    val accent = if (mine) colors.onPrimary.copy(alpha = 0.28f) else colors.primary.copy(alpha = 0.22f)

    Column(modifier = Modifier.width(260.dp)) {
        Text(
            text = poll.question,
            style = MaterialTheme.typography.titleSmall,
            color = textColor,
        )
        Spacer(Modifier.height(10.dp))
        poll.options.forEach { option ->
            val fraction = if (poll.totalVotes == 0) {
                0f
            } else {
                option.votes.toFloat() / poll.totalVotes
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .semantics(mergeDescendants = true) {}
                    .background(base)
                    .clickable { onVote(option.id) },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .background(accent),
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = option.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = textColor,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = option.votes.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = textColor,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
        }
        Text(
            text = "${poll.totalVotes} voto(s) · toque para votar",
            style = MaterialTheme.typography.labelSmall,
            color = if (mine) colors.onPrimary.copy(alpha = 0.75f) else colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun PollDialog(
    onDismiss: () -> Unit,
    onCreate: (String, List<String>) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var question by rememberSaveable { mutableStateOf("") }
    var options by rememberSaveable { mutableStateOf(listOf("", "")) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = colors.surface,
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Nova enquete",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onSurface,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    label = { Text("Pergunta") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                options.forEachIndexed { index, value ->
                    OutlinedTextField(
                        value = value,
                        onValueChange = { newValue ->
                            options = options.toMutableList().also { it[index] = newValue }
                        },
                        label = { Text("Opção ${index + 1}") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = { if (options.size < 4) options = options + "" },
                        enabled = options.size < 4,
                    ) {
                        Text("Adicionar opção")
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) {
                        Text("Cancelar")
                    }
                    TextButton(
                        onClick = {
                            onCreate(
                                question,
                                options.filter { it.isNotBlank() },
                            )
                        },
                        enabled = question.isNotBlank() && options.count { it.isNotBlank() } >= 2,
                    ) {
                        Text("Criar")
                    }
                }
            }
        }
    }
}

private val timeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())

private fun formatDuration(ms: Long): String {
    if (ms <= 0) return "--:--"
    val totalSeconds = ms / 1000
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}

private fun formatSize(bytes: Long): String = when {
    bytes >= 1_048_576 -> "%.1f MB".format(bytes / 1_048_576.0)
    bytes >= 1024 -> "%.1f KB".format(bytes / 1024.0)
    else -> "$bytes B"
}

private fun formatTime(epochMillis: Long): String {
    if (epochMillis <= 0) return ""
    return runCatching { timeFormatter.format(Instant.ofEpochMilli(epochMillis)) }.getOrDefault("")
}

private val avatarColors = listOf(
    Color(0xFFFF9F6B),
    Color(0xFF5AA9FF),
    Color(0xFF9B7BFF),
    Color(0xFF4CC9A6),
    Color(0xFFE879A4),
)

private fun colorFor(name: String): Color =
    avatarColors[abs(name.hashCode()) % avatarColors.size]
