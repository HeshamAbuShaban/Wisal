package ps.wisal.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ps.wisal.app.core.model.Contribution
import ps.wisal.app.core.model.ContributionType
import ps.wisal.app.core.model.ContributionStatus
import ps.wisal.app.core.model.contributionStatusOf
import ps.wisal.app.core.model.PendingQueueItem
import ps.wisal.app.core.model.User
import ps.wisal.app.core.model.UserStats
import ps.wisal.app.core.util.ContributionPreview
import ps.wisal.app.core.util.formatDateAr
import ps.wisal.app.ui.PendingQueueNotice
import ps.wisal.app.ui.WisalUiState
import ps.wisal.app.ui.components.DemoBadge
import ps.wisal.app.ui.components.InfoBanner
import ps.wisal.app.ui.components.ScreenHeader
import ps.wisal.app.ui.components.SectionHeading
import ps.wisal.app.ui.components.WisalCard
import ps.wisal.app.ui.components.WisalDivider
import ps.wisal.app.ui.theme.Spacing
import ps.wisal.app.ui.theme.StatusTone
import ps.wisal.app.ui.theme.statusToneColor

@Composable
fun ProfileScreen(
    state: WisalUiState,
    onRefresh: () -> Unit,
    onContribute: () -> Unit,
    onOpenAbout: () -> Unit,
    onDemoModeChange: (Boolean) -> Unit,
    onLogout: () -> Unit,
) {
    val user = state.session ?: return
    val horizontal = Modifier.padding(horizontal = Spacing.screenHorizontal)
    var contributionsExpanded by rememberSaveable { mutableStateOf(false) }
    val visibleContributions = ContributionPreview.visible(state.contributions, contributionsExpanded)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = Spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        item(key = "header") {
            ScreenHeader(
                title = "حسابي",
                subtitle = "مساهماتك وإعدادات التطبيق",
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "تحديث الحساب",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            )
        }

        item(key = "identity") {
            IdentityCard(
                user = user,
                demoMode = state.demoMode,
                modifier = horizontal,
            )
        }

        item(key = "stats") {
            StatsCard(
                stats = user.stats,
                modifier = horizontal,
            )
        }

        if (state.pendingItems.isNotEmpty() || state.offline) {
            item(key = "pending-heading") {
                SectionHeading(
                    title = PendingQueueNotice.PENDING_TITLE,
                    subtitle = PendingQueueNotice.PENDING_HINT,
                    modifier = horizontal.padding(top = Spacing.xs),
                )
            }
            if (state.offline) {
                item(key = "offline-banner") {
                    InfoBanner(
                        title = "لا يوجد اتصال الآن",
                        message = "ما تحفظه هنا يبقى على جهازك، ويُرسل تلقائياً عند عودة الاتصال.",
                        icon = Icons.Filled.Info,
                        modifier = horizontal,
                    )
                }
            }
            items(state.pendingItems, key = { "pending-${it.id}" }) { item ->
                PendingRow(
                    item = item,
                    modifier = horizontal.animateItem(),
                )
            }
        }

        item(key = "contributions-heading") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.screenHorizontal),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SectionHeading(
                    title = "مساهماتي",
                    subtitle = "آخر ما شاركت به في وِصال",
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(Spacing.sm))
                Button(
                    onClick = onContribute,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier.height(40.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("اقترح", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        item(key = "contributions") {
            if (state.contributions.isEmpty()) {
                WisalCard(modifier = horizontal) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "لا مساهمات بعد",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "أول تحديث حالة أو اقتراح مكان سيظهر هنا.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                WisalCard(modifier = horizontal) {
                    visibleContributions.forEachIndexed { index, contribution ->
                        ContributionRow(contribution = contribution)
                        if (index < visibleContributions.lastIndex) {
                            WisalDivider(Modifier.padding(horizontal = 16.dp))
                        }
                    }
                    if (ContributionPreview.canExpand(state.contributions)) {
                        WisalDivider(Modifier.padding(horizontal = 16.dp))
                        TextButton(
                            onClick = { contributionsExpanded = !contributionsExpanded },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = if (contributionsExpanded) {
                                    "عرض أقل"
                                } else {
                                    "عرض الكل (${state.contributions.size})"
                                },
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            }
        }

        item(key = "settings") {
            WisalCard(modifier = horizontal, shape = RoundedCornerShape(20.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = state.demoMode,
                            role = Role.Switch,
                            onValueChange = onDemoModeChange,
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "الوضع التجريبي",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "بيانات محلية، والتبديل يعيدك للدخول",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(Spacing.sm))
                    Switch(
                        checked = state.demoMode,
                        onCheckedChange = null,
                    )
                }
                WisalDivider(Modifier.padding(horizontal = 16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenAbout)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "عن وِصال",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "المنصة، الفريق، وحدود هذه النسخة",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        item(key = "logout") {
            TextButton(
                onClick = onLogout,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.screenHorizontal)
                    .height(48.dp),
            ) {
                Text(
                    text = "تسجيل الخروج",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun IdentityCard(
    user: User,
    demoMode: Boolean,
    modifier: Modifier = Modifier,
) {
    WisalCard(modifier = modifier, shape = RoundedCornerShape(24.dp)) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = user.initial,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = user.displayName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            lineHeight = 26.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (demoMode) {
                        Spacer(Modifier.width(8.dp))
                        DemoBadge()
                    }
                }
                Text(
                    text = user.roleLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                user.email?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = user.reputationScore.toString(),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
                Text(
                    text = "السمعة",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun StatsCard(
    stats: UserStats,
    modifier: Modifier = Modifier,
) {
    WisalCard(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatColumn(value = stats.placesAdded, label = "أماكن مقترحة", modifier = Modifier.weight(1f))
            StatDivider()
            StatColumn(value = stats.statusReportsCount, label = "تحديثات حالة", modifier = Modifier.weight(1f))
            StatDivider()
            StatColumn(value = stats.reviewsCount, label = "تقييمات", modifier = Modifier.weight(1f))
            StatDivider()
            StatColumn(value = stats.favoritesCount, label = "مفضلة", modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun StatColumn(
    value: Int,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        AnimatedContent(
            targetState = value,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) },
            label = "stat-value",
        ) { count ->
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun StatDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(26.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
    )
}

@Composable
private fun PendingRow(
    item: PendingQueueItem,
    modifier: Modifier = Modifier,
) {
    WisalCard(modifier = modifier, shape = RoundedCornerShape(18.dp)) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = item.kind.label.take(1),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.kind.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                item.subtitle?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ContributionRow(
    contribution: Contribution,
) {
    val typeColor = when (contribution.type) {
        ContributionType.PLACE -> MaterialTheme.colorScheme.secondary
        ContributionType.STATUS -> MaterialTheme.colorScheme.primary
        ContributionType.REVIEW -> MaterialTheme.colorScheme.tertiary
    }
    val typeIcon = when (contribution.type) {
        ContributionType.PLACE -> Icons.Filled.LocationOn
        ContributionType.STATUS -> Icons.Filled.Refresh
        ContributionType.REVIEW -> Icons.Filled.Star
    }
    val status = contributionStatusOf(contribution.type, contribution.status)
    val statusColor = when (status) {
        ContributionStatus.PENDING -> statusToneColor(StatusTone.AMBER)
        ContributionStatus.APPROVED -> statusToneColor(StatusTone.GREEN)
        ContributionStatus.REJECTED -> statusToneColor(StatusTone.RED)
        ContributionStatus.HIDDEN -> statusToneColor(StatusTone.RED)
        null -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(typeColor.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = typeIcon,
                contentDescription = null,
                tint = typeColor,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = contribution.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            contribution.subtitle?.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = formatDateAr(contribution.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (status != null) {
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = CircleShape,
                color = statusColor.copy(alpha = 0.14f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(statusColor),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = status.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                    )
                }
            }
        }
    }
}
