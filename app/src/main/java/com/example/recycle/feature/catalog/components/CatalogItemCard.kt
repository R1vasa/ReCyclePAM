package com.example.recycle.feature.catalog.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.recycle.core.data.model.WasteCategory
import com.example.recycle.ui.theme.Dimens
import com.example.recycle.ui.theme.OutlineLight
import com.example.recycle.ui.theme.Primary900
import com.example.recycle.ui.theme.PureWhite
import com.example.recycle.ui.theme.TextPrimary
import com.example.recycle.ui.theme.TextSecondary

// Pemilik: Anggota 3
// Kartu grid: foto, kelompok, nama, harga, satuan, deskripsi singkat.
@Composable
fun CatalogItemCard(
    category: WasteCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, OutlineLight)
    ) {
        CategoryImage(
            imageUrl = category.imageUrl,
            group = category.group,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(CATEGORY_IMAGE_RATIO)
        )
        Column(Modifier.padding(Dimens.Space3)) {
            WasteGroupLabel(category.group)
            Spacer(Modifier.height(Dimens.Space1))
            Text(
                text = category.categoryName,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(Dimens.Space2))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = formatRupiah(category.pricePerUnit.toLong()),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Primary900
                )
                Spacer(Modifier.width(Dimens.Space1))
                Text(
                    text = "/${category.unit}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
            if (!category.description.isNullOrBlank()) {
                Spacer(Modifier.height(Dimens.Space2))
                Text(
                    text = category.description,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                    color = TextSecondary,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Preview(widthDp = 180)
@Composable
private fun PreviewCatalogItemCard() {
    CatalogItemCard(
        category = WasteCategory(
            id = "1",
            categoryName = "Botol PET Bening",
            wasteGroup = "Plastik",
            pricePerUnit = 4500,
            unit = "kg",
            description = "Botol air mineral dan minuman ringan berbahan PET bening."
        ),
        onClick = {}
    )
}
