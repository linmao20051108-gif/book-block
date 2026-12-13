package com.example.bookblock

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import com.example.bookblock.alarm.ReminderScheduler
import com.example.bookblock.data.Dates
import com.example.bookblock.data.Loan
import com.example.bookblock.notify.Notifier
import com.example.bookblock.ui.theme.BookBlockTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    /** 每次回到前台就 +1，用来重新核对通知/精确闹钟权限是否被用户改过 */
    private val resumeTick = mutableIntStateOf(0)

    override fun onResume() {
        super.onResume()
        resumeTick.intValue++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Notifier.ensureChannel(this)
        setContent {
            BookBlockTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AppRoot(onResumeTick = resumeTick.intValue)
                }
            }
        }
    }

    companion object {
        const val EXTRA_FROM_REMINDER = "from_reminder"
    }
}

@Composable
private fun AppRoot(onResumeTick: Int) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var loans by remember { mutableStateOf<List<Loan>>(emptyList()) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var tab by remember { mutableIntStateOf(0) }
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Loan?>(null) }
    var notifAllowed by remember { mutableStateOf(true) }
    var exactAllowed by remember { mutableStateOf(true) }
    var offsets by remember { mutableStateOf(BookBlockApp.prefs.offsets) }
    var sound by remember { mutableStateOf(BookBlockApp.prefs.soundEnabled) }
    var vibrate by remember { mutableStateOf(BookBlockApp.prefs.vibrateEnabled) }

    fun requestReload() {
        reloadKey++
    }

    fun reschedule() {
        scope.launch(Dispatchers.IO) {
            ReminderScheduler.scheduleAll(context)
            withContext(Dispatchers.Main) { requestReload() }
        }
    }

    val notifPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> notifAllowed = granted }

    LaunchedEffect(reloadKey, onResumeTick) {
        loans = withContext(Dispatchers.IO) { BookBlockApp.store.all() }
        notifAllowed = NotificationManagerCompat.from(context).areNotificationsEnabled()
        exactAllowed = !ReminderScheduler.needsExactPermission(context)
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifAllowed) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val activeLoans = remember(loans) { loans.filter { !it.isReturned }.sortedBy { it.dueAt } }
    val historyLoans = remember(loans) { loans.filter { it.isReturned }.sortedByDescending { it.returnedAt } }

    Scaffold(
        floatingActionButton = {
            if (tab == 0) {
                ExtendedFloatingActionButton(
                    onClick = { adding = true },
                    text = { Text("记一本") },
                    icon = { Text("＋", fontSize = 18.sp) }
                )
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Text(
                text = "还书提醒",
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp,
                modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 8.dp)
            )
            PrimaryTabRow(selectedTabIndex = tab) {
                listOf("进行中", "历史", "设置").forEachIndexed { index, label ->
                    Tab(selected = tab == index, onClick = { tab = index }, text = { Text(label) })
                }
            }

            when (tab) {
                0 -> ActiveTab(
                    loans = activeLoans,
                    onReturn = { loan ->
                        scope.launch(Dispatchers.IO) {
                            BookBlockApp.store.markReturned(loan.id, System.currentTimeMillis())
                            ReminderScheduler.cancelFor(context.applicationContext, loan.id)
                            ReminderScheduler.scheduleAll(context.applicationContext)
                            withContext(Dispatchers.Main) { requestReload() }
                        }
                    },
                    onRenew = { loan ->
                        scope.launch(Dispatchers.IO) {
                            val base = if (loan.dueAt < Dates.today()) Dates.today() else loan.dueAt
                            BookBlockApp.store.rescheduleDue(loan.id, Dates.plusDays(base, 30))
                            ReminderScheduler.scheduleAll(context.applicationContext)
                            withContext(Dispatchers.Main) { requestReload() }
                        }
                    },
                    onClick = { editing = it }
                )

                1 -> HistoryTab(
                    loans = historyLoans,
                    onRestore = { loan ->
                        scope.launch(Dispatchers.IO) {
                            BookBlockApp.store.markActive(loan.id)
                            ReminderScheduler.scheduleAll(context.applicationContext)
                            withContext(Dispatchers.Main) { requestReload() }
                        }
                    },
                    onDelete = { loan ->
                        scope.launch(Dispatchers.IO) {
                            BookBlockApp.store.delete(loan.id)
                            ReminderScheduler.cancelFor(context.applicationContext, loan.id)
                            withContext(Dispatchers.Main) { requestReload() }
                        }
                    }
                )

                else -> SettingsTab(
                    offsets = offsets,
                    sound = sound,
                    vibrate = vibrate,
                    notifAllowed = notifAllowed,
                    exactAllowed = exactAllowed,
                    onOffsetsChange = { newValue ->
                        offsets = newValue
                        BookBlockApp.prefs.offsets = newValue
                        reschedule()
                    },
                    onSoundChange = { newValue ->
                        sound = newValue
                        BookBlockApp.prefs.soundEnabled = newValue
                    },
                    onVibrateChange = { newValue ->
                        vibrate = newValue
                        BookBlockApp.prefs.vibrateEnabled = newValue
                    },
                    onOpenNotificationSettings = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifAllowed) {
                            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            openNotificationSettings(context)
                        }
                    },
                    onOpenExactAlarmSettings = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                )
                            }
                        }
                    },
                    onTestReminder = { ReminderScheduler.scheduleTest(context.applicationContext) }
                )
            }
        }
    }

    if (adding) {
        LoanEditDialog(
            loan = null,
            onDismiss = { adding = false },
            onSave = { draft ->
                scope.launch(Dispatchers.IO) {
                    BookBlockApp.store.insert(draft)
                    ReminderScheduler.scheduleAll(context.applicationContext)
                    withContext(Dispatchers.Main) {
                        adding = false
                        requestReload()
                    }
                }
            }
        )
    }

    editing?.let { current ->
        LoanEditDialog(
            loan = current,
            onDismiss = { editing = null },
            onSave = { draft ->
                scope.launch(Dispatchers.IO) {
                    BookBlockApp.store.update(draft)
                    ReminderScheduler.scheduleAll(context.applicationContext)
                    withContext(Dispatchers.Main) {
                        editing = null
                        requestReload()
                    }
                }
            },
            onDelete = {
                scope.launch(Dispatchers.IO) {
                    BookBlockApp.store.delete(current.id)
                    ReminderScheduler.cancelFor(context.applicationContext, current.id)
                    withContext(Dispatchers.Main) {
                        editing = null
                        requestReload()
                    }
                }
            }
        )
    }
}

