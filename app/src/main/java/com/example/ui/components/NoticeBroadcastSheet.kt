package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.InstituteProfile
import com.example.data.model.NoticeCategory
import com.example.data.remote.ClassNotice
import com.example.data.remote.Student
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.tr
import com.example.ui.theme.HaajiriTheme
import com.example.util.DateUtils
import com.example.util.ParentShareHelper

/**
 * Homework & Daily Notice Broadcast Sheet:
 * - Compose Homework, Holiday Notice, Exam Update, or General Notice once
 * - Save to cloud history
 * - Share to WhatsApp Class Group in 1 tap OR tap each parent in the target class to message them directly on WhatsApp
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoticeBroadcastSheet(
    students: List<Student>,
    availableClasses: List<String>,
    notices: List<ClassNotice>,
    instituteProfile: InstituteProfile,
    onSaveNotice: (category: NoticeCategory, className: String, title: String, message: String) -> Unit,
    onDeleteNotice: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ext = HaajiriTheme.extendedColors
    val lang = LocalAppLanguage.current
    val context = LocalContext.current

    var category by remember { mutableStateOf(NoticeCategory.HOMEWORK) }
    var targetClass by remember { mutableStateOf("All Classes") }
    var title by remember { mutableStateOf("Today's Homework") }
    var message by remember { mutableStateOf("") }
    var activeSendNotice by remember { mutableStateOf<ClassNotice?>(null) }

    val draftNotice = ClassNotice(
        dateIso = DateUtils.todayIso(),
        category = category.code,
        className = targetClass,
        title = title.ifBlank { category.label },
        message = message
    )

    val recipientStudents = remember(students, activeSendNotice) {
        val target = activeSendNotice?.className ?: targetClass
        if (target == "All Classes") students else students.filter { it.className == target }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Campaign,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                    Column {
                        Text(
                            text = tr("Homework & Notice Broadcast", "ہوم ورک اور نوٹس براڈکاسٹ"),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = tr("Write once & share with parents on WhatsApp", "ایک بار لکھیں اور والدین کو واٹس ایپ پر بھیجیں"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close notice broadcast")
                }
            }

            // Category Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NoticeCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = {
                            category = cat
                            title = when (cat) {
                                NoticeCategory.HOMEWORK -> "Today's Homework"
                                NoticeCategory.HOLIDAY -> "Holiday Announcement"
                                NoticeCategory.EXAM -> "Upcoming Exam Schedule"
                                NoticeCategory.GENERAL -> "Important Class Notice"
                            }
                        },
                        label = { Text(cat.localizedLabel(lang)) }
                    )
                }
            }

            // Target Class Picker
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = targetClass == "All Classes",
                    onClick = { targetClass = "All Classes" },
                    label = { Text(tr("All Classes", "تمام کلاسز")) }
                )
                availableClasses.forEach { cls ->
                    FilterChip(
                        selected = targetClass == cls,
                        onClick = { targetClass = cls },
                        label = { Text(cls) }
                    )
                }
            }

            // Composer Fields
            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 100) title = it },
                label = { Text(tr("Notice Title", "نوٹس کا عنوان")) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("notice_title_input")
            )

            OutlinedTextField(
                value = message,
                onValueChange = { if (it.length <= 1000) message = it },
                label = { Text(tr("Homework / Holiday / Exam Details *", "ہوم ورک / تعطیل / امتحان کی تفصیل *")) },
                placeholder = { Text(tr("e.g., Tomorrow is a holiday. Revise Lesson 4 for Monday's class.", "مثلاً: کل تعطیل ہوگی۔ سبق 4 کی دہرائی کریں۔")) },
                minLines = 3,
                maxLines = 5,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("notice_message_input")
            )

            // Quick Starter Templates
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "Tomorrow will be a holiday. Classes resume as usual the next day." to "Holiday",
                    "Please revise today's lesson and complete the notebook work." to "Homework",
                    "Monthly test will be conducted this Friday. Please help your child prepare." to "Exam"
                ).forEach { (tpl, label) ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { message = tpl }
                    ) {
                        Text(
                            text = "+ $label Template",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Save & Broadcast Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        onSaveNotice(category, targetClass, title.ifBlank { category.label }, message.trim())
                        activeSendNotice = draftNotice
                    },
                    enabled = message.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.1f)
                        .height(48.dp)
                        .testTag("save_and_prepare_notice_button")
                ) {
                    Icon(Icons.Rounded.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(tr("Save Notice", "نوٹس محفوظ کریں"))
                }

                val noticeLang = com.example.ui.i18n.LocalAppLanguage.current
                FilledTonalButton(
                    onClick = {
                        ParentShareHelper.shareNoticeBroadcast(context, draftNotice, instituteProfile, noticeLang)
                    },
                    enabled = message.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("share_notice_group_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(tr("Share to Group", "گروپ میں شیئر"))
                }
            }

            // Quick Direct WhatsApp Send List for Selected Notice / Draft
            val noticeToSend = activeSendNotice ?: if (message.isNotBlank()) draftNotice else null
            if (noticeToSend != null && recipientStudents.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFECFDF5),
                    border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = tr("1-Tap Direct WhatsApp to Parents (${recipientStudents.size})", "والدین کو براہِ راست واٹس ایپ (${recipientStudents.size})"),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF065F46)
                        )
                        Text(
                            text = tr(
                                "Tap any student below to open their parent's WhatsApp chat with this notice ready to send.",
                                "والدین کی واٹس ایپ چیٹ میں یہ نوٹس بھیجنے کے لیے کسی بھی طالب علم پر ٹیپ کریں۔"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF047857)
                        )
                        recipientStudents.take(15).forEach { stu ->
                            val parentNoticeLang = com.example.ui.i18n.LocalAppLanguage.current
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White)
                                    .clickable {
                                        ParentShareHelper.shareNoticeToParent(
                                            context = context,
                                            student = stu,
                                            notice = noticeToSend,
                                            instituteProfile = instituteProfile,
                                            language = parentNoticeLang
                                        )
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StudentAvatar(
                                    name = stu.name,
                                    colorIndex = stu.avatarColorIndex,
                                    size = 32.dp,
                                    photoThumb = stu.photoThumb
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stu.name,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color(0xFF0F172A),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (stu.parentContact.isNotBlank()) stu.parentContact else "No phone saved (Share sheet)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF64748B),
                                        maxLines = 1
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFDCFCE7)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Send,
                                            contentDescription = "Send on WhatsApp",
                                            tint = Color(0xFF15803D),
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "WhatsApp",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color(0xFF15803D)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Saved Notice History
            if (notices.isNotEmpty()) {
                HorizontalDivider(color = ext.cardBorder)
                Text(
                    text = tr("Recent Saved Notices (${notices.size})", "حالیہ محفوظ نوٹس (${notices.size})"),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                notices.take(10).forEach { item ->
                    val cat = NoticeCategory.fromCode(item.category)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${cat.localizedLabel(lang)} • ${item.className} • ${DateUtils.formatMediumDate(item.dateIso)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteNotice(item.id) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete notice",
                                        tint = ext.absent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = item.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { ParentShareHelper.shareNoticeBroadcast(context, item, instituteProfile) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(tr("Share", "شیئر"), style = MaterialTheme.typography.labelSmall)
                                }
                                FilledTonalButton(
                                    onClick = { activeSendNotice = item },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(tr("Send to Parents", "والدین کو بھیجیں"), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
