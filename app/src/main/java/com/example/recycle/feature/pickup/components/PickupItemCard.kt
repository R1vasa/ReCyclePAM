package com.example.recycle.feature.pickup.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.recycle.core.data.model.PickupStatus
import com.example.recycle.feature.pickup.PickupItem

// Pemilik: Anggota 1
// Item list: foto, kategori, berat (+ estimasi Rp), alamat, tanggal, status chip (FR-F1-02).

private val CardShape = RoundedCornerShape(16.dp)

@Composable
fun PickupItemCard(
    item: PickupItem,
    showRequester: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val r = item.request
    val est = estimateRupiah(item.pricePerUnit, item.unit, r.estimatedWeight)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(Color.White)
            .border(1.dp, Rc.Outline, CardShape)
            .clickable(onClick = onClick)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        RcImage(
            model = r.photoUrl,
            contentDescription = "Foto ${item.displayCategory}",
            modifier = Modifier
                .size(84.dp)
                .clip(RoundedCornerShape(12.dp))
        )
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    item.displayCategory,
                    style = RcText.TitleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                PickupStatusChip(r.status)
            }
            Text(
                buildAnnotatedString {
                    append(kg(r.estimatedWeight))
                    if (est != null && r.status != PickupStatus.DIBATALKAN) {
                        append(" · ")
                        withStyle(SpanStyle(color = Rc.P900, fontWeight = FontWeight.Medium)) {
                            append("±" + rupiah(est))
                        }
                    }
                },
                style = RcText.BodyMedium,
                modifier = Modifier.padding(top = 2.dp)
            )
            if (showRequester && item.requesterName != null) {
                MetaLine(Icons.Outlined.Person, item.requesterName)
            }
            MetaLine(Icons.Outlined.Home, r.pickupAddress)
            MetaLine(Icons.Outlined.CalendarToday, fmtDate(r.createdAt) + "  •  " + item.shortCode)
        }
    }
}

@Composable
private fun MetaLine(icon: ImageVector, text: String) {
    Row(
        modifier = Modifier.padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, null, tint = Rc.Ink3, modifier = Modifier.size(14.dp))
        Text(text, fontSize = 12.sp, color = Rc.Ink3, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun PickupItemCardSkeleton(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(Color.White)
            .border(1.dp, Rc.Outline, CardShape)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Skeleton(Modifier.size(84.dp), RoundedCornerShape(12.dp))
        Column(Modifier.weight(1f).padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row {
                Skeleton(Modifier.width(128.dp).height(16.dp))
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Skeleton(Modifier.width(64.dp).height(20.dp), RoundedCornerShape(50))
                }
            }
            Skeleton(Modifier.width(96.dp).height(12.dp))
            Skeleton(Modifier.width(180.dp).height(12.dp))
            Skeleton(Modifier.width(140.dp).height(12.dp))
        }
    }
}
