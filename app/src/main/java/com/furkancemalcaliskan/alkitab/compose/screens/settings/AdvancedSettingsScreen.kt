import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.furkancemalcaliskan.alkitab.R
import com.furkancemalcaliskan.alkitab.compose.components.common.AppBar
import com.furkancemalcaliskan.alkitab.compose.components.common.SwitchItem
import com.furkancemalcaliskan.alkitab.compose.components.settings.SettingsItem
import com.furkancemalcaliskan.alkitab.compose.navigation.SettingRoutes
import com.furkancemalcaliskan.alkitab.compose.screens.settings.LocalSettingsNavController
import com.furkancemalcaliskan.alkitab.compose.utils.preferences.AppPreferences
import kotlinx.coroutines.launch

@Composable
fun AdvancedSettingsScreen() {
    val navController = LocalSettingsNavController.current
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        topBar = { AppBar(title = stringResource(R.string.advanced_settings)) }
    ) { paddingValues ->
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxHeight()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 150.dp),
        ) {
            SettingsItem(
                title = R.string.appLogs,
                icon = R.drawable.dr_icon_bug,
                subtitle = R.string.crashLogs,
            ) {
                navController.navigate(SettingRoutes.APP_LOGS)
            }

            SwitchItem(
                title = R.string.developer_mode,
                subtitle = R.string.developer_mode_description,
                checked = AppPreferences.observeDeveloperModeEnabled(),
            ) {
                coroutineScope.launch {
                    AppPreferences.setDeveloperModeEnabled(it)
                }
            }
        }
    }
}
