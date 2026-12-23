package com.mavka.magicstudiesapp.presentation.theme.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mavka.magicstudiesapp.R
import com.mavka.magicstudiesapp.presentation.theme.ui.MagicStudiesAppTheme

enum class MagicPriority {
    URGENT,
    NORMAL,
    LOW
}
@Composable
fun MagicPriorityBadge(priority: MagicPriority, modifier: Modifier = Modifier) {

    val (color, icon, label) = when (priority) {
        MagicPriority.URGENT -> Triple(
            MaterialTheme.colorScheme.error,
            Icons.Default.LocalFireDepartment,
            stringResource(R.string.urgent)
        )

        MagicPriority.NORMAL -> Triple(
            MaterialTheme.colorScheme.outlineVariant,
            Icons.Default.Flag,
            stringResource(R.string.normal)
        )

        MagicPriority.LOW -> Triple(
            MaterialTheme.colorScheme.primary,
            Icons.Default.Remove,
            stringResource(R.string.low)
        )
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(dimensionResource(R.dimen.padding_small)))
            .background(color.copy(alpha = 0.2f))
            .padding(
                horizontal = dimensionResource(R.dimen.padding_small),
                vertical = dimensionResource(R.dimen.padding_extra_tiny)
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_tiny))
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(dimensionResource(R.dimen.icon_size_extra_small)),
            tint = color
        )
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = color
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun MagicPriorityBadgePreview() {
    MagicStudiesAppTheme {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MagicPriorityBadge(priority = MagicPriority.URGENT)
            MagicPriorityBadge(priority = MagicPriority.NORMAL)
            MagicPriorityBadge(priority = MagicPriority.LOW)
        }
    }
}
