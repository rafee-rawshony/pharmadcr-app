package com.pharmadcr.app.ui.stock

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pharmadcr.app.data.local.db.GiftItemEntity
import com.pharmadcr.app.data.local.db.ProductEntity
import com.pharmadcr.app.data.local.db.SampleStockEntity

private data class SampleStockDisplayItem(
    val productId: Int,
    val brandName: String,
    val subtitle: String,
    val availableQty: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockInventoryScreen(
    initialTab: Int = 0, // 0 = Sample Stocks, 1 = Gift Items
    products: List<ProductEntity>,
    sampleStocks: List<SampleStockEntity>,
    giftItems: List<GiftItemEntity>,
    onBackClick: () -> Unit
) {
    var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val productsById = remember(products) {
        products.associateBy { it.productId }
    }

    val mergedSampleList = remember(sampleStocks, productsById) {
        sampleStocks.map { stock ->
            val product = productsById[stock.productId]
            val brand = product?.brandName ?: "Product #${stock.productId}"
            val details = listOfNotNull(
                product?.strength?.takeIf { it.isNotBlank() },
                product?.genericName?.takeIf { it.isNotBlank() }
            ).joinToString(" • ")
            SampleStockDisplayItem(
                productId = stock.productId,
                brandName = brand,
                subtitle = details,
                availableQty = stock.availableQty
            )
        }
    }

    val filteredSamples = remember(mergedSampleList, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) mergedSampleList
        else mergedSampleList.filter {
            it.brandName.contains(q, ignoreCase = true) ||
                it.subtitle.contains(q, ignoreCase = true)
        }
    }

    val filteredGifts = remember(giftItems, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) giftItems
        else giftItems.filter { it.giftName.contains(q, ignoreCase = true) }
    }

    BackHandler {
        onBackClick()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        text = "Sample & Gift Stock",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    ) 
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Sample Medicines (${sampleStocks.size})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Promotional Gifts (${giftItems.size})") }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        if (selectedTab == 0) "Search sample brand or generic..."
                        else "Search promotional gift..."
                    )
                },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (selectedTab == 0) {
                if (filteredSamples.isEmpty()) {
                    EmptyStockPlaceholder(
                        icon = Icons.Outlined.Medication,
                        title = "No Sample Stock Found",
                        subtitle = "Allocated sample medicines will appear here."
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        items(filteredSamples, key = { it.productId }) { item ->
                            StockItemCard(
                                title = item.brandName,
                                subtitle = item.subtitle,
                                qty = item.availableQty
                            )
                        }
                    }
                }
            } else {
                if (filteredGifts.isEmpty()) {
                    EmptyStockPlaceholder(
                        icon = Icons.Outlined.CardGiftcard,
                        title = "No Promotional Gifts Found",
                        subtitle = "Allocated promotional gift items will appear here."
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        items(filteredGifts, key = { it.giftId }) { gift ->
                            StockItemCard(
                                title = gift.giftName,
                                subtitle = "",
                                qty = gift.availableQty
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StockItemCard(
    title: String,
    subtitle: String,
    qty: Int
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            AssistChip(
                onClick = {},
                label = {
                    Text(
                        text = if (qty > 0) "Qty: $qty" else "Out of Stock",
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }
    }
}

@Composable
private fun EmptyStockPlaceholder(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
