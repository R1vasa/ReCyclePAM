package com.example.recycle.feature.pickup.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.recycle.core.data.model.PickupStatus

// Pemilik: Anggota 1
// Chip/Status: warna + ikon + label (Design System bagian 8: status tidak hanya dibedakan warna).
@Composable
fun PickupStatusChip(status: String, large: Boolean = false) {
    val (bg, fg, icon) = when (status) {
        PickupStatus.DIJEMPUT -> Triple(Rc.Info, Rc.InfoInk, Icons.Filled.LocalShipping)
        PickupStatus.SELESAI -> Triple(Rc.SGreen, Rc.P900, Icons.Filled.CheckCircle)
        PickupStatus.DIBATALKAN -> Triple(Rc.Neutral, Rc.Ink2, Icons.Filled.Block)
        else -> Triple(Rc.Amber, Rc.AmberInk, Icons.Filled.Schedule)
    }
    Row(
        modifier = Modifier
            .height(if (large) 32.dp else 24.dp)
            .clip(CircleShape)
            .background(bg)
            .then(if (status == PickupStatus.SELESAI) Modifier.border(1.dp, Rc.P200, CircleShape) else Modifier)
            .padding(horizontal = if (large) 12.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(if (large) 18.dp else 14.dp))
        Text(
            PickupStatus.label(status),
            color = fg,
            fontSize = if (large) 14.sp else 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