private fun openNotificationSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }
}

@Composable
private fun ActiveTab(
    loans: List<Loan>,
    onReturn: (Loan) -> Unit,
    onRenew: (Loan) -> Unit,
    onClick: (Loan) -> Unit
) {
    if (loans.isEmpty()) {
        EmptyHint("还没有在借的书。点右下角「记一本」开始。")
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(loans, key = { it.id }) { loan ->
            LoanCard(loan = loan, onReturn = onReturn, onRenew = onRenew, onClick = onClick)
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
    val days = loan.daysLeft()
    val accent = when {
        days <= 0 -> MaterialTheme.colorScheme.error
        days <= 3 -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }
    val label = when {
        days < 0 -> "逾期 ${-days} 天"
        days == 0 -> "今天到期"
        else -> "还剩 $days 天"
    }

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick(loan) }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "《${loan.title}》",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Surface(color = accent.copy(alpha = 0.12f), shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = label,
                        color = accent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            val meta = buildList {
                add("到期 ${Dates.formatDate(loan.dueAt)}")
                if (loan.library.isNotBlank()) add(loan.library)
                loan.borrowedAt?.let { add("借于 ${Dates.formatShort(it)}") }
            }.joinToString(" · ")
            Text(text = meta, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

            if (loan.note.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(text = loan.note, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onReturn(loan) }, modifier = Modifier.weight(1f)) {
                    Text("已还")
                }
                TextButton(onClick = { onRenew(loan) }, modifier = Modifier.weight(1f)) {
                    Text("续借 30 天")
                }
            }
        }
    }
}

