package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.InstituteProfile
import com.example.ui.StudentStarWallet
import com.example.ui.i18n.tr
import com.example.util.ParentShareHelper

/**
 * Live Class Star Points / Reward Wallet Board:
 * Automatically rewards students for Present (+2), On-Time (+1), Perfect Week (+10),
 * Sabaq Logged (+5), and Certificates Won (+10).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StarBoardSheet(
    wallets: List<StudentStarWallet>,
    classes: List<String>,
    instituteProfile: InstituteProfile,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedClass by remember { mutableStateOf("ALL") }

    val filtered = remember(wallets, selectedClass) {
        if (selectedClass == "ALL") wallets else wallets.filter { it.student.className.equals(selectedClass, ignoreCase = true) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(shape = CircleShape, color = Color(0xFFFEF3C7), modifier = Modifier.size(38.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFF59E0B))
                        }
                    }
                    Column {
                        Text(
                            tr("Live Class Star Board", "لائیو کلاس اسٹار بورڈ"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            tr("Present +2 • On-Time +1 • 100% Week +10 • Sabaq +5 • Cert +10", "حاضری، وقت، سبق اور سرٹیفکیٹ کے ستارے"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = tr("Close", "بند کریں"))
                }
            }

            if (classes.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedClass == "ALL",
                        onClick = { selectedClass = "ALL" },
                        label = { Text(tr("All Classes", "تمام کلاسز")) }
                    )
                    classes.forEach { cls ->
                        FilterChip(
                            selected = selectedClass == cls,
                            onClick = { selectedClass = cls },
                            label = { Text(cls, maxLines = 1) }
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 430.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(filtered, key = { _, w -> w.student.id }) { index, wallet ->
                    val rank = index + 1
                    val rankColor = when (rank) {
                        1 -> Color(0xFFD97706)
                        2 -> Color(0xFF64748B)
                        3 -> Color(0xFFB45309)
                        else -> MaterialTheme.colorScheme.primary
                    }
                    val rankBg = when (rank) {
                        1 -> Color(0xFFFEF3C7)
                        2 -> Color(0xFFE2E8F0)
                        3 -> Color(0xFFFFEDD5)
                        else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (rank <= 3) rankBg.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (rank <= 3) rankColor.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = rankBg,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        "#$rank",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = rankColor
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            StudentAvatar(
                                name = wallet.student.name,
                                colorIndex = wallet.student.avatarColorIndex,
                                size = 40.dp,
                                photoThumb = wallet.student.photoThumb
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    wallet.student.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "Class ${wallet.student.className} • ${wallet.attendanceRate}% • ${wallet.certificatesCount} certs",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (wallet.student.parentContact.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(Icons.Rounded.Phone, contentDescription = null, tint = Color(0xFF059669), modifier = Modifier.size(11.dp))
                                        Text(
                                            wallet.student.parentContact,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF059669),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFFEF3C7)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(15.dp))
                                    Text(
                                        "${wallet.totalStars}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF92400E)
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    ParentShareHelper.openDirectWhatsAppOrShare(
                                        context = context,
                                        rawPhone = wallet.student.parentContact,
                                        message = "Mubarak! \u2B50\n${wallet.student.name} has earned ${wallet.totalStars} Star Points (Rank #$rank) at ${instituteProfile.instituteName}! Keep up the amazing attendance & Sabaq!",
                                        chooserTitle = "Share Star Points"
                                    )
                                }
                            ) {
                                Icon(Icons.Rounded.Chat, contentDescription = tr("Message Parent WhatsApp", "والدین کو واٹس ایپ میسج"), tint = Color(0xFF059669), modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
