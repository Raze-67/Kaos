package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GameCatalog
import com.example.model.AcademicSubject
import com.example.model.AcademicTerm
import com.example.model.CharacterId
import com.example.model.MatchRoom
import com.example.ui.theme.KaosDeepNavy
import com.example.ui.theme.KaosElectricBlue
import com.example.ui.theme.KaosFrostSurface
import com.example.ui.theme.KaosGold
import com.example.ui.theme.KaosPureWhite
import com.example.ui.theme.KaosRoyalBlue
import com.example.ui.theme.KaosSuccess
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LobbyScreen(
    currentUserId: String,
    activeRoom: MatchRoom?,
    waitingRoomsState: UiState<List<MatchRoom>>,
    selectedSubjects: List<AcademicSubject>,
    selectedTerm: AcademicTerm,
    isBusy: Boolean,
    onToggleSubject: (AcademicSubject) -> Unit,
    onSelectTerm: (AcademicTerm) -> Unit,
    onCreateRoom: (Long) -> Unit,
    onJoinRoom: (String) -> Unit,
    onSyncHostSettings: (Long) -> Unit,
    onHostStartMatch: () -> Unit,
    onLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    var joinCodeInput by remember { mutableStateOf("") }
    var maxPlayers by remember { mutableLongStateOf(8L) }
    val clipboard = LocalClipboardManager.current

    if (activeRoom != null) {
        val isHost = activeRoom.hostId == currentUserId
        val members = activeRoom.parsedMembers()

        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = KaosDeepNavy)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "غرفة كاوس: ${activeRoom.roomCode}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = KaosPureWhite
                                )
                                Text(
                                    text = if (isHost) "أنت الهوست (تتحكم في الإعدادات وبدء المعركة)" else "بانتظار إعلان الهوست (${activeRoom.hostName}) لبدء المعركة",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = KaosGold
                                )
                            }
                            IconButton(
                                onClick = { clipboard.setText(AnnotatedString(activeRoom.roomCode)) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "نسخ رمز الغرفة",
                                    tint = KaosPureWhite
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                color = KaosPureWhite.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = activeRoom.term,
                                    color = KaosPureWhite,
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                color = KaosPureWhite.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "اللاعبون: ${members.size} / ${activeRoom.maxPlayers}",
                                    color = KaosPureWhite,
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "المواد: ${activeRoom.subjects.joinToString(" • ")}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = KaosPureWhite.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            if (isHost) {
                item {
                    Card(
                        modifier = Modifier
                            .widthIn(max = 640.dp)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = KaosPureWhite)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "إعدادات الهوست للأسئلة",
                                style = MaterialTheme.typography.titleMedium,
                                color = KaosDeepNavy
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AcademicTerm.entries.forEach { term ->
                                    FilterChip(
                                        selected = term == selectedTerm,
                                        onClick = { onSelectTerm(term) },
                                        label = { Text(term.arabicName) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                GameCatalog.allSubjects.forEach { subject ->
                                    FilterChip(
                                        selected = subject in selectedSubjects,
                                        onClick = { onToggleSubject(subject) },
                                        label = { Text("${subject.arabicName} (النماذج 1–5)") }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { onSyncHostSettings(maxPlayers) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("تحديث إعدادات الغرفة للجميع")
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "اللاعبون في اللوبي (${members.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = KaosDeepNavy
                )
            }

            items(members, key = { it.uid }) { member ->
                val hero = GameCatalog.characterById(CharacterId.fromId(member.characterId))
                Card(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = KaosPureWhite)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = member.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = KaosDeepNavy
                                )
                                if (member.uid == activeRoom.hostId) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        color = KaosElectricBlue.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "هوست",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = KaosElectricBlue,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = hero.arabicName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (member.nevesUnlocked) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "سكن نيفيز",
                                tint = KaosGold
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (isHost) {
                        Button(
                            onClick = onHostStartMatch,
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("host_start_match_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = KaosSuccess)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إعلان بدء المعركة")
                        }
                    }
                    OutlinedButton(
                        onClick = onLeaveRoom,
                        modifier = Modifier
                            .weight(if (isHost) 0.7f else 1f)
                            .height(54.dp)
                            .testTag("leave_room_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Filled.ExitToApp, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("مغادرة الغرفة")
                    }
                }
            }
        }
        return
    }

    // No active room: Create or Join UI
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Create Room (Host)
        item {
            Card(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = KaosPureWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "إنشاء غرفة جديدة (الهوست)",
                        style = MaterialTheme.typography.titleLarge,
                        color = KaosDeepNavy
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "اختر الفصل الدراسي وأقصى عدد للاعبين، ثم أعلن بدء الجيم (بنك العلوم: النماذج 1–5).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(4L, 8L, 12L).forEach { count ->
                            FilterChip(
                                selected = maxPlayers == count,
                                onClick = { maxPlayers = count },
                                label = { Text("$count لاعبين") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = KaosElectricBlue,
                                    selectedLabelColor = KaosPureWhite
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AcademicTerm.entries.forEach { term ->
                            FilterChip(
                                selected = term == selectedTerm,
                                onClick = { onSelectTerm(term) },
                                label = { Text(term.arabicName) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        GameCatalog.allSubjects.forEach { subject ->
                            FilterChip(
                                selected = subject in selectedSubjects,
                                onClick = { onToggleSubject(subject) },
                                label = { Text("${subject.arabicName} (النماذج 1–5)") }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { onCreateRoom(maxPlayers) },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("create_room_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = KaosElectricBlue)
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = KaosPureWhite,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إنشاء غرفة جديدة", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Join by Room Code
        item {
            Card(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = KaosPureWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "انضمام برمز الغرفة",
                        style = MaterialTheme.typography.titleMedium,
                        color = KaosDeepNavy
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = joinCodeInput,
                            onValueChange = { joinCodeInput = it.uppercase() },
                            placeholder = { Text("KAOS-4829") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("room_code_input")
                        )
                        Button(
                            onClick = { onJoinRoom(joinCodeInput) },
                            enabled = joinCodeInput.isNotBlank() && !isBusy,
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("join_room_code_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("دخول")
                        }
                    }
                }
            }
        }

        // Open Waiting Rooms List
        item {
            Text(
                text = "الغرف المتاحة الآن",
                style = MaterialTheme.typography.titleMedium,
                color = KaosDeepNavy
            )
        }

        when (waitingRoomsState) {
            UiState.Loading -> item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item {
                Text(
                    text = waitingRoomsState.message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            is UiState.Success -> {
                if (waitingRoomsState.data.isEmpty()) {
                    item {
                        Surface(
                            color = KaosFrostSurface,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .widthIn(max = 640.dp)
                                .fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Groups,
                                    contentDescription = null,
                                    tint = KaosRoyalBlue
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "لا توجد غرف مفتوحة حالياً — أنشئ غرفتك وادعُ أصدقاءك!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = KaosDeepNavy
                                )
                            }
                        }
                    }
                } else {
                    items(waitingRoomsState.data, key = { it.roomCode }) { room ->
                        Card(
                            modifier = Modifier
                                .widthIn(max = 640.dp)
                                .fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = KaosPureWhite)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${room.roomCode} • ${room.hostName}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = KaosDeepNavy
                                    )
                                    Text(
                                        text = "${room.term} • ${room.subjects.joinToString("، ")}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "اللاعبون: ${room.memberUids.size} / ${room.maxPlayers}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KaosElectricBlue
                                    )
                                }
                                Button(
                                    onClick = { onJoinRoom(room.roomCode) },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("انضمام")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
