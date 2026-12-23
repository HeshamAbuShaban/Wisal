package ps.wisal.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ps.wisal.app.core.model.PlaceCategory
import ps.wisal.app.core.model.PlaceDraft
import ps.wisal.app.core.model.Service
import ps.wisal.app.ui.WisalUiState
import ps.wisal.app.ui.components.AreaPicker
import ps.wisal.app.ui.components.CategoryPicker
import ps.wisal.app.ui.components.ErrorCard
import ps.wisal.app.ui.components.InfoBanner
import ps.wisal.app.ui.components.ScreenHeader
import ps.wisal.app.ui.components.ServicePicker
import ps.wisal.app.ui.theme.Spacing

@Composable
fun ContributeScreen(
    state: WisalUiState,
    onBack: () -> Unit,
    onDraftChange: (PlaceDraft) -> Unit,
    onSubmit: (PlaceDraft) -> Unit,
) {
    // The draft lives in the ViewModel and on the device, so every field
    // survives leaving the screen, process death and a restart.
    val draft = state.placeDraft ?: PlaceDraft(
        name = "",
        category = PlaceCategory.COWORKING,
        area = state.areas.firstOrNull()?.name.orEmpty(),
    )
    var localError by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "اقترح مكاناً",
            subtitle = "ساعد غيرك في العثور على مساحة مناسبة",
            onBack = onBack,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = Spacing.screenHorizontal)
                .padding(bottom = Spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            InfoBanner(
                title = "قبل الإرسال",
                message = "أضف مكاناً حقيقياً تعرفه. سيراجع فريق وِصال الاقتراح قبل نشره، وقد يتواصل معك للتحقق. تُحفظ إجاباتك تلقائياً على هذا الجهاز.",
                icon = Icons.Filled.Info,
            )

            OutlinedTextField(
                value = draft.name,
                onValueChange = { onDraftChange(draft.copy(name = it.take(80))) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("اسم المكان *") },
                placeholder = { Text("مثلاً: مكتبة النور") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "المنطقة *",
                    style = MaterialTheme.typography.titleSmall,
                )
                AreaPicker(
                    selected = draft.area,
                    areas = state.areas,
                    onSelect = { onDraftChange(draft.copy(area = it)) },
                )
            }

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

            OutlinedTextField(
                value = draft.landmark.orEmpty(),
                onValueChange = {
                    onDraftChange(draft.copy(landmark = it.take(120).takeIf { value -> value.isNotBlank() }))
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("علامة مميزة (اختياري)") },
                placeholder = { Text("قرب مفترق، شارع، أو معلم معروف") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
            )

            OutlinedTextField(
                value = draft.details.orEmpty(),
                onValueChange = {
                    onDraftChange(draft.copy(details = it.take(400).takeIf { value -> value.isNotBlank() }))
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("تفاصيل مفيدة (اختياري)") },
                placeholder = { Text("الطابق، ساعات العمل، أجواء المكان…") },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(14.dp),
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

            InfoBanner(
                title = "الموقع على الخريطة",
                message = "اختيار الموقع الدقيق غير متاح في هذه النسخة. سيُحدَّد الموقع من فريق الإدارة عند المراجعة.",
                icon = Icons.Filled.Info,
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            localError?.let { message ->
                ErrorCard(message = message)
            }

            state.error?.let { message ->
                ErrorCard(message = message)
            }

            Button(
                onClick = {
                    localError = when {
                        draft.name.trim().length < 3 -> "اكتب اسم المكان (3 أحرف على الأقل)."
                        draft.area.isBlank() -> "اختر المنطقة."
                        else -> null
                    }
                    if (localError == null) {
                        onSubmit(
                            PlaceDraft(
                                name = draft.name.trim(),
                                category = draft.category,
                                area = draft.area,
                                landmark = draft.landmark?.trim()?.takeIf { it.isNotBlank() },
                                details = draft.details?.trim()?.takeIf { it.isNotBlank() },
                                services = draft.services,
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
                    Text("إرسال الاقتراح للمراجعة")
                }
            }

            Text(
                text = "بالإرسال أنت تؤكد أن المعلومات صحيحة حسب معرفتك، وأنها ليست إعلاناً مدفوعاً.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
