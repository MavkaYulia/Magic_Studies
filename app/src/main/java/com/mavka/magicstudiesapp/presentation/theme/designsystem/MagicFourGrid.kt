package com.mavka.magicstudiesapp.presentation.theme.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Adjust
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mavka.magicstudiesapp.R
import com.mavka.magicstudiesapp.presentation.theme.ui.MagicStudiesAppTheme

data class MagicCardData(
    val icon: ImageVector,
    val value: String,
    val label: String
)

@Composable
fun MagicFourGrid(
    itemTopRight: MagicCardData,
    itemTopLeft: MagicCardData,
    itemBotRight: MagicCardData,
    itemBotLeft: MagicCardData,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium))
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium))) {

            MagicStatCard(
                icon = itemTopRight.icon,
                value = itemTopRight.value,
                label = itemTopRight.label,
                modifier = Modifier.weight(1f)
            )

            MagicStatCard(
                icon = itemTopLeft.icon,
                value = itemTopLeft.value,
                label = itemTopLeft.label,
                modifier = Modifier.weight(1f)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium))) {
            MagicStatCard(
                icon = itemBotRight.icon,
                value = itemBotRight.value,
                label = itemBotRight.label,
                modifier = Modifier.weight(1f)
            )

            MagicStatCard(
                icon = itemBotLeft.icon,
                value = itemBotLeft.value,
                label = itemBotLeft.label,
                modifier = Modifier.weight(1f)
            )
        }
    }
}


@Composable
private fun MagicStatCard(
    icon: ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        shape = MaterialTheme.shapes.extraLarge,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.padding(dimensionResource(R.dimen.padding_medium))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(dimensionResource(R.dimen.icon_size_medium))
            )
            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.spacing_medium)))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MagicFourGridPreview() {
    MagicStudiesAppTheme {
        MagicFourGrid(
            itemTopRight = MagicCardData(Icons.Default.Adjust, value = "4", label = "test"),
            itemTopLeft = MagicCardData(Icons.Default.Adjust, value = "4", label = "test"),
            itemBotRight = MagicCardData(Icons.Default.Adjust, value = "4", label = "test"),
            itemBotLeft = MagicCardData(Icons.Default.Adjust, value = "4", label = "test"),
        )
    }
}
