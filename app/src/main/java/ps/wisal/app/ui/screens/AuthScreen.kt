package ps.wisal.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ps.wisal.app.R
import ps.wisal.app.ui.WisalUiState
import ps.wisal.app.ui.components.BrandLockup
import ps.wisal.app.ui.components.DemoBadge
import ps.wisal.app.ui.components.ErrorCard
import ps.wisal.app.ui.components.InfoBanner
import ps.wisal.app.ui.components.PaperBackground
import ps.wisal.app.ui.theme.Spacing

@Composable
fun AuthScreen(
    state: WisalUiState,
    onLogin: (String, String) -> Unit,
    onDemoLogin: () -> Unit,
    onSwitchToReal: () -> Unit,
    onSwitchToDemo: () -> Unit,
    onClearError: () -> Unit,
) {
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    PaperBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 24.dp)
                .padding(top = 30.dp, bottom = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BrandLockup(centered = true)
            Spacer(Modifier.height(26.dp))
            FeatureStrip()
            Spacer(Modifier.height(22.dp))

            if (state.demoMode) {
                DemoEntryCard(
                    submitting = state.submitting,
                    onDemoLogin = onDemoLogin,
                    onSwitchToReal = onSwitchToReal,
                )
            } else {
                LoginCard(
                    identifier = identifier,
                    password = password,
                    showPassword = showPassword,
                    submitting = state.submitting,
                    error = state.error,
                    healthLabel = state.health?.label,
                    healthHealthy = state.health?.isHealthy,
                    onIdentifierChange = {
                        identifier = it
                        if (state.error != null) onClearError()
                    },
                    onPasswordChange = {
                        password = it
                        if (state.error != null) onClearError()
                    },
                    onTogglePassword = { showPassword = !showPassword },
                    onLogin = { onLogin(identifier, password) },
                    onDemoLogin = onDemoLogin,
                    onSwitchToDemo = onSwitchToDemo,
                )
            }

            Spacer(Modifier.height(22.dp))
            Text(
                text = "نسخة التدريب الميداني · بيانات الحالة إرشادية",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun FeatureStrip() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FeatureItem(
            modifier = Modifier.weight(1f),
            title = "قبل ما تتحرك",
            subtitle = "اعرف الكهرباء والإنترنت",
            icon = {
                Icon(
                    painter = painterResource(R.drawable.ic_bolt),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.secondary,
                )
            },
        )
        FeatureItem(
            modifier = Modifier.weight(1f),
            title = "حالة حديثة",
            subtitle = "تحديثات من المجتمع",
            icon = {
                Icon(
                    painter = painterResource(R.drawable.ic_wifi),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
        )
        FeatureItem(
            modifier = Modifier.weight(1f),
            title = "أماكنك",
            subtitle = "احفظ ما يناسبك",
            icon = {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.secondary,
                )
            },
        )
    }
}

@Composable
private fun FeatureItem(
    title: String,
    subtitle: String,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .padding(0.dp),
            contentAlignment = Alignment.Center,
        ) {
            icon()
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun DemoEntryCard(
    submitting: Boolean,
    onDemoLogin: () -> Unit,
    onSwitchToReal: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DemoBadge()
                Spacer(Modifier.weight(1f))
                Text(
                    text = "بدون إنترنت",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "جرّب وِصال الآن",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "واجهة كاملة ببيانات محلية: استكشف الأماكن، حدّث الحالة، واحفظ المفضلة. لن يُرسل شيء إلى الخادم.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onDemoLogin,
                enabled = !submitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                if (submitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text("ابدأ التجربة")
                }
            }
            TextButton(
                onClick = onSwitchToReal,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("الدخول إلى الخادم الحقيقي")
            }
        }
    }
}

@Composable
private fun LoginCard(
    identifier: String,
    password: String,
    showPassword: Boolean,
    submitting: Boolean,
    error: String?,
    healthLabel: String?,
    healthHealthy: Boolean?,
    onIdentifierChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePassword: () -> Unit,
    onLogin: () -> Unit,
    onDemoLogin: () -> Unit,
    onSwitchToDemo: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "تسجيل الدخول",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                )
                if (healthLabel != null) {
                    Surface(
                        shape = CircleShape,
                        color = if (healthHealthy == true) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.errorContainer
                        },
                    ) {
                        Text(
                            text = healthLabel,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (healthHealthy == true) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onErrorContainer
                            },
                        )
                    }
                }
            }
            Text(
                text = "استخدم حساب وِصال للوصول إلى بياناتك ومساهماتك.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = identifier,
                onValueChange = onIdentifierChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("البريد أو رقم الهاتف") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
            )
            OutlinedTextField(
                value = password,
                onValueChange = onPasswordChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("كلمة المرور") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                },
                trailingIcon = {
                    TextButton(onClick = onTogglePassword) {
                        Text(
                            text = if (showPassword) "إخفاء" else "إظهار",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                visualTransformation = if (showPassword) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
            )

            if (error != null) {
                ErrorCard(message = error, onRetry = null)
            }

            if (healthHealthy == false) {
                InfoBanner(
                    title = "الخادم في وضع محدود",
                    message = "قاعدة البيانات غير متصلة حالياً. يمكنك تجربة التطبيق محلياً.",
                    icon = Icons.Filled.Lock,
                    actionLabel = "تجربة",
                    onAction = onSwitchToDemo,
                )
            }

            Button(
                onClick = onLogin,
                enabled = !submitting && identifier.isNotBlank() && password.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                if (submitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text("دخول")
                }
            }
            TextButton(
                onClick = onSwitchToDemo,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("الدخول إلى الوضع التجريبي")
            }
        }
    }
}
