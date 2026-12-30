package tn.pharmaciesdegarde.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import tn.pharmaciesdegarde.R

private val OFFLINE_BG = Color(0xFFFFF8E1)
private val OFFLINE_BORDER = Color(0xFFF59E0B)
private val OFFLINE_INK = Color(0xFF92400E)

@Composable
fun OfflineBanner(
    cachedAt: Long?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val timeLabel = remember(cachedAt) {
        cachedAt?.let {
            SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(it))
        }
    }

    Row(
        modifier
            .fillMaxWidth()
            .background(OFFLINE_BG, RoundedCornerShape(14.dp))
            .border(1.dp, OFFLINE_BORDER.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Default.CloudOff,
            contentDescription = null,
            tint = OFFLINE_INK,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.mode_hors_connexion),
                color = OFFLINE_INK,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                if (timeLabel != null) stringResource(R.string.donnees_en_cache_a, timeLabel)
                else stringResource(R.string.donnees_en_cache),
                color = OFFLINE_INK.copy(alpha = 0.85f),
                fontSize = 11.sp
            )
        }
        TextButton(
            onClick = onRetry,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(
                stringResource(R.string.reessayer),
                color = OFFLINE_INK,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
