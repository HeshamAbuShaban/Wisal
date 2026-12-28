package ps.wisal.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ps.wisal.app.core.model.PlaceCategory
import ps.wisal.app.core.model.PlaceDraft
import ps.wisal.app.core.model.Service
import ps.wisal.app.core.util.GeoPoint
import ps.wisal.app.core.util.LocationRules
import ps.wisal.app.core.util.NearbyPlace
import ps.wisal.app.ui.WisalUiState
import ps.wisal.app.ui.components.AreaPicker
import ps.wisal.app.ui.components.CategoryPicker
import ps.wisal.app.ui.components.ErrorCard
import ps.wisal.app.ui.components.InfoBanner
import ps.wisal.app.ui.components.ScreenHeader
import ps.wisal.app.ui.components.ServicePicker
import ps.wisal.app.ui.components.WisalTextField
import ps.wisal.app.ui.components.softCardBorder
import ps.wisal.app.ui.components.softCardShadow
import ps.wisal.app.ui.theme.Spacing

private enum class DraftStatus { EMPTY, SAVED, OFFLINE }

@Composable
fun ContributeScreen(
    state: WisalUiState,
    onBack: () -> Unit,
    onDraftChange: (PlaceDraft) -> Unit,
    onClearDraft: () -> Unit,
    onSubmit: (PlaceDraft) -> Unit,
) {
    // The draft lives in the ViewModel and on the device, so every field
    // survives leaving the screen, process death and a restart.
    val draft = state.placeDraft ?: PlaceDraft(
        name = "",
        category = PlaceCategory.COWORKING,
        area = state.areas.firstOrNull()?.name.orEmpty(),
    )
    var submitAttempted by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var pickerOpen by rememberSaveable { mutableStateOf(false) }
    var restoreNotice by remember {
        mutableStateOf(
            state.placeDraft != null && (
                state.placeDraft.name.isNotBlank() ||
                    !state.placeDraft.landmark.isNullOrBlank() ||
                    !state.placeDraft.details.isNullOrBlank() ||
                    state.placeDraft.services.enabled.isNotEmpty()
                ),
        )
    }
    val offline = state.offline
    val hasLocation = draft.latitude != null && draft.longitude != null
    val pickedPoint = if (hasLocation) GeoPoint(draft.latitude, draft.longitude) else null
    val nearbyPlace = remember(pickedPoint, state.places) {
        pickedPoint?.let { LocationRules.nearestPlace(it, state.places) }
    }
    val hasDraft = draft.name.isNotBlank() ||
        !draft.landmark.isNullOrBlank() ||
        !draft.details.isNullOrBlank() ||
        draft.services.enabled.isNotEmpty() ||
        hasLocation
    val nameError = if (submitAttempted && draft.name.trim().length < 3) {
        "اكتب اسم المكان (3 أحرف على الأقل)."
    } else {
        null
    }
    val areaError = if (submitAttempted && draft.area.isBlank()) {
        "اختر المنطقة."
    } else {
        null
    }
    val locationError = if (submitAttempted && !hasLocation) {
        "حدد الموقع الدقيق على الخريطة."
    } else {
        null
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "اقترح مكاناً",
            subtitle = "ساعد غيرك في العثور على مساحة مناسبة",
            onBack = onBack,
        )

        DraftStatusStrip(
            hasDraft = hasDraft,
            offline = offline,
            onClearDraft = { showClearDialog = true },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = Spacing.screenHorizontal)
                .padding(top = Spacing.xs)
                .padding(bottom = Spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            AnimatedVisibility(
                visible = restoreNotice,
                enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                exit = fadeOut(tween(120)) + shrinkVertically(tween(160)),
            ) {
                InfoBanner(
                    title = "تم استرجاع المسودة",
                    message = "وجدنا ما كتبته سابقاً على هذا الجهاز. أكمل من حيث توقفت.",
                    icon = Icons.Filled.CheckCircle,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    actionLabel = "إخفاء",
                    onAction = { restoreNotice = false },
                )
            }

            InfoBanner(
                title = "قبل الإرسال",
                message = "أضف مكاناً حقيقياً تعرفه. سيراجع فريق وِصال الاقتراح قبل نشره، وقد يتواصل معك للتحقق.",
                icon = Icons.Filled.Info,
            )

            WisalTextField(
                value = draft.name,
                onValueChange = { onDraftChange(draft.copy(name = it.take(80))) },
                label = "اسم المكان *",
                placeholder = "مثلاً: مكتبة النور",
                error = nameError,
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "المنطقة *",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (areaError != null) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
                AreaPicker(
                    selected = draft.area,
                    areas = state.areas,
                    onSelect = { area ->
                        if (area != draft.area) {
                            onDraftChange(draft.copy(area = area, latitude = null, longitude = null))
                        }
                    },
                )
                if (areaError != null) {
                    Text(
                        text = areaError,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }

            LocationFieldCard(
                point = pickedPoint,
                areaName = draft.area,
                nearby = nearbyPlace,
                error = locationError,
                onPick = { pickerOpen = true },
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "نوع المكان",
                    style = MaterialTheme.typography.titleSmall,
                )
                CategoryPicker(
                    selected = draft.category,
                    onSelect = { onDraftChange(draft.copy(category = it)) },
                )
            }

            WisalTextField(
                value = draft.landmark.orEmpty(),
                onValueChange = {
                    onDraftChange(draft.copy(landmark = it.take(120).takeIf { value -> value.isNotBlank() }))
                },
                label = "علامة مميزة (اختياري)",
                placeholder = "قرب مفترق، شارع، أو معلم معروف",
            )

            WisalTextField(
                value = draft.details.orEmpty(),
                onValueChange = {
                    onDraftChange(draft.copy(details = it.take(400).takeIf { value -> value.isNotBlank() }))
                },
                label = "تفاصيل مفيدة (اختياري)",
                placeholder = "الطابق، ساعات العمل، أجواء المكان…",
                singleLine = false,
                minLines = 3,
                maxLines = 6,
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "الخدمات المتوفرة",
                    style = MaterialTheme.typography.titleSmall,
                )
                ServicePicker(
                    selected = draft.services.enabled.toSet(),
                    onToggle = { service ->
                        val current = draft.services
                        val next = when (service) {
                            Service.INTERNET -> current.copy(internet = !current.internet)
                            Service.ELECTRICITY -> current.copy(electricity = !current.electricity)
                            Service.CHARGING -> current.copy(charging = !current.charging)
                            Service.WORKSPACE -> current.copy(workspace = !current.workspace)
                        }
                        onDraftChange(draft.copy(services = next))
                    },
                )
            }

            AnimatedVisibility(
                visible = state.error != null,
                enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                exit = fadeOut(tween(120)) + shrinkVertically(tween(160)),
            ) {
                state.error?.let { message -> ErrorCard(message = message) }
            }

            AnimatedVisibility(
                visible = offline,
                enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                exit = fadeOut(tween(120)) + shrinkVertically(tween(160)),
            ) {
                InfoBanner(
                    title = "لا يوجد اتصال الآن",
                    message = "أكمل اقتراحك؛ سيُحفظ على جهازك ويُرسل تلقائياً عند عودة الاتصال.",
                    icon = Icons.Filled.Info,
                )
            }

            Button(
                onClick = {
                    submitAttempted = true
                    val valid = draft.name.trim().length >= 3 && draft.area.isNotBlank() && hasLocation
                    if (valid) {
                        onSubmit(
                            PlaceDraft(
                                name = draft.name.trim(),
                                category = draft.category,
                                area = draft.area,
                                landmark = draft.landmark?.trim()?.takeIf { it.isNotBlank() },
                                details = draft.details?.trim()?.takeIf { it.isNotBlank() },
                                services = draft.services,
                                latitude = draft.latitude,
                                longitude = draft.longitude,
                            ),
                        )
                    }
                },
                enabled = !state.submitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                if (state.submitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (offline) "حفظ الاقتراح" else "إرسال الاقتراح للمراجعة")
                }
            }

            Text(
                text = "بالإرسال أنت تؤكد أن المعلومات صحيحة حسب معرفتك، وأنها ليست إعلاناً مدفوعاً.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (pickerOpen) {
        val area = state.areas.firstOrNull { it.name == draft.area }
        LocationPickerDialog(
            initial = LocationRules.defaultPickerPoint(draft.latitude, draft.longitude, area),
            areaName = draft.area,
            areas = state.areas,
            places = state.places,
            onDismiss = { pickerOpen = false },
            onConfirm = { point, areaName ->
                onDraftChange(
                    draft.copy(
                        area = areaName.ifBlank { draft.area },
                        latitude = point.latitude,
                        longitude = point.longitude,
                    ),
                )
                pickerOpen = false
            },
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("مسح المسودة؟") },
            text = { Text("ستفقد كل ما كتبته في هذا النموذج. لا يمكن التراجع عن المسح.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        submitAttempted = false
                        restoreNotice = false
                        onClearDraft()
                    },
                ) {
                    Text("مسح", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("إلغاء")
                }
            },
        )
    }
}

