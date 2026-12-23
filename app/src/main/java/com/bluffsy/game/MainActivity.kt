package com.bluffsy.game

import android.Manifest
import android.content.Intent
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bluffsy.game.data.Store
import com.bluffsy.game.ui.AppState
import com.bluffsy.game.ui.Ask
import com.bluffsy.game.ui.BluffsyTheme
import com.bluffsy.game.ui.CustomEditScreen
import com.bluffsy.game.ui.CustomScreen
import com.bluffsy.game.ui.GuessScreen
import com.bluffsy.game.ui.HistoryScreen
import com.bluffsy.game.ui.HomeScreen
import com.bluffsy.game.ui.HowScreen
import com.bluffsy.game.ui.IceBlue
import com.bluffsy.game.ui.Ic
import com.bluffsy.game.ui.MidnightNavy
import com.bluffsy.game.ui.ModesScreen
import com.bluffsy.game.ui.ResultScreen
import com.bluffsy.game.ui.RevealScreen
import com.bluffsy.game.ui.RoundScreen
import com.bluffsy.game.ui.Screen
import com.bluffsy.game.ui.SettingsScreen
import com.bluffsy.game.ui.SetupScreen
import com.bluffsy.game.ui.VoteScreen
import com.bluffsy.game.ui.pal
import com.bluffsy.game.util.Feedback
import com.bluffsy.game.util.Nudge
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private var fx: Feedback? = null
    private var state: AppState? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 29) window.decorView.isForceDarkAllowed = false
        val store = Store(this)
        val startDark = when (store.theme) {
            "light" -> false
            "dark" -> true
            else -> (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                android.content.res.Configuration.UI_MODE_NIGHT_YES
        }
        val clear = android.graphics.Color.TRANSPARENT
        val bars = if (startDark) SystemBarStyle.dark(clear) else SystemBarStyle.light(clear, clear)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        window.setBackgroundDrawable(ColorDrawable((if (startDark) MidnightNavy else IceBlue).bg.toArgb()))
        val feedback = Feedback(this).also { fx = it }
        val s = AppState(this, store, feedback).also { state = it }
        if (s.nudge) Nudge.schedule(this)
        openPick(intent)
        setContent { App(s, this) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openPick(intent)
    }

    /** Tapping the evening nudge opens setup with tonight's category picked (unless a game is running). */
    private fun openPick(intent: Intent?) {
        val id = intent?.getStringExtra(Nudge.EXTRA_PICK) ?: return
        val s = state ?: return
        if (s.screen.inGame) return
        if (s.categories().any { it.id == id }) { s.onlyCat(id); s.go(Screen.SETUP) }
        intent.removeExtra(Nudge.EXTRA_PICK)
    }

    override fun onDestroy() {
        fx?.release()
        super.onDestroy()
    }
}

