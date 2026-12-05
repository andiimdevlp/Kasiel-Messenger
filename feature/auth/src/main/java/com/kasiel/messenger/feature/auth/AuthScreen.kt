package com.kasiel.messenger.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kasiel.messenger.core.designsystem.component.StatusBarIcons

@Composable
fun AuthRoute(viewModel: AuthViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.reset() }
    AuthScreen(
        state = state,
        onPhoneChange = viewModel::onPhoneChange,
        onCodeChange = viewModel::onCodeChange,
        onRequestCode = viewModel::requestCode,
        onVerifyCode = viewModel::verifyCode,
        onResendCode = viewModel::resendCode,
        onChangePhone = viewModel::changePhone,
    )
}

@Composable
private fun AuthScreen(
    state: AuthUiState,
    onPhoneChange: (String) -> Unit,
    onCodeChange: (String) -> Unit,
    onRequestCode: () -> Unit,
    onVerifyCode: () -> Unit,
    onResendCode: () -> Unit,
    onChangePhone: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    StatusBarIcons(background = colors.background)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(40.dp))

        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(colors.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.MailOutline,
                contentDescription = null,
                tint = colors.onPrimaryContainer,
                modifier = Modifier.size(28.dp),
            )
        }

        Spacer(Modifier.height(20.dp))
        Text(
            text = "Kasiel Messenger",
            style = MaterialTheme.typography.labelLarge,
            color = colors.primary,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(4.dp))

        if (state.step == AuthStep.Phone) {
            PhoneStep(
                state = state,
                onPhoneChange = onPhoneChange,
                onRequestCode = onRequestCode,
            )
        } else {
            CodeStep(
                state = state,
                onCodeChange = onCodeChange,
                onVerifyCode = onVerifyCode,
                onResendCode = onResendCode,
                onChangePhone = onChangePhone,
            )
        }

        Spacer(Modifier.height(32.dp))
        Text(
            text = "Ao continuar você aceita os Termos e a Política de Privacidade.",
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PhoneStep(
    state: AuthUiState,
    onPhoneChange: (String) -> Unit,
    onRequestCode: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = "Bem-vindo",
        style = MaterialTheme.typography.headlineSmall,
        color = colors.onSurface,
    )
    Spacer(Modifier.height(4.dp))
    Text(
        text = "Digite seu número para continuar.",
        style = MaterialTheme.typography.bodyMedium,
        color = colors.onSurfaceVariant,
    )

    Spacer(Modifier.height(28.dp))
    Text(
        text = "Número de telefone",
        style = MaterialTheme.typography.labelMedium,
        color = colors.onSurface,
        fontWeight = FontWeight.Bold,
    )
    Spacer(Modifier.height(8.dp))
    OutlinedTextField(
        value = state.phone,
        onValueChange = onPhoneChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        placeholder = { Text("+55 11 98765-4321") },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Phone,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onRequestCode() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.primary,
            unfocusedBorderColor = colors.outline,
        ),
    )

    ErrorMessage(state.error)

    Spacer(Modifier.height(16.dp))
    Button(
        onClick = onRequestCode,
        enabled = !state.loading,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(26.dp),
    ) {
        if (state.loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = colors.onPrimary,
            )
        } else {
            Text("Continuar", fontWeight = FontWeight.Bold)
        }
    }

    Spacer(Modifier.height(16.dp))
    DevHint("Ambiente de desenvolvimento · use o código 428310.")
}

@Composable
private fun CodeStep(
    state: AuthUiState,
    onCodeChange: (String) -> Unit,
    onVerifyCode: () -> Unit,
    onResendCode: () -> Unit,
    onChangePhone: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = "Verifique seu número",
        style = MaterialTheme.typography.headlineSmall,
        color = colors.onSurface,
    )
    Spacer(Modifier.height(4.dp))
    Text(
        text = "Enviamos um código de 6 dígitos para ${state.phone}.",
        style = MaterialTheme.typography.bodyMedium,
        color = colors.onSurfaceVariant,
    )

    Spacer(Modifier.height(28.dp))
    OutlinedTextField(
        value = state.code,
        onValueChange = onCodeChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        placeholder = { Text("000000", textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
        textStyle = MaterialTheme.typography.titleLarge.copy(
            textAlign = TextAlign.Center,
            letterSpacing = 10.sp,
            fontWeight = FontWeight.Bold,
        ),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.NumberPassword,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onVerifyCode() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.primary,
            unfocusedBorderColor = colors.outline,
        ),
    )

    ErrorMessage(state.error)

    Spacer(Modifier.height(16.dp))
    Button(
        onClick = onVerifyCode,
        enabled = !state.loading && state.code.length == 6,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(26.dp),
    ) {
        if (state.loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = colors.onPrimary,
            )
        } else {
            Text("Verificar", fontWeight = FontWeight.Bold)
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        TextButton(onClick = onResendCode, enabled = !state.loading) {
            Text("Reenviar código")
        }
        TextButton(onClick = onChangePhone, enabled = !state.loading) {
            Text("Trocar número")
        }
    }

    state.challengeDebugCode?.let { debugCode ->
        DevHint("Código de teste neste ambiente: $debugCode")
    }
}

@Composable
private fun ErrorMessage(message: String?) {
    if (message == null) return
    Text(
        text = message,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.padding(top = 12.dp),
    )
}

@Composable
private fun DevHint(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        )
    }
}
