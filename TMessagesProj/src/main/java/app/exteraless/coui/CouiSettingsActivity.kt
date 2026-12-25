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
import androidx.compose.ui.platform.LocalContext
import com.itos.coui.layout.Group
import com.itos.coui.layout.Item
import com.itos.coui.layout.Scaffold
import com.itos.coui.switch.Switch
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import com.itos.coui.topappbar.TopAppBar

/**
 * Первый экран на COUI (ColorOS 17). Показывает связку CouiTheme + Scaffold +
 * TopAppBar + Group/Item/Switch — каркас для дальнейшего переноса настроек.
 */
class CouiSettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CouiTheme {
                CouiSettingsScreen()
            }
        }
    }
}

@Composable
private fun CouiSettingsScreen() {
    val context = LocalContext.current
    var reachability by remember { mutableStateOf(true) }
    var haptics by remember { mutableStateOf(true) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text(text = "COUI", kind = CouiTextKind.TopBar) })
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().consumeWindowInsets(padding),
            contentPadding = padding,
        ) {
            item {
                Group(title = "Screens") {
                    Item(onClick = {
                        context.startActivity(android.content.Intent(context, CouiAppearanceActivity::class.java))
                    }) {
                        Text(text = "Appearance", kind = CouiTextKind.ItemTitle)
                    }
                    Item(onClick = {
                        context.startActivity(android.content.Intent(context, CouiGeneralActivity::class.java))
                    }) {
                        Text(text = "General", kind = CouiTextKind.ItemTitle)
                    }
                }
            }
            item {
                Group(title = "Interaction") {
                    Item {
                        Text(text = "One-handed reachability", kind = CouiTextKind.ItemTitle)
                        Switch(checked = reachability, onCheckedChange = { reachability = it })
                    }
                    Item {
                        Text(text = "Haptic feedback", kind = CouiTextKind.ItemTitle)
                        Switch(checked = haptics, onCheckedChange = { haptics = it })
                    }
                }
            }
        }
    }
}
