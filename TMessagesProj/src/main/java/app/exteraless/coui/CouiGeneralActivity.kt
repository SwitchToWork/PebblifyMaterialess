package app.exteraless.coui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.itos.coui.layout.Group
import com.itos.coui.layout.Item
import com.itos.coui.layout.Scaffold
import com.itos.coui.switch.Switch
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import com.itos.coui.topappbar.TopAppBar
import tw.nekomimi.nekogram.NekoConfig
import xyz.nextalone.nagram.NaConfig

/** COUI-версия общих настроек: флаги те же, что в OpenExteraGeneralActivity. */
class CouiGeneralActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CouiTheme {
                CouiGeneralScreen()
            }
        }
    }
}

@Composable
private fun CouiGeneralScreen() {
    var showSeconds by remember { mutableStateOf(NekoConfig.showSeconds.Bool()) }
    var noRounding by remember { mutableStateOf(NekoConfig.disableNumberRounding.Bool()) }
    var zalgo by remember { mutableStateOf(NaConfig.zalgoFilter.Bool()) }
    var vibration by remember { mutableStateOf(!NekoConfig.disableVibration.Bool()) }

    Scaffold(
        topBar = { TopAppBar(title = { Text(text = "General", kind = CouiTextKind.TopBar) }) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().consumeWindowInsets(padding),
            contentPadding = padding,
        ) {
            item {
                Group(title = "Messages") {
                    Item {
                        Text(text = "Show seconds", kind = CouiTextKind.ItemTitle)
                        Switch(checked = showSeconds, onCheckedChange = {
                            showSeconds = it
                            NekoConfig.showSeconds.setConfigBool(it)
                        })
                    }
                    Item {
                        Text(text = "Disable number rounding", kind = CouiTextKind.ItemTitle)
                        Switch(checked = noRounding, onCheckedChange = {
                            noRounding = it
                            NekoConfig.disableNumberRounding.setConfigBool(it)
                        })
                    }
                    Item {
                        Text(text = "Zalgo filter", kind = CouiTextKind.ItemTitle)
                        Switch(checked = zalgo, onCheckedChange = {
                            zalgo = it
                            NaConfig.zalgoFilter.setConfigBool(it)
                        })
                    }
                }
            }
            item {
                Group(title = "Feedback") {
                    Item {
                        Text(text = "In-app vibration", kind = CouiTextKind.ItemTitle)
                        Switch(checked = vibration, onCheckedChange = {
                            vibration = it
                            NekoConfig.disableVibration.setConfigBool(!it)
                        })
                    }
                }
            }
        }
    }
}
