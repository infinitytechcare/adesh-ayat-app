package com.adeshayat.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.TextStyle
import com.adeshayat.app.data.bn
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adeshayat.app.ARABIC_RECITERS
import com.adeshayat.app.PlayOrder
import com.adeshayat.app.TRANSLATION_AUDIOS
import com.adeshayat.app.audio.AudioSource
import com.adeshayat.app.PlayerViewModel
import com.adeshayat.app.CategoryStyle
import com.adeshayat.app.RepeatSetting

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(vm: PlayerViewModel, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showReciters by remember { mutableStateOf(false) }
    if (showReciters) {
        ReciterDialog(vm) { showReciters = false }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Cream,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp)
        ) {
            Text(
                text = "সেটিংস",
                fontFamily = HindSiliguri,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = Emerald800,
            )
            Spacer(Modifier.height(14.dp))

            // ---- বাংলা অনুবাদ ----
            SettingsCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { vm.updateShowBangla(!vm.showBangla) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "বাংলা অনুবাদ দেখান",
                            fontFamily = HindSiliguri,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp,
                            color = Ink,
                        )
                        Text(
                            "আয়াতের নিচে পূর্ণ অনুবাদ (ড. আবু বকর যাকারিয়া)",
                            fontFamily = HindSiliguri,
                            fontSize = 13.sp,
                            color = Muted,
                        )
                    }
                    Switch(
                        checked = vm.showBangla,
                        onCheckedChange = { vm.updateShowBangla(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Emerald700,
                        ),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            SectionLabel("প্রতিটি আয়াতে কী বাজবে")
            SettingsCard {
                for (order in PlayOrder.values()) {
                    OptionRow(
                        title = order.label,
                        subtitle = when (order) {
                            PlayOrder.ARABIC_ONLY -> "শুধু ক্বারীর তেলাওয়াত"
                            PlayOrder.ARABIC_THEN_TRANSLATION -> "আরবি শেষ হলে নিচে বেছে নেওয়া অনুবাদের অডিও"
                            PlayOrder.TRANSLATION_ONLY -> "আরবি ছাড়া শুধু অনুবাদের অডিও"
                        },
                        selected = vm.playOrder == order,
                        onClick = { vm.updatePlayOrder(order) },
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            SectionLabel("আরবি ক্বারী (${ARABIC_RECITERS.size.bn()} জন)")
            SettingsCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showReciters = true }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = Emerald700)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(vm.reciter.label, fontFamily = HindSiliguri, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Emerald800)
                        Text(vm.reciter.info, fontFamily = HindSiliguri, fontSize = 12.sp, color = Muted, maxLines = 1)
                        Text("চাপ দিয়ে অন্য ক্বারী বেছে নিন", fontFamily = HindSiliguri, fontSize = 12.sp, color = Emerald700, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Emerald700)
                }
            }

            Spacer(Modifier.height(14.dp))
            SectionLabel("অনুবাদের অডিও")
            SettingsCard {
                for (src in TRANSLATION_AUDIOS) {
                    OptionRow(
                        title = src.label,
                        subtitle = when (src) {
                            AudioSource.URDU -> "everyayah.com · প্রতিটি আয়াতের উর্দু অনুবাদ"
                            else -> "পূর্ণ বাংলা অনুবাদ (ড. আবু বকর যাকারিয়া)"
                        },
                        selected = vm.translationAudio == src,
                        onClick = { vm.updateTranslationAudio(src) },
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            SectionLabel("রিপিট")
            SettingsCard {
                for (mode in RepeatSetting.values()) {
                    OptionRow(
                        title = mode.short,
                        subtitle = mode.label,
                        selected = vm.repeatMode == mode,
                        onClick = { vm.updateRepeatMode(mode) },
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            SectionLabel("বিষয় দেখানোর ধরন")
            SettingsCard {
                for (style in CategoryStyle.values()) {
                    OptionRow(
                        title = if (style == CategoryStyle.CHIPS) "বাটন" else "ড্রপডাউন",
                        subtitle = style.label,
                        selected = vm.categoryStyle == style,
                        onClick = { vm.updateCategoryStyle(style) },
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = "নতুন অডিও সেটিং পরের আয়াত থেকে কার্যকর হবে। প্লেয়ারের রিপিট চিপ চেপেও মোড বদলানো যায়।",
                fontFamily = HindSiliguri,
                fontSize = 12.sp,
                color = Muted,
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        fontFamily = HindSiliguri,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        color = Emerald700,
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        content()
    }
}

@Composable
private fun OptionRow(title: String, subtitle: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(selectedColor = Emerald700),
        )
        Spacer(Modifier.width(6.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                fontFamily = HindSiliguri,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = 15.sp,
                color = if (selected) Emerald800 else Ink,
            )
            Text(subtitle, fontFamily = HindSiliguri, fontSize = 12.sp, color = Muted)
        }
    }
}

/** সব ক্বারীর তালিকা — নাম লিখে খোঁজা যায় */
@Composable
private fun ReciterDialog(vm: PlayerViewModel, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val list = ARABIC_RECITERS.filter { query.isBlank() || it.label.contains(query.trim()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Cream,
        title = {
            Text("আরবি ক্বারী বেছে নিন", fontFamily = HindSiliguri, fontWeight = FontWeight.Bold, color = Emerald800)
        },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text("নাম লিখে খুঁজুন", fontFamily = HindSiliguri) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = Emerald700) },
                    shape = RoundedCornerShape(50),
                    textStyle = TextStyle(fontFamily = HindSiliguri, fontSize = 15.sp, color = Ink),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = Emerald700,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(list, key = { it.name }) { src ->
                        OptionRow(
                            title = src.label,
                            subtitle = src.info,
                            selected = vm.reciter == src,
                            onClick = { vm.updateReciter(src); onDismiss() },
                        )
                    }
                }
                Text(
                    "কিছু ক্বারীর সব আয়াতের অডিও সাইটে নেই — না পেলে সেই আয়াত বাদ দিয়ে পরেরটা বাজবে।",
                    fontFamily = HindSiliguri, fontSize = 11.sp, color = Muted,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("বন্ধ", fontFamily = HindSiliguri, color = Emerald700) }
        },
    )
}
