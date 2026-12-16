package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CurriculumBank
import com.example.data.GameCatalog
import com.example.model.AcademicSubject
import com.example.model.AcademicTerm
import com.example.model.CharacterId
import com.example.model.NevesAnnouncement
import com.example.model.PlayerProfile
import com.example.ui.theme.KaosDeepNavy
import com.example.ui.theme.KaosElectricBlue
import com.example.ui.theme.KaosFrostSurface
import com.example.ui.theme.KaosGold
import com.example.ui.theme.KaosGoldDark
import com.example.ui.theme.KaosPureWhite
import com.example.ui.theme.KaosRoyalBlue
import com.example.ui.theme.KaosSkyBlue

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    profile: PlayerProfile,
    selectedSubjects: List<AcademicSubject>,
    selectedTerm: AcademicTerm,
    announcements: List<NevesAnnouncement>,
    onToggleSubject: (AcademicSubject) -> Unit,
    onSelectTerm: (AcademicTerm) -> Unit,
    onUpdateDisplayName: (String) -> Unit,
    onStartQuickMatch: () -> Unit,
    onOpenLobby: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showRenameDialog by remember { mutableStateOf(false) }
    var nameInput by remember(profile.displayName) { mutableStateOf(profile.displayName) }

    val activeHero = GameCatalog.characterById(CharacterId.fromId(profile.selectedCharacterId))
    val hasGoldenForHero = activeHero.id.id in profile.goldenCharacters

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Profile Header Card
        item {
            Card(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = KaosDeepNavy)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(KaosDeepNavy, KaosRoyalBlue, KaosElectricBlue)
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (profile.nevesSkinUnlocked) KaosGold else KaosPureWhite.copy(alpha = 0.16f)
                                        )
                                        .border(
                                            2.dp,
                                            if (profile.nevesSkinUnlocked) KaosPureWhite else KaosSkyBlue,
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (profile.nevesSkinUnlocked) Icons.Filled.AutoAwesome else Icons.Filled.Shield,
                                        contentDescription = "شعار البطل",
                                        tint = if (profile.nevesSkinUnlocked) KaosDeepNavy else KaosPureWhite,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = profile.displayName,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = KaosPureWhite
                                        )
                                        IconButton(
                                            onClick = { showRenameDialog = true },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("edit_name_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Edit,
                                                contentDescription = "تعديل الاسم",
                                                tint = KaosSkyBlue,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${activeHero.arabicName} (${activeHero.title})" +
                                            if (profile.nevesSkinUnlocked) " • سكن نيفيز الذهبي"
                                            else if (hasGoldenForHero) " • السكن الذهبي"
                                            else "",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (profile.nevesSkinUnlocked) KaosGold else KaosSkyBlue
                                    )
                                }
                            }

                            IconButton(
                                onClick = onSignOut,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = "تسجيل الخروج",
                                    tint = KaosPureWhite
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatPill(
                                label = "الانتصارات",
                                value = "${profile.totalWins}",
                                highlight = profile.totalWins >= 2L,
                                modifier = Modifier.weight(1f)
                            )
                            StatPill(
                                label = "إجابات صحيحة",
                                value = "${profile.totalCorrectAnswers}/50",
                                highlight = profile.totalCorrectAnswers >= 50L,
                                modifier = Modifier.weight(1f)
                            )
                            StatPill(
                                label = "الإقصاءات",
                                value = "${profile.totalEliminations}",
                                highlight = false,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (profile.totalWins >= 2L) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                color = KaosGold.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "مؤهل لرفع مطرقة ثور في الساحة! (2+ انتصارات)",
                                    color = KaosGold,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Action Buttons (Quick Solo/Bots vs Friends Room)
        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onStartQuickMatch,
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .testTag("quick_match_button"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KaosElectricBlue,
                        contentColor = KaosPureWhite
                    )
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("انطلق للمعركة", style = MaterialTheme.typography.labelLarge)
                }

                OutlinedButton(
                    onClick = onOpenLobby,
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .testTag("open_lobby_button"),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Icon(Icons.Filled.Groups, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("غرف الأصدقاء", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Map Showcase Card
        item {
            Card(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = KaosPureWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ساحة الجزر المعيارية",
                            style = MaterialTheme.typography.titleLarge,
                            color = KaosDeepNavy
                        )
                        Surface(
                            color = KaosFrostSurface,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "10 لاعبين • 2 زعماء",
                                style = MaterialTheme.typography.labelSmall,
                                color = KaosElectricBlue,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Image(
                        painter = painterResource(id = R.drawable.img_kaos_map),
                        contentDescription = "خريطة جزر كاوس",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "قاتل في القلعة الهلالية والقاع الهلالية: اهزم زعيم القلعة لالتقاط سلاح المايندس، واستعد لنزول الزعيم النصراوي عند منتصف المعركة!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 3D Loot Chests Model Showcase Card
        item {
            Card(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = KaosDeepNavy),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "نموذج صناديق اللوت (3D)",
                            style = MaterialTheme.typography.titleLarge,
                            color = KaosPureWhite
                        )
                        Surface(
                            color = KaosGold.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "عادي + ذهبي أسطوري",
                                style = MaterialTheme.typography.labelSmall,
                                color = KaosGold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Image(
                        painter = painterResource(id = R.drawable.img_kaos_chests_1797305556175),
                        contentDescription = "نموذج صناديق اللوت ثلاثية الأبعاد في كاوس",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(185.dp)
                            .clip(RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "الصندوق الأزرق والأبيض يوزّع الأسلحة والبطاقات، وصندوق الإجابة الذهبية يمنح لوتاً أسطورياً أو سلاح لانهاية عند حل سؤال صعب في 10 ثوانٍ!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KaosSkyBlue
                    )
                }
            }
        }

        // Educational Subject & Term Selector Card
        item {
            Card(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = KaosPureWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.School,
                            contentDescription = null,
                            tint = KaosElectricBlue
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "إعدادات التعلّم عبر اللعب",
                            style = MaterialTheme.typography.titleLarge,
                            color = KaosDeepNavy
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "بنك الأسئلة الحصري: العلوم – ثالث متوسط (${CurriculumBank.totalCount} سؤالاً من النماذج 1–5):",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AcademicTerm.entries.forEach { term ->
                            val selected = term == selectedTerm
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectTerm(term) },
                                label = { Text(term.arabicName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = KaosElectricBlue,
                                    selectedLabelColor = KaosPureWhite
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        GameCatalog.allSubjects.forEach { subject ->
                            val selected = subject in selectedSubjects
                            FilterChip(
                                selected = selected,
                                onClick = { onToggleSubject(subject) },
                                label = { Text("${subject.arabicName} (النماذج 1–5)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = KaosFrostSurface,
                                    selectedLabelColor = KaosRoyalBlue
                                )
                            )
                        }
                    }
                }
            }
        }

        // Global Neves Announcements Feed
        item {
            Card(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = KaosPureWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = KaosGold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "سجل حظ سكن نيفيز الأسطوري",
                            style = MaterialTheme.typography.titleMedium,
                            color = KaosDeepNavy
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (announcements.isEmpty()) {
                        Text(
                            text = "كن أول من يفتح سكن نيفيز الذهبي من صناديق المعركة ليُعلن اسمك لجميع اللاعبين!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        announcements.take(4).forEach { ann ->
                            Surface(
                                color = KaosGold.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Text(
                                    text = ann.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = KaosGoldDark,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("اسم اللاعب في كاوس") },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 24) nameInput = it },
                    label = { Text("اكتب اسمك القتالي") },
                    singleLine = true,
                    modifier = Modifier.testTag("rename_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (nameInput.trim().length >= 2) {
                            onUpdateDisplayName(nameInput.trim())
                            showRenameDialog = false
                        }
                    }
                ) {
                    Text("حفظ")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
private fun StatPill(
    label: String,
    value: String,
    highlight: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = if (highlight) KaosGold.copy(alpha = 0.22f) else KaosPureWhite.copy(alpha = 0.12f),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = if (highlight) KaosGold else KaosPureWhite
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = KaosSkyBlue
            )
        }
    }
}