@Composable
private fun HistoryTab(
    loans: List<Loan>,
    onRestore: (Loan) -> Unit,
    onDelete: (Loan) -> Unit
) {
    if (loans.isEmpty()) {
        EmptyHint("还没有归还记录。")
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(loans, key = { it.id }) { loan ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("《${loan.title}》", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(4.dp))
                    val returned = loan.returnedAt?.let { Dates.formatDate(it) } ?: ""
                    Text(
                        text = "到期 ${Dates.formatDate(loan.dueAt)} · 已还 $returned",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row {
                        TextButton(onClick = { onRestore(loan) }) { Text("恢复为在借") }
                        TextButton(onClick = { onDelete(loan) }) { Text("删除") }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsTab(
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
    onTestReminder: () -> Unit
) {
    var showAddOffset by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        if (!notifAllowed || !exactAllowed) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("提醒可能不会响", fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    if (!notifAllowed) {
                        Text("通知权限被关闭了，提醒发不出来。", fontSize = 14.sp)
                        TextButton(onClick = onOpenNotificationSettings) { Text("去开启通知") }
                    }
                    if (!exactAllowed) {
                        Text("没有精确闹钟授权，提醒时间会不准。", fontSize = 14.sp)
                        TextButton(onClick = onOpenExactAlarmSettings) { Text("去开启精确闹钟") }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        Text("提醒档位", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        Spacer(Modifier.height(4.dp))
        Text(
            "到期日当天上午 9:00 触发，按下面的提前天数各响一次。",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))

        offsets.sortedDescending().forEach { offset ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (offset == 0) "到期当天" else "提前 $offset 天",
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = { onOffsetsChange(offsets - offset) },
                    enabled = offsets.size > 1
                ) { Text("移除") }
            }
        }
        TextButton(onClick = { showAddOffset = true }) { Text("＋ 添加一个档位") }

        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

        Text("提醒方式", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("响铃", modifier = Modifier.weight(1f))
            Switch(checked = sound, onCheckedChange = onSoundChange)
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("震动", modifier = Modifier.weight(1f))
            Switch(checked = vibrate, onCheckedChange = onVibrateChange)
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

        Text("提醒自检", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        Spacer(Modifier.height(4.dp))
        Text(
            "不确定会不会响？点下面这条，5 秒后走同一条通道发一条测试通知。",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        androidx.compose.material3.OutlinedButton(onClick = onTestReminder) {
            Text("现在测试一条提醒（5 秒后）")
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

        Text(
            "只在本机保存数据，不上传云端。卸载应用会清空记录。",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))
    }

    if (showAddOffset) {
        AddOffsetDialog(
            onDismiss = { showAddOffset = false },
            onConfirm = { days ->
                showAddOffset = false
                if (days !in offsets) onOffsetsChange(offsets + days)
            }
        )
    }
}

@Composable
private fun AddOffsetDialog(onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    var text by remember { mutableStateOf("7") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("添加提醒档位") },
        text = {
            Column {
                Text("到期日前多少天提醒？（1–60 天）")
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { input -> text = input.filter { it.isDigit() }.take(2) },
                    singleLine = true,
                    label = { Text("提前天数") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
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

@Composable
private fun EmptyHint(text: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = text,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(32.dp)
        )
    }
}

@Composable
private fun LoanEditDialog(
    loan: Loan?,
    onDismiss: () -> Unit,
    onSave: (Loan) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var title by remember { mutableStateOf(loan?.title ?: "") }
    var library by remember { mutableStateOf(loan?.library ?: "") }
    var note by remember { mutableStateOf(loan?.note ?: "") }
    var dueAt by remember { mutableStateOf(loan?.dueAt ?: Dates.defaultDue()) }
    var borrowedAt by remember { mutableStateOf(loan?.borrowedAt) }
    var pickerTarget by remember { mutableStateOf<String?>(null) }
    var titleError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (loan == null) "记一本新书" else "编辑记录") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        titleError = false
                    },
                    label = { Text("书名") },
                    singleLine = true,
                    isError = titleError,
                    supportingText = { if (titleError) Text("书名不能为空") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("到期日", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(Dates.formatLong(dueAt), fontSize = 15.sp)
                    }
                    TextButton(onClick = { pickerTarget = "due" }) { Text("选择") }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("借阅日期（选填）", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            borrowedAt?.let { Dates.formatLong(it) } ?: "未填写",
                            fontSize = 15.sp
                        )
                    }
                    TextButton(onClick = { pickerTarget = "borrowed" }) { Text("选择") }
                    if (borrowedAt != null) {
                        TextButton(onClick = { borrowedAt = null }) { Text("清除") }
                    }
                }

                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = library,
                    onValueChange = { library = it },
                    label = { Text("图书馆 / 借阅处（选填）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("备注（选填）") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (title.isBlank()) {
                        titleError = true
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
                }
            ) { Text("保存") }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("删除", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text("取消") }
            }
        }
    )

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DayPickerDialog(
    initial: Long,
    onDismiss: () -> Unit,
    onPick: (Long) -> Unit
) {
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