@Composable
private fun LocationFieldCard(
    point: GeoPoint?,
    areaName: String,
    nearby: NearbyPlace?,
    error: String?,
    onPick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onPick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = softCardShadow(),
        border = softCardBorder(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .background(
                            if (point != null) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            RoundedCornerShape(15.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    LocationGlyph(
                        pinColor = if (point != null) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        innerColor = if (point != null) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        modifier = Modifier.size(26.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (point != null) "الموقع الدقيق" else "الموقع الدقيق *",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (error != null) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                    Spacer(Modifier.height(2.dp))
                    if (point != null) {
                        val label = buildString {
                            if (areaName.isNotBlank()) {
                                append(areaName)
                                append(" · ")
                            }
                            append(LocationRules.formatCoordinates(point))
                        }
                        Text(
                            text = "تم التحديد · $label",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            text = "افتح الخريطة وحرّك الدبوس على المكان بالضبط حتى يظهر للآخرين في مكانه الصحيح.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (point != null) "تعديل" else "تحديد",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (nearby != null) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "تنبيه: ${LocationRules.nearbyMessage(nearby)} — قد يكون المكان نفسه",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
            if (error != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = error,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

/** A small hand-drawn pin: the same clay dot idea as the map pin. */
@Composable
private fun LocationGlyph(
    pinColor: Color,
    innerColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val cx = w / 2f
        val radius = w * 0.27f
        val cy = w * 0.36f
        val tail = Path().apply {
            moveTo(cx - radius * 0.66f, cy + radius * 0.66f)
            lineTo(cx + radius * 0.66f, cy + radius * 0.66f)
            lineTo(cx, w * 0.94f)
            close()
        }
        drawPath(path = tail, color = pinColor)
        drawCircle(color = pinColor, radius = radius, center = Offset(cx, cy))
        drawCircle(color = innerColor, radius = radius * 0.44f, center = Offset(cx, cy))
    }
}

/**
 * One calm line under the header that tells the user the state of the draft:
 * saved on the device, waiting for a connection, or empty.
 */
@Composable
private fun DraftStatusStrip(
    hasDraft: Boolean,
    offline: Boolean,
    onClearDraft: () -> Unit,
) {
    val status = when {
        offline -> DraftStatus.OFFLINE
        hasDraft -> DraftStatus.SAVED
        else -> DraftStatus.EMPTY
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.screenHorizontal)
            .heightIn(min = 34.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        AnimatedContent(
            targetState = status,
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) },
            label = "draft-status",
        ) { current ->
            when (current) {
                DraftStatus.EMPTY -> Spacer(Modifier.height(26.dp))
                DraftStatus.SAVED -> Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "المسودة محفوظة تلقائياً على هذا الجهاز",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = onClearDraft,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.height(32.dp),
                    ) {
                        Text(
                            text = "مسح المسودة",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                DraftStatus.OFFLINE -> Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (hasDraft) {
                            "بلا اتصال · مسودتك محفوظة وتُرسل عند العودة"
                        } else {
                            "بلا اتصال · يُرسل الاقتراح تلقائياً عند العودة"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
