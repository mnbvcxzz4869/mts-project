package com.medical.dosely.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.medical.dosely.ui.theme.DoselyColors
import com.medical.dosely.ui.theme.DoselyShapes
import com.medical.dosely.ui.theme.DoselyTheme
import com.medical.dosely.ui.theme.DoselyTypography

enum class DoselyDestination (
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    Home("home", "Home", Icons.Outlined.Home),
    Calendar("calendar", "Calendar", Icons.Outlined.CalendarMonth),
    Scanner("scanner", "Scanner", Icons.Outlined.DocumentScanner),
    Stock("stock", "Stock", Icons.Outlined.Inventory2),
    Profile("profile", "Profile", Icons.Outlined.Person)
}

@Composable
fun DoselyBottomNavBar(
    current: DoselyDestination,
    onNavigate: (DoselyDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .navigationBarsPadding()
            .padding(
                start = 12.dp,
                end = 12.dp,
                top = 10.dp,
                bottom = 14.dp
            )
            .fillMaxWidth()
            .shadow(
                elevation = 3.dp,
                shape = RoundedCornerShape(32.dp),
                ambientColor = DoselyColors.PrimaryText80,
                spotColor = DoselyColors.PrimaryText80
            )
            .background(
                DoselyColors.Neutral,
                RoundedCornerShape(32.dp)
            )
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(Modifier.width(0.dp))

        DoselyDestination.entries.forEach { destination ->
            val tint = if (destination == current) DoselyColors.Secondary else DoselyColors.PrimaryText

            Column(
                modifier = Modifier
                    .clip(DoselyShapes.chip)
                    .clickable(role = Role.Tab) { onNavigate(destination) }
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = destination.icon,
                    contentDescription = destination.label,
                    tint = tint,
                    modifier = Modifier
                        .size(28.dp)
                )

                Text(
                    text = destination.label,
                    style = DoselyTypography.labelSmall,
                    color = tint
                )
            }
        }

        Spacer(Modifier.width(0.dp))
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFEFCFBA, name = "Bottom Nav Bar")
@Composable
private fun DoselyBottomNavBarPreview() {
    DoselyTheme {
        DoselyBottomNavBar(
            current = DoselyDestination.Home,
            onNavigate = {}
        )
    }
}