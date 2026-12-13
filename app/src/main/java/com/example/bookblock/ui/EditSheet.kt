package com.example.bookblock.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bookblock.data.Dates
import com.example.bookblock.data.Loan

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoanEditSheet(
    loan: Loan?,
    onDismiss: () -> Unit,
    onSave: (Loan) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    var title by remember { mutableStateOf(loan?.title ?: "") }
    var library by remember { mutableStateOf(loan?.library ?: "") }
    var note by remember { mutableStateOf(loan?.note ?: "") }
    var dueAt by remember { mutableStateOf(loan?.dueAt ?: Dates.defaultDue()) }
    var borrowedAt by remember { mutableStateOf(loan?.borrowedAt) }
    var pickerTarget by remember { mutableStateOf<String?>(null) }
    var showTitleError by remember { mutableStateOf(false) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = cs.outlineVariant) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Eyebrow(if (loan == null) "新记录" else "编辑")
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (loan == null) "记一本新书" else "编辑记录",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "按设置里的档位，在到期前自动提醒你。",
                        fontSize = 12.sp,
                        color = cs.onSurfaceVariant
                    )
                }
                Text(
                    text = "✕",
                    fontSize = 16.sp,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier
                        .clickable { onDismiss() }
                        .padding(6.dp)
                )
            }

            Spacer(Modifier.height(22.dp))

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    showTitleError = false
                },
                label = { Text("书名") },
                placeholder = { Text("例如：线性代数") },
                singleLine = true,
                isError = showTitleError,
                supportingText = if (showTitleError) {
                    { Text("书名不能为空") }
                } else null,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DateField(
                    label = "到期日",
                    value = Dates.formatShort(dueAt),
                    modifier = Modifier.weight(1f)
                ) { pickerTarget = "due" }
                DateField(
                    label = "借阅日（选填）",
                    value = borrowedAt?.let { Dates.formatShort(it) } ?: "未填写",
                    muted = borrowedAt == null,
                    modifier = Modifier.weight(1f)
                ) { pickerTarget = "borrowed" }
            }
            if (borrowedAt != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "清除借阅日期",
                    fontSize = 11.sp,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier
                        .clickable { borrowedAt = null }
                        .padding(vertical = 4.dp)
                )
            }

            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = library,
                onValueChange = { library = it },
                label = { Text("图书馆 / 借阅处（选填）") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("备注（选填）") },
                minLines = 2,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(20.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .background(cs.primary, RoundedCornerShape(16.dp))
                    .clickable {
                        if (title.isBlank()) {
                            showTitleError = true
                        } else {
                            onSave(
                                Loan(
                                    id = loan?.id ?: 0L,
                                    title = title.trim(),
                                    library = library.trim(),
                                    note = note.trim(),
                                    borrowedAt = borrowedAt,
                                    dueAt = dueAt,
                                    returnedAt = loan?.returnedAt,
                                    createdAt = loan?.createdAt ?: System.currentTimeMillis()
                                )
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "保存",
                    color = cs.onPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (onDelete != null) {
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clickable { onDelete() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "删除这条记录",
                        color = cs.error,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }

    pickerTarget?.let { target ->
        DayPickerDialog(
            initial = if (target == "due") dueAt else (borrowedAt ?: Dates.today()),
            onDismiss = { pickerTarget = null },
            onPick = { picked ->
                pickerTarget = null
                if (target == "due") dueAt = picked else borrowedAt = picked
            }
        )
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
)

@Composable
private fun DateField(
    label: String,
    value: String,
    muted: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .border(1.dp, cs.outlineVariant, shape)
            .background(cs.surfaceContainerLow, shape)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(label, fontSize = 11.sp, color = cs.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = if (muted) cs.onSurfaceVariant.copy(alpha = 0.7f) else cs.onSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DayPickerDialog(initial: Long, onDismiss: () -> Unit, onPick: (Long) -> Unit) {
    val state = rememberDatePickerState(initialSelectedDateMillis = Dates.toPickerMillis(initial))
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let { onPick(Dates.fromPickerMillis(it)) } ?: onDismiss()
                }
            ) { Text("确定") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    ) {
        DatePicker(state = state)
    }
}

@Composable
fun AddOffsetDialog(onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    var text by remember { mutableStateOf("7") }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text("添加提醒档位", fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
        },
        text = {
            Column {
                Text(
                    text = "到期日之前多少天提醒？可填 1–60。",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { input -> text = input.filter { it.isDigit() }.take(2) },
                    singleLine = true,
                    label = { Text("提前天数") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val days = text.toIntOrNull()
                    if (days != null && days in 1..60) onConfirm(days)
                }
            ) { Text("添加") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}
