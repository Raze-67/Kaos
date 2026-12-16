package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameCatalog
import com.example.model.CharacterId
import com.example.model.PlayerProfile
import com.example.model.PowerCardType
import com.example.model.WeaponRarity
import com.example.ui.theme.KaosCommonSlate
import com.example.ui.theme.KaosDeepNavy
import com.example.ui.theme.KaosElectricBlue
import com.example.ui.theme.KaosEpicMagenta
import com.example.ui.theme.KaosFrostSurface
import com.example.ui.theme.KaosGold
import com.example.ui.theme.KaosGoldDark
import com.example.ui.theme.KaosPureWhite
import com.example.ui.theme.KaosPurpleInfinity
import com.example.ui.theme.KaosRareBlue
import com.example.ui.theme.KaosRoyalBlue
import com.example.ui.theme.KaosSuccess

@Composable
fun ArmoryScreen(
    profile: PlayerProfile,
    onSelectCharacter: (CharacterId) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val selectedCharId = CharacterId.fromId(profile.selectedCharacterId)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = KaosPureWhite,
            contentColor = KaosElectricBlue
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("الشخصيات والسكنات") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("الأسلحة وبطاقات الفزعة") }
            )
        }

        if (selectedTab == 0) {
            LazyColumn(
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
                        Column(modifier = Modifier.padding(16.dp)) {
                            Image(
                                painter = painterResource(id = R.drawable.img_kaos_characters),
                                contentDescription = "شخصيات جزر كاوس",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(165.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "سكن نيفيز الذهبي الأسطوري",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = KaosGold
                                    )
                                    Text(
                                        text = if (profile.nevesSkinUnlocked) {
                                            "مفتوح لحسابك للأبد! كل سلاح تحمله يتحول للون الذهبي الفاخر."
                                        } else {
                                            "لا يُشترى — يُفتح بالحظ الأسطوري من صناديق المعركة فقط!"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = KaosPureWhite
                                    )
                                }
                                Icon(
                                    imageVector = if (profile.nevesSkinUnlocked) Icons.Filled.AutoAwesome else Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = KaosGold,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    }
                }

                item {
                    Card(
                        modifier = Modifier
                            .widthIn(max = 640.dp)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = KaosPureWhite),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "مجسّمات الساحة ثلاثية الأبعاد: الزعيم الآلي وطائرة الإمداد",
                                style = MaterialTheme.typography.titleMedium,
                                color = KaosDeepNavy
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_kaos_mech),
                                    contentDescription = "الزعيم النصراوي الآلي الأعظم",
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(130.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Image(
                                    painter = painterResource(id = R.drawable.img_kaos_jet),
                                    contentDescription = "طائرة الإمداد القتالية في سماء كاوس",
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(130.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                    }
                }

                items(GameCatalog.characters, key = { it.id.id }) { hero ->
                    val isSelected = hero.id == selectedCharId
                    val goldenUnlocked = hero.id.id in profile.goldenCharacters ||
                        profile.totalWins >= 2L || profile.totalCorrectAnswers >= 50L

                    Card(
                        modifier = Modifier
                            .widthIn(max = 640.dp)
                            .fillMaxWidth()
                            .border(
                                width = if (isSelected) 2.5.dp else 0.dp,
                                color = if (isSelected) KaosElectricBlue else Color.Transparent,
                                shape = RoundedCornerShape(20.dp)
                            )
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onSelectCharacter(hero.id) }
                            .testTag("hero_card_${hero.id.id}"),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = KaosPureWhite),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (goldenUnlocked) KaosGold.copy(alpha = 0.2f)
                                                else KaosFrostSurface
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Shield,
                                            contentDescription = null,
                                            tint = if (goldenUnlocked) KaosGoldDark else KaosElectricBlue
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "${hero.arabicName} (${hero.title})",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = KaosDeepNavy
                                        )
                                        Text(
                                            text = hero.styleDescription,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "مختار",
                                        tint = KaosSuccess
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                color = KaosFrostSurface,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "القدرة الخاصة: ${hero.skillTitle}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = KaosRoyalBlue
                                    )
                                    Text(
                                        text = hero.skillDescription,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = KaosDeepNavy
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (goldenUnlocked) "السكن الذهبي مفتوح لهذا البطل!"
                                else "السكن الذهبي: أجب على 50 سؤالاً صحيحاً (${profile.totalCorrectAnswers}/50) أو حقق انتصارين",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (goldenUnlocked) KaosGoldDark else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        modifier = Modifier
                            .widthIn(max = 640.dp)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = KaosDeepNavy)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Image(
                                painter = painterResource(id = R.drawable.img_hilali_shotgun),
                                contentDescription = "شوزن الهلالي",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(165.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "ترسانة كاوس: الأسلحة الطبيعية واللانهائية",
                                style = MaterialTheme.typography.titleMedium,
                                color = KaosPureWhite
                            )
                            Text(
                                text = "أسلحة اللانهاية لا تُستبدل بأقل منها، وسلاح المايندس يسقط من زعيم القلعة الهلالية بطلقة واحدة قاضية ورصاص لا ينتهي!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = KaosPureWhite.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                item {
                    Card(
                        modifier = Modifier
                            .widthIn(max = 640.dp)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = KaosPureWhite),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "نموذج صناديق اللوت في كاوس (3D)",
                                style = MaterialTheme.typography.titleMedium,
                                color = KaosDeepNavy
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Image(
                                painter = painterResource(id = R.drawable.img_kaos_chests_1797305556175),
                                contentDescription = "صناديق اللوت الأزرق والذهبي",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }

                items(GameCatalog.weaponArsenal, key = { it.category.name }) { weapon ->
                    val rarityColor = when (weapon.rarity) {
                        WeaponRarity.COMMON -> KaosCommonSlate
                        WeaponRarity.RARE -> KaosRareBlue
                        WeaponRarity.EPIC -> KaosEpicMagenta
                        WeaponRarity.LEGENDARY -> KaosGoldDark
                        WeaponRarity.INFINITY -> KaosPurpleInfinity
                        WeaponRarity.MYTHIC_BOSS -> KaosGold
                    }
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
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = weapon.category.arabicName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = KaosDeepNavy
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        color = rarityColor.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = weapon.rarity.arabicName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = rarityColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = weapon.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "ضرر ${weapon.damage}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = KaosElectricBlue
                                )
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "بطاقات الفزعة والغش الذكي",
                        style = MaterialTheme.typography.titleMedium,
                        color = KaosDeepNavy,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }

                items(PowerCardType.entries, key = { it.name }) { card ->
                    Card(
                        modifier = Modifier
                            .widthIn(max = 640.dp)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = KaosFrostSurface)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FlashOn,
                                contentDescription = null,
                                tint = KaosElectricBlue
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = card.arabicName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = KaosDeepNavy
                                )
                                Text(
                                    text = card.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = KaosRoyalBlue
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
