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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import com.example.bookblock.alarm.ReminderScheduler
import com.example.bookblock.data.Dates
import com.example.bookblock.data.Loan
import com.example.bookblock.notify.Notifier
import com.example.bookblock.ui.ActiveTab
import com.example.bookblock.ui.AddOffsetDialog
import com.example.bookblock.ui.Eyebrow
import com.example.bookblock.ui.HistoryTab
import com.example.bookblock.ui.LoanEditSheet
import com.example.bookblock.ui.SegmentTabs
import com.example.bookblock.ui.SettingsTab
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
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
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
    var loaded by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var tab by remember { mutableIntStateOf(0) }
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Loan?>(null) }
    var showAddOffset by remember { mutableStateOf(false) }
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
        loaded = true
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
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (tab == 0 && activeLoans.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = { adding = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(18.dp),
                    icon = {
                        Text("＋", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    },
                    text = {
                        Text("记一本", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            AppHeader(activeCount = activeLoans.size)
            SegmentTabs(
                selected = tab,
                labels = listOf("在借", "历史", "设置"),
                onSelect = { tab = it }
            )
            Spacer(Modifier.height(6.dp))

            Box(modifier = Modifier.fillMaxSize()) {
                when (tab) {
                    0 -> if (loaded) ActiveTab(
                        loans = activeLoans,
                        offsets = offsets,
                        onAdd = { adding = true },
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

                    1 -> if (loaded) HistoryTab(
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
                        onTestReminder = { ReminderScheduler.scheduleTest(context.applicationContext) },
                        onAddOffsetRequest = { showAddOffset = true }
                    )
                }
            }
        }
    }

    if (adding) {
        LoanEditSheet(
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
        LoanEditSheet(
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

    if (showAddOffset) {
        AddOffsetDialog(
            onDismiss = { showAddOffset = false },
            onConfirm = { days ->
                showAddOffset = false
                if (days !in offsets) {
                    val updated = offsets + days
                    offsets = updated
                    BookBlockApp.prefs.offsets = updated
                    reschedule()
                }
            }
        )
    }
}

@Composable
private fun AppHeader(activeCount: Int) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "还书提醒",
                    fontSize = 31.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.8).sp
                )
                Spacer(Modifier.height(5.dp))
                Eyebrow("BOOK BLOCK · 本机借阅台账")
            }
            if (activeCount > 0) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cs.secondaryContainer
                ) {
                    Text(
                        text = "$activeCount 本在借",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = cs.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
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
