package com.example.bookblock.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bookblock.data.Dates
import com.example.bookblock.data.Loan
import com.example.bookblock.ui.theme.SerifNums

@Composable
private fun urgencyColor(days: Int): Color = when {
    days < 0 -> MaterialTheme.colorScheme.error
    days <= 3 -> MaterialTheme.colorScheme.tertiary
    else -> MaterialTheme.colorScheme.secondary
}

private fun daysLabel(days: Int): String = when {
    days < 0 -> "逾期 ${-days} 天"
    days == 0 -> "今天到期"
    else -> "还剩 $days 天"
}

@Composable
fun ActiveTab(
    loans: List<Loan>,
    offsets: List<Int>,
    onAdd: () -> Unit,
    onReturn: (Loan) -> Unit,
    onRenew: (Loan) -> Unit,
    onClick: (Loan) -> Unit
) {
    if (loans.isEmpty()) {
        EmptyState(
            title = "还没有在借的书",
            subtitle = "记下书名和到期日，到期前几天就会提醒你 —— 不用再靠脑子记。",
            actionText = "记第一本",
            onAction = onAdd
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { NextDueHero(loans.first(), offsets) }
        item { Spacer(Modifier.height(2.dp)) }
        item { SectionLabel("在借", "${loans.size} 本") }
        items(loans, key = { it.id }) { loan ->
            LoanCard(loan = loan, onReturn = onReturn, onRenew = onRenew, onClick = onClick)
        }
        item {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "记录只保存在这台手机里 · 卸载即清空",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun NextDueHero(loan: Loan, offsets: List<Int>) {
    val cs = MaterialTheme.colorScheme
    val days = loan.daysLeft()
    val accent = urgencyColor(days)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(start = 22.dp, end = 18.dp, top = 22.dp, bottom = 22.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Eyebrow("下一次提醒")
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "《${loan.title}》",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 26.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${Dates.formatShort(loan.dueAt)} · 上午 9:00",
                    fontSize = 12.sp,
                    color = cs.onSurfaceVariant
                )
                if (loan.library.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = loan.library,
                        fontSize = 12.sp,
                        color = cs.onSurfaceVariant.copy(alpha = 0.75f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (offsets.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = offsets.sortedDescending().joinToString(" · ") { offset ->
                            if (offset == 0) "当天" else "提前 $offset 天"
                        },
                        fontSize = 11.sp,
                        color = cs.onSurfaceVariant.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(16.dp))
            DaysRing(
                progress = (days / 30f),
                accent = accent,
                dayText = if (days < 0) "${-days}" else "$days",
                caption = when {
                    days < 0 -> "逾期"
                    days == 0 -> "今天"
                    else -> "天"
                },
                ringSize = 92.dp
            )
        }
    }
}

@Composable
private fun LoanCard(
    loan: Loan,
    onReturn: (Loan) -> Unit,
    onRenew: (Loan) -> Unit,
    onClick: (Loan) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val days = loan.daysLeft()
    val accent = urgencyColor(days)
    val meta = buildList {
        add("到期 ${Dates.formatShort(loan.dueAt)}")
        if (loan.library.isNotBlank()) add(loan.library)
    }.joinToString(" · ")

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick(loan) },
        shape = MaterialTheme.shapes.medium,
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.55f))
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(
                        Brush.verticalGradient(
                            listOf(accent, accent.copy(alpha = 0.25f))
                        )
                    )
            )
            Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "《${loan.title}》",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 24.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(5.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = meta,
                                fontSize = 12.sp,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (loan.note.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = loan.note,
                                fontSize = 12.sp,
                                color = cs.onSurfaceVariant.copy(alpha = 0.8f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = daysLabel(days),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accent
                    )
                }

                Spacer(Modifier.height(16.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryPill(
                        text = "已还",
                        modifier = Modifier.weight(1f),
                        containerColor = cs.secondary,
                        contentColor = cs.onSecondary
                    ) { onReturn(loan) }
                    GhostPill(
                        text = "续借 30 天",
                        modifier = Modifier.weight(1f)
                    ) { onRenew(loan) }
                }
            }
        }
    }
}

@Composable
fun HistoryTab(
    loans: List<Loan>,
    onRestore: (Loan) -> Unit,
    onDelete: (Loan) -> Unit
) {
    if (loans.isEmpty()) {
        EmptyState(
            title = "还没有归还记录",
            subtitle = "把书还掉、在首页点「已还」，记录就会收在这里，随时可以恢复。"
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { SectionLabel("已归还", "${loans.size} 条") }
        items(loans, key = { it.id }) { loan ->
            HistoryRow(loan = loan, onRestore = onRestore, onDelete = onDelete)
        }
    }
}

@Composable
private fun HistoryRow(loan: Loan, onRestore: (Loan) -> Unit, onDelete: (Loan) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 10.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(cs.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text("✓", fontSize = 14.sp, color = cs.onSecondaryContainer)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "《${loan.title}》",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                val returned = loan.returnedAt?.let { Dates.formatShort(it) } ?: ""
                Text(
                    text = "到期 ${Dates.formatShort(loan.dueAt)} · 已还 $returned",
                    fontSize = 11.5.sp,
                    color = cs.onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "恢复为在借",
                        fontSize = 12.sp,
                        color = cs.secondary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onRestore(loan) }
                    )
                    Text(
                        text = "删除",
                        fontSize = 12.sp,
                        color = cs.onSurfaceVariant.copy(alpha = 0.8f),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onDelete(loan) }
                    )
                }
            }
        }
    }
}
