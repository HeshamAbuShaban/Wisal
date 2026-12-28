package ps.wisal.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ps.wisal.app.BuildConfig
import ps.wisal.app.ui.components.BrandLockup
import ps.wisal.app.ui.components.InfoBanner
import ps.wisal.app.ui.components.InfoRow
import ps.wisal.app.ui.components.ScreenHeader
import ps.wisal.app.ui.components.WisalDivider
import ps.wisal.app.ui.components.softCardBorder
import ps.wisal.app.ui.components.softCardShadow
import ps.wisal.app.ui.theme.Spacing

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val accent = MaterialTheme.colorScheme.secondary
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "عن وِصال",
            subtitle = "منصة مجتمعية لمساحات العمل والخدمات",
            onBack = onBack,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screenHorizontal)
                .padding(bottom = Spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            val dark = isSystemInDarkTheme()
            val heroContainer = if (dark) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.primary
            }
            val heroContent = if (dark) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onPrimary
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = heroContainer,
            ) {
                Box {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.07f),
                            radius = size.minDimension * 0.62f,
                            center = Offset(size.width * 0.88f, size.height * 0.1f),
                        )
                        drawArc(
                            color = accent.copy(alpha = 0.38f),
                            startAngle = 200f,
                            sweepAngle = 120f,
                            useCenter = false,
                            topLeft = Offset(size.width * 0.02f, size.height - size.width * 0.2f),
                            size = Size(size.width * 0.46f, size.width * 0.46f),
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.Start,
                    ) {
                        BrandLockup(
                            centered = false,
                            titleColor = heroContent,
                            taglineColor = heroContent.copy(alpha = 0.72f),
                            logoColor = heroContent,
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "وِصال يجمع حالة الكهرباء والإنترنت والمساحات الهادئة في غزة، بتحديثات من الناس لمصلحة الناس.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = heroContent.copy(alpha = 0.85f),
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = softCardShadow(),
                border = softCardBorder(),
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    InfoRow(
                        icon = Icons.Filled.Info,
                        title = "ما الذي يقدّمه التطبيق؟",
                        subtitle = "البحث عن الأماكن وتصفح الخريطة، حالة الكهرباء والإنترنت، المقاعد، التقييمات، المفضلة، واقتراح أماكن جديدة للمراجعة.",
                    )
                    WisalDivider()
                    InfoRow(
                        icon = Icons.Filled.CheckCircle,
                        title = "ما الذي لا يقدّمه؟",
                        subtitle = "لا حجز ولا دفع، ولا ضمان لتوفر الخدمة، ولا تتبع خلفي مستمر. التطبيق واجهة مساعدة فقط.",
                    )
                    WisalDivider()
                    InfoRow(
                        icon = Icons.Filled.Person,
                        title = "فريق منصة وِصال",
                        subtitle = "سلوة الشريحي (الواجهة)، مرح شليل (التصميم)، محمد الأغا (الخادم).",
                    )
                    WisalDivider()
                    InfoRow(
                        icon = Icons.Filled.Person,
                        title = "تطبيق أندرويد",
                        subtitle = "هشام أبو شعبان — عمل فردي ضمن التدريب الميداني، مكمّل لمنصة الفريق.",
                    )
                }
            }

            InfoBanner(
                title = "نسخة التدريب الميداني",
                message = "هذا التطبيق مكمّل لمنصة وِصال على الويب، وليس بديلاً عنها أو عن لوحة الإدارة. بُني كعمل تدريب ميداني فردي فوق مشروع الفريق.",
                icon = Icons.Filled.Info,
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                contentColor = MaterialTheme.colorScheme.onSurface,
            )

            InfoBanner(
                title = "البيانات والحالة",
                message = "الحالة تُبنى على تقارير المجتمع وقد تكون قديمة أو متعارضة. تحقق دائماً قبل الاعتماد على أي معلومة.",
                icon = Icons.Filled.Info,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = softCardShadow(),
                border = softCardBorder(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "و",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "وِصال · تطبيق أندرويد",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = "الإصدار ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "التقنيات: \u2066Kotlin / Jetpack Compose\u2069، وخط \u2066IBM Plex Sans Arabic\u2069 بترخيص OFL. الشعار والألوان من هوية وِصال.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "الخريطة: \u2066MapLibre Native\u2069 بترخيص \u2066BSD-2-Clause\u2069، وبيانات \u2066OpenFreeMap © OpenMapTiles\u2069 من \u2066OpenStreetMap\u2069 بترخيص \u2066ODbL\u2069.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Text(
                text = "صُنع بعناية في غزة.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
