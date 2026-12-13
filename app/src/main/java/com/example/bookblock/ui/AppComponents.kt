package com.example.bookblock.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bookblock.ui.theme.SerifNums

/** 顶部三段式切换：白色药丸在轨道里滑动，不是 Material 的 TabRow */
@Composable
fun SegmentTabs(selected: Int, labels: List<String>, onSelect: (Int) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val dark = isSystemInDarkTheme()
    // 深色模式下选中药丸要「亮一点」，浅色模式下要「白一点」
    val pillColor = if (dark) cs.surfaceContainerHighest else cs.surface
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .height(46.dp)
            .background(cs.surfaceContainerHigh, RoundedCornerShape(16.dp))
            .padding(4.dp)
    ) {
        val tabWidth = maxWidth / labels.size
        val offsetX by animateDpAsState(
            targetValue = tabWidth * selected,
            animationSpec = tween(280),
            label = "tab"
        )
        Box(
            Modifier
                .offset(x = offsetX)
                .width(tabWidth)
                .fillMaxHeight()
                .background(pillColor, RoundedCornerShape(12.dp))
        )
        Row(Modifier.fillMaxSize()) {
            labels.forEachIndexed { index, label ->
                val isSelected = index == selected
                val color by animateColorAsState(
                    targetValue = if (isSelected) cs.onSurface else cs.onSurfaceVariant,
                    animationSpec = tween(280),
                    label = "tabColor"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = color,
                        fontSize = 14.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

/** 主按钮：实心药丸 */
@Composable
fun PrimaryPill(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(containerColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = contentColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** 次按钮：只有发丝描边 */
@Composable
fun GhostPill(
    text: String,
    modifier: Modifier = Modifier,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(13.dp)
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(shape)
            .border(1.dp, contentColor.copy(alpha = 0.28f), shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = contentColor, fontSize = 13.sp)
    }
}

/** 小标签：全大写、宽字距 */
@Composable
fun Eyebrow(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(
        text = text.uppercase(),
        fontSize = 10.sp,
        letterSpacing = 1.8.sp,
        fontWeight = FontWeight.Medium,
        color = color
    )
}

@Composable
fun SectionLabel(title: String, trailing: String? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 12.sp,
            letterSpacing = 1.2.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.weight(1f))
        if (trailing != null) {
            Text(
                text = trailing,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            )
        }
    }
}

/** 剩余天数环：轨道 + 进度弧 + 中间衬线数字 */
@Composable
fun DaysRing(
    progress: Float,
    accent: Color,
    dayText: String,
    caption: String,
    ringSize: Dp = 88.dp
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(700),
        label = "ring"
    )
    val track = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    Box(modifier = Modifier.size(ringSize), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 8.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = track,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            if (animated > 0f) {
                drawArc(
                    color = accent,
                    startAngle = -90f,
                    sweepAngle = 360f * animated,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = dayText,
                fontFamily = SerifNums,
                fontSize = 27.sp,
                fontWeight = FontWeight.SemiBold,
                color = accent
            )
            Text(
                text = caption,
                fontSize = 9.sp,
                letterSpacing = 0.6.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** 空状态：手绘书堆插画 */
@Composable
fun EmptyState(
    title: String,
    subtitle: String,
    actionText: String? = null,
    onAction: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        BooksArt(Modifier.size(148.dp))
        Spacer(Modifier.height(28.dp))
        Text(title, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(
            text = subtitle,
            fontSize = 13.sp,
            lineHeight = 21.sp,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (actionText != null) {
            Spacer(Modifier.height(22.dp))
            PrimaryPill(text = actionText, modifier = Modifier.width(168.dp), onClick = onAction)
        }
    }
}

@Composable
private fun BooksArt(modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val shelfY = h * 0.80f
        val bookH = h * 0.155f
        val radius = CornerRadius(9.dp.toPx(), 9.dp.toPx())
        val spineW = 11.dp.toPx()

        drawLine(
            color = cs.outlineVariant,
            start = Offset(w * 0.05f, shelfY),
            end = Offset(w * 0.95f, shelfY),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )

        val tones = listOf(
            cs.primary.copy(alpha = 0.88f),
            cs.secondary.copy(alpha = 0.82f),
            cs.tertiary.copy(alpha = 0.85f)
        )
        var baseY = shelfY
        tones.forEachIndexed { index, tone ->
            val left = w * (0.12f + 0.05f * index)
            val right = w * (0.88f - 0.07f * index)
            val top = baseY - bookH
            drawRoundRect(
                color = tone,
                topLeft = Offset(left, top),
                size = Size(right - left, bookH),
                cornerRadius = radius
            )
            // 书脊：靠左的一条深色带
            drawRoundRect(
                color = lerp(tone, Color.Black, 0.28f),
                topLeft = Offset(left, top),
                size = Size(spineW, bookH),
                cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx())
            )
            // 页边的两道白线
            drawLine(
                color = Color.White.copy(alpha = 0.55f),
                start = Offset(right - 46.dp.toPx(), top + bookH * 0.38f),
                end = Offset(right - 16.dp.toPx(), top + bookH * 0.38f),
                strokeWidth = 1.8.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White.copy(alpha = 0.35f),
                start = Offset(right - 46.dp.toPx(), top + bookH * 0.62f),
                end = Offset(right - 28.dp.toPx(), top + bookH * 0.62f),
                strokeWidth = 1.8.dp.toPx(),
                cap = StrokeCap.Round
            )
            baseY = top - 7.dp.toPx()
        }

        drawCircle(
            color = cs.primary.copy(alpha = 0.10f),
            radius = w * 0.11f,
            center = Offset(w * 0.80f, h * 0.20f)
        )
        drawCircle(
            color = cs.primary.copy(alpha = 0.45f),
            radius = w * 0.052f,
            center = Offset(w * 0.80f, h * 0.20f)
        )
    }
}

/** 统一的分组卡片外壳 */
@Composable
fun SettingCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) { content() }
    }
}
