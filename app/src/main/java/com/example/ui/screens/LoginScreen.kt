package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.data.model.AuthState
import com.example.ui.components.Cinematic3DBackground
import com.example.ui.components.GlassCard3D
import com.example.ui.components.KalarFlixLogo
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.PrimaryCinemaButton
import com.example.ui.components.SecondaryGlassButton
import com.example.ui.theme.BrightBurgundy
import com.example.ui.theme.CyanTelegram
import com.example.ui.theme.DarkBurgundy
import com.example.ui.theme.GlassDarkSurface
import com.example.ui.theme.GoldBorderGlow
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.MutedGray
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RubyContainer
import com.example.ui.theme.RubyDanger
import com.example.ui.theme.WarmGoldMuted
import com.example.ui.viewmodel.AuthViewModel
import kotlinx.coroutines.delay

private const val TELEGRAM_BOT_URL = "https://t.me/KALAR_FLIX_bot"

@Composable
fun LoginScreen(viewModel: AuthViewModel) {
    val strings = LocalAppStrings.current
    val language by viewModel.language.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }

    var showHeader by remember { mutableStateOf(false) }
    var showCard by remember { mutableStateOf(false) }
    var showFields by remember { mutableStateOf(false) }
    var showFooter by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        showHeader = true
        delay(90)
        showCard = true
        delay(100)
        showFields = true
        delay(90)
        showFooter = true
    }

    val scrollState = rememberScrollState()

    val openTelegramBot = {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(TELEGRAM_BOT_URL)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    Cinematic3DBackground(
        parallaxOffsetPx = scrollState.value.toFloat(),
        showTheaterGlow = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: Language Toggle Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                horizontalArrangement = Arrangement.End
            ) {
                LanguageTogglePill(
                    currentLanguage = language,
                    onSelectLanguage = { viewModel.setLanguage(it) }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Borderless 3D KALAR FLIX MOVIS Cinema Emblem
            AnimatedVisibility(
                visible = showHeader,
                enter = fadeIn(tween(450)) + slideInVertically(
                    initialOffsetY = { -40 },
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                )
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    KalarFlixLogo(
                        size = 158.dp,
                        contentDescription = strings.appName,
                        animate3D = true
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = strings.appName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Blocked account notice (suspended / expired / server device limit reached)
            val blocked = authState as? AuthState.Blocked
            if (blocked != null) {
                BlockedAccountCard(
                    blocked = blocked,
                    viewModel = viewModel,
                    modifier = Modifier.widthIn(max = 520.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            // 3D Glass Login Card with glowing Deep Burgundy & Pale Gold padlock badge
            AnimatedVisibility(
                visible = showCard,
                enter = fadeIn(tween(480)) + slideInVertically(
                    initialOffsetY = { 64 },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    GlassCard3D(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 28.dp),
                        cornerRadius = 28.dp,
                        goldBorder = true
                    ) {
                        Spacer(modifier = Modifier.height(18.dp))

                        // Card Header Row: Burgundy Glow Dot + User Login | KALAR FLIX
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .shadow(6.dp, CircleShape, ambientColor = BrightBurgundy, spotColor = BrightBurgundy)
                                        .clip(CircleShape)
                                        .background(BrightBurgundy)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.userLoginTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = PureWhite
                                )
                            }

                            Text(
                                text = strings.brandShort,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = WarmGoldMuted
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Localized error banner
                        if (!uiState.errorMessage.isNullOrBlank()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = RubyContainer,
                                border = BorderStroke(1.dp, RubyDanger.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = uiState.errorMessage!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PureWhite,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                        }

                        // Staggered animated Email + Password + Login Button + Small Pale Gold Telegram Contact
                        AnimatedVisibility(
                            visible = showFields,
                            enter = fadeIn(tween(420, easing = FastOutSlowInEasing)) +
                                slideInVertically(initialOffsetY = { 28 })
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                GoldOutlinedAuthField(
                                    value = email,
                                    onValueChange = {
                                        email = it
                                        viewModel.clearMessages()
                                    },
                                    label = strings.emailLabel,
                                    leadingIcon = Icons.Default.Email,
                                    keyboardType = KeyboardType.Email,
                                    imeAction = ImeAction.Next,
                                    testTag = "auth_email_input"
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                GoldOutlinedAuthField(
                                    value = password,
                                    onValueChange = {
                                        password = it
                                        viewModel.clearMessages()
                                    },
                                    label = strings.passwordLabel,
                                    leadingIcon = Icons.Default.Lock,
                                    isPassword = true,
                                    showPassword = showPassword,
                                    onTogglePassword = { showPassword = !showPassword },
                                    imeAction = ImeAction.Done,
                                    onDone = { viewModel.signIn(email, password) },
                                    testTag = "auth_password_input"
                                )

                                Spacer(modifier = Modifier.height(22.dp))

                                if (uiState.isSubmitting) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            color = LuxuryGold,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                } else {
                                    PrimaryCinemaButton(
                                        text = strings.loginButton,
                                        onClick = { viewModel.signIn(email, password) },
                                        modifier = Modifier.fillMaxWidth(),
                                        testTag = "auth_submit_button"
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                // Small Soft Pale Gold clickable text + Telegram icon (no @KALAR_FLIX_bot username!)
                                val interactionSource = remember { MutableInteractionSource() }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .minimumInteractiveComponentSize()
                                        .clickable(
                                            interactionSource = interactionSource,
                                            indication = ripple(color = LuxuryGold),
                                            onClick = openTelegramBot
                                        )
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                        .testTag("telegram_support_button"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = strings.buyAccountPromptSmall,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = LuxuryGold
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .shadow(8.dp, CircleShape, ambientColor = CyanTelegram, spotColor = CyanTelegram)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(CyanTelegram, Color(0xFF1D89C4))
                                                )
                                            )
                                            .border(0.8.dp, PureWhite.copy(alpha = 0.4f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Send,
                                            contentDescription = strings.buyAccountPromptSmall,
                                            tint = PureWhite,
                                            modifier = Modifier
                                                .size(14.dp)
                                                .offset(x = (-0.5).dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3D Glowing Circular Padlock Badge overlapping top of the glass card
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .shadow(16.dp, CircleShape, ambientColor = BrightBurgundy, spotColor = LuxuryGold)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(DarkBurgundy, GlassDarkSurface)
                                )
                            )
                            .border(1.5.dp, LuxuryGold.copy(alpha = 0.85f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = LuxuryGold,
                            modifier = Modifier.size(27.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            AnimatedVisibility(
                visible = showFooter,
                enter = fadeIn(tween(420))
            ) {
                Text(
                    text = "${strings.appVersionPrefix} ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedGray
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun BlockedAccountCard(
    blocked: AuthState.Blocked,
    viewModel: AuthViewModel,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current

    GlassCard3D(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        goldBorder = false
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.WarningAmber,
                contentDescription = null,
                tint = RubyDanger,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = blocked.message,
                style = MaterialTheme.typography.titleSmall,
                color = PureWhite,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        SecondaryGlassButton(
            text = strings.logout,
            onClick = { viewModel.signOut() },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun GoldOutlinedAuthField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    leadingIcon: ImageVector,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    isPassword: Boolean = false,
    showPassword: Boolean = false,
    onTogglePassword: (() -> Unit)? = null,
    onDone: (() -> Unit)? = null,
    testTag: String? = null
) {
    val mod = Modifier
        .fillMaxWidth()
        .let { if (testTag != null) it.testTag(testTag) else it }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = mod,
        singleLine = true,
        label = { Text(label) },
        leadingIcon = {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = LuxuryGold.copy(alpha = 0.9f)
            )
        },
        trailingIcon = if (isPassword && onTogglePassword != null) {
            {
                IconButton(onClick = onTogglePassword) {
                    Icon(
                        imageVector = if (showPassword) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = label,
                        tint = MutedGray
                    )
                }
            }
        } else null,
        visualTransformation = if (isPassword && !showPassword) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = imeAction
        ),
        keyboardActions = KeyboardActions(
            onDone = { onDone?.invoke() }
        ),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = LuxuryGold,
            unfocusedBorderColor = GoldBorderGlow.copy(alpha = 0.55f),
            focusedContainerColor = ObsidianBlack.copy(alpha = 0.62f),
            unfocusedContainerColor = ObsidianBlack.copy(alpha = 0.50f),
            focusedTextColor = PureWhite,
            unfocusedTextColor = PureWhite,
            focusedLabelColor = LuxuryGold,
            unfocusedLabelColor = MutedGray,
            cursorColor = LuxuryGold
        )
    )
}