@Composable
fun App(s: AppState, activity: ComponentActivity) {
    val dark = when (s.theme) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }
    val palette = if (dark) MidnightNavy else IceBlue

    LaunchedEffect(dark) {
        val clear = android.graphics.Color.TRANSPARENT
        val style = if (dark) SystemBarStyle.dark(clear) else SystemBarStyle.light(clear, clear)
        activity.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        activity.window.setBackgroundDrawable(ColorDrawable(palette.bg.toArgb()))
    }

    // Keep the screen awake while the phone is being passed around.
    val view = LocalView.current
    val awake = s.screen.inGame
    DisposableEffect(awake) {
        view.keepScreenOn = awake
        onDispose { view.keepScreenOn = false }
    }

    val notify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) { s.changeNudge(true); s.toast = "Done. See you at 7 pm." }
        else { s.declineNudge(); s.toast = "No problem. You can turn it on in Settings later." }
    }
    val askNudge: () -> Unit = {
        if (Build.VERSION.SDK_INT >= 33 && !Nudge.canPost(activity)) notify.launch(Manifest.permission.POST_NOTIFICATIONS)
        else { s.changeNudge(true); s.toast = "Done. See you at 7 pm." }
    }

    BackHandler(enabled = s.screen != Screen.HOME) {
        when (s.screen) {
            Screen.REVEAL, Screen.ROUND, Screen.VOTE, Screen.GUESS -> s.confirmLeave = true
            Screen.RESULT -> { s.round = null; s.go(Screen.HOME) }
            Screen.CUSTOM_EDIT -> s.go(Screen.CUSTOM)
            else -> s.go(Screen.HOME)
        }
    }

    BluffsyTheme(palette, s.textScale) {
        Box(Modifier.fillMaxSize().background(palette.bg).imePadding()) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxWidth().let { if (s.screen.tab) it else it.navigationBarsPadding() }) {
                    when (s.screen) {
                        Screen.HOME -> HomeScreen(s)
                        Screen.HISTORY -> HistoryScreen(s)
                        Screen.SETTINGS -> SettingsScreen(s, askNudge)
                        Screen.SETUP -> SetupScreen(s)
                        Screen.MODES -> ModesScreen(s)
                        Screen.HOW -> HowScreen(s)
                        Screen.CUSTOM -> CustomScreen(s)
                        Screen.CUSTOM_EDIT -> CustomEditScreen(s)
                        Screen.REVEAL -> RevealScreen(s)
                        Screen.ROUND -> RoundScreen(s)
                        Screen.VOTE -> VoteScreen(s)
                        Screen.GUESS -> GuessScreen(s)
                        Screen.RESULT -> ResultScreen(s, dark, askNudge)
                    }
                }
                if (s.screen.tab) BottomNav(s)
            }
            ToastHost(s, Modifier.align(Alignment.BottomCenter).padding(bottom = 110.dp))
        }
        if (s.confirmLeave) {
            Ask("Leave this round?", "Nobody gets points for it.", "Leave", no = "Keep playing", onYes = { s.leaveGame() }) { s.confirmLeave = false }
        }
    }
}

@Composable
private fun BottomNav(s: AppState) {
    val p = pal()
    val items = listOf(Triple(Screen.HOME, "Home", Ic.home), Triple(Screen.HISTORY, "History", Ic.clock), Triple(Screen.SETTINGS, "Settings", Ic.gear))
    Column(Modifier.fillMaxWidth().background(p.card)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.line))
        Row(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars).padding(horizontal = 10.dp, vertical = 6.dp)) {
            items.forEach { (screen, label, icon) ->
                val on = s.screen == screen
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable { s.go(screen) }.padding(vertical = 6.dp)
                        .semantics { contentDescription = label },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier.clip(RoundedCornerShape(12.dp)).background(if (on) p.ice else p.card).padding(horizontal = 18.dp, vertical = 4.dp),
                    ) { Icon(icon, null, tint = if (on) p.ink else p.mute, modifier = Modifier.size(24.dp)) }
                    Spacer(Modifier.height(2.dp))
                    Text(label, style = MaterialTheme.typography.labelMedium, color = if (on) p.ink else p.mute)
                }
            }
        }
    }
}

@Composable
private fun ToastHost(s: AppState, modifier: Modifier) {
    val p = pal()
    val msg = s.toast
    var last by remember { mutableStateOf("") }
    if (msg != null) last = msg
    LaunchedEffect(msg) {
        if (msg != null) {
            delay(3000)
            if (s.toast == msg) s.toast = null
        }
    }
    AnimatedVisibility(msg != null, modifier = modifier, enter = fadeIn(), exit = fadeOut()) {
        Box(Modifier.padding(horizontal = 24.dp).clip(RoundedCornerShape(14.dp)).background(p.ink).clickable { s.toast = null }.padding(horizontal = 18.dp, vertical = 12.dp)) {
            Text(last, color = p.bg, style = MaterialTheme.typography.titleMedium)
        }
    }
}
