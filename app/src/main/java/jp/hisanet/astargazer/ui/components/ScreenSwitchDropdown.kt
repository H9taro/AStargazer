package jp.hisanet.astargazer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import jp.hisanet.astargazer.ui.MainMenuTab

@Suppress("UNUSED_PARAMETER")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenSwitchDropdown(
    selectedTab: MainMenuTab,
    onTabSelected: (MainMenuTab) -> Unit,
    isCamera2BurstActive: Boolean,
    isIntervalActive: Boolean,
    isSetupCompleted: Boolean,
    isIntervalCompleted: Boolean,
    hasExistingIntervalFiles: Boolean,
    onCancelSetup: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            color = Color(0xFF2C2C2C),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(text = "画面", color = Color.LightGray, fontSize = 9.sp)
                    Text(
                        text = selectedTab.label,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            }
        }

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(Color(0xFF1E1E1E))
        ) {
            MainMenuTab.entries.forEach { tab ->
                val enabled = !isCamera2BurstActive && !isIntervalActive && when (tab) {
                    MainMenuTab.SETUP -> true
                    MainMenuTab.INTERVAL -> isSetupCompleted
                    MainMenuTab.FOCUS_SETUP -> true
                    MainMenuTab.SAVE -> true
                }

                DropdownMenuItem(
                    text = {
                        Text(
                            text = tab.label,
                            color = if (tab == selectedTab) Color(0xFF1E88E5) else if (enabled) Color.White else Color.Gray,
                            fontWeight = if (tab == selectedTab) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    enabled = enabled,
                    onClick = {
                        onTabSelected(tab)
                        expanded = false
                        if (tab == MainMenuTab.SETUP) {
                            onCancelSetup()
                        }
                    }
                )
            }
        }
    }
}
