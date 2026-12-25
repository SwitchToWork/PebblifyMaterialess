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
import app.exteraless.appearance.AppearanceConfig

/**
 * COUI-версия экрана оформления: те же настройки, что в OpenExteraAppearanceActivity,
 * но на компонентах ColorOS 17.
 */
class CouiAppearanceActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CouiTheme {
                CouiAppearanceScreen()
            }
        }
    }
}

@Composable
private fun CouiAppearanceScreen() {
    var m3Bar by remember { mutableStateOf(AppearanceConfig.newNavigationBarStyle()) }
    var m3Header by remember { mutableStateOf(AppearanceConfig.newChatHeaderStyle()) }
    var m3List by remember { mutableStateOf(AppearanceConfig.m3ListItems()) }
    var reachability by remember { mutableStateOf(AppearanceConfig.oneHandedReachability()) }

    Scaffold(
        topBar = { TopAppBar(title = { Text(text = "Appearance", kind = CouiTextKind.TopBar) }) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().consumeWindowInsets(padding),
            contentPadding = padding,
        ) {
            item {
                Group(title = "Material 3") {
                    Item {
                        Text(text = "M3 navigation bar", kind = CouiTextKind.ItemTitle)
                        Switch(checked = m3Bar, onCheckedChange = {
                            m3Bar = it
                            AppearanceConfig.newNavigationBarStyle.setConfigBool(it)
                        })
                    }
                    Item {
                        Text(text = "M3 chat header", kind = CouiTextKind.ItemTitle)
                        Switch(checked = m3Header, onCheckedChange = {
                            m3Header = it
                            AppearanceConfig.newChatHeaderStyle.setConfigBool(it)
                        })
                    }
                    Item {
                        Text(text = "M3 list items", kind = CouiTextKind.ItemTitle)
                        Switch(checked = m3List, onCheckedChange = {
                            m3List = it
                            AppearanceConfig.m3ListItems.setConfigBool(it)
                        })
                    }
                }
            }
            item {
                Group(title = "One-handed") {
                    Item {
                        Text(text = "Reachability gesture", kind = CouiTextKind.ItemTitle)
                        Switch(checked = reachability, onCheckedChange = {
                            reachability = it
                            AppearanceConfig.oneHandedReachability.setConfigBool(it)
                        })
                    }
                }
            }
        }
    }
}
