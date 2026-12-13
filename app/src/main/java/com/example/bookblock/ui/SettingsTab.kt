package com.example.bookblock.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsTab(
    offsets: List<Int>,
    sound: Boolean,
    vibrate: Boolean,
    notifAllowed: Boolean,
    exactAllowed: Boolean,
    onOffsetsChange: (List<Int>) -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onVibrateChange: (Boolean) -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onTestReminder: () -> Unit,
    onAddOffsetRequest: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 32.dp)
    ) {
        if (!notifAllowed || !exactAllowed) {
            WarningCard(
                notifAllowed = notifAllowed,
                exactAllowed = exactAllowed,
                onOpenNotificationSettings = onOpenNotificationSettings,
                onOpenExactAlarmSettings = onOpenExactAlarmSettings
            )
            Spacer(Modifier.height(22.dp))
        }

        SectionLabel("提醒档位")
        Spacer(Modifier.height(8.dp))
        SettingCard {
            Text(
                text = "到期日当天上午 9:00 触发，下面每个档位各响一次。",
                fontSize = 12.5.sp,
                lineHeight = 19.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                offsets.sortedDescending().forEach { offset ->
                    OffsetChip(
                        offset = offset,
                        removable = offsets.size > 1,
                        onRemove = { onOffsetsChange(offsets - offset) }
                    )
                }
                AddChip(onClick = onAddOffsetRequest)
            }
        }

        Spacer(Modifier.height(22.dp))
        SectionLabel("提醒方式")
        Spacer(Modifier.height(8.dp))
        SettingCard {
            SettingToggle(
                title = "响铃",
                subtitle = "用系统的通知提示音",
                checked = sound,
                onCheckedChange = onSoundChange
            )
            Hairline()
            SettingToggle(
                title = "震动",
                subtitle = "响铃之外再震一下",
                checked = vibrate,
                onCheckedChange = onVibrateChange
            )
        }

        Spacer(Modifier.height(22.dp))
        SectionLabel("提醒自检")
        Spacer(Modifier.height(8.dp))
        SettingCard {
            Text(
                text = "不确定权限和声音是否真的通了？点下面这条，5 秒后走与真实提醒完全相同的一条通道，发一条测试通知。",
                fontSize = 12.5.sp,
                lineHeight = 19.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))
            GhostPill(
                text = "现在发一条测试提醒 · 5 秒后",
                modifier = Modifier.fillMaxWidth(),
                contentColor = MaterialTheme.colorScheme.primary
            ) { onTestReminder() }
        }

        Spacer(Modifier.height(26.dp))
        Text(
            text = "记录只保存在本机数据库，不上传、不联网。卸载应用即清空。",
            fontSize = 11.sp,
            lineHeight = 17.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

@Composable
private fun WarningCard(
    notifAllowed: Boolean,
    exactAllowed: Boolean,
    onOpenNotificationSettings: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = cs.errorContainer,
        border = BorderStroke(1.dp, cs.error.copy(alpha = 0.25f))
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(cs.error)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "提醒可能不会响",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.onErrorContainer
                )
            }
            if (!notifAllowed) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "通知权限被关掉了，提醒发不出来。",
                    fontSize = 12.5.sp,
                    color = cs.onErrorContainer
                )
                Spacer(Modifier.height(6.dp))
                InlineAction("去开启通知", cs.error, onOpenNotificationSettings)
            }
            if (!exactAllowed) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "没有精确闹钟授权，提醒时间会不准。",
                    fontSize = 12.5.sp,
                    color = cs.onErrorContainer
                )
                Spacer(Modifier.height(6.dp))
                InlineAction("去开启精确闹钟", cs.error, onOpenExactAlarmSettings)
            }
        }
    }
}

@Composable
private fun InlineAction(text: String, color: Color, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.12f)
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = color,
            modifier = Modifier
                .clickable { onClick() }
                .padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun OffsetChip(offset: Int, removable: Boolean, onRemove: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = cs.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (offset == 0) "到期当天" else "提前 $offset 天",
                fontSize = 13.sp,
                color = cs.onSurface
            )
            if (removable) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "×",
                    fontSize = 13.sp,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onRemove() }
                )
            }
        }
    }
}

@Composable
private fun AddChip(onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .clickable { onClick() }
            .background(cs.primary.copy(alpha = 0.06f))
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = "＋ 添加档位",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = cs.primary
        )
    }
}

@Composable
private fun SettingToggle(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = MaterialTheme.colorScheme.secondary,
                checkedThumbColor = Color.White,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                uncheckedThumbColor = MaterialTheme.colorScheme.outline
            )
        )
    }
}

@Composable
private fun Hairline() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    )
}
