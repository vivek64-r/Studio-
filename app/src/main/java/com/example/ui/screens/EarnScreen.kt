package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Copyright
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.Formatters
import com.example.model.StudioState
import com.example.ui.components.EarnRefreshSkeleton
import com.example.ui.components.EditValueDialog
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioPullToRefreshBox
import com.example.ui.theme.LocalStudioColors
import com.example.viewmodel.StudioViewModel
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun EarnScreen(
    state: StudioState,
    viewModel: StudioViewModel,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioColors.current
    val baseRevenue = state.earnAmountOverride ?: ((state.channel.totalViews / 1000.0) * 0.5)
    val progress = state.earnProgressOverride ?: (baseRevenue / 100.0).toFloat().coerceIn(0f, 1f)
    var barWidthPx by remember { mutableIntStateOf(1) }
    var detailSheetInfo by remember { mutableStateOf<Pair<String, String>?>(null) }
    var editingAmount by remember { mutableStateOf(false) }
    var editingThreshold by remember { mutableStateOf(false) }
    var editingCustomText by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

    StudioPullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { viewModel.refreshStudioData() },
        modifier = modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            if (isRefreshing) {
                EarnRefreshSkeleton(modifier = Modifier.widthIn(max = 600.dp))
            } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .testTag("earn_list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            item {
                val earnHeading = state.text("earn_heading", stringResource(R.string.nav_earn))
                Text(
                    text = earnHeading,
                    style = MaterialTheme.typography.displaySmall,
                    color = if (state.editMode) studio.crimson else studio.textPrimary,
                    modifier = Modifier
                        .padding(vertical = 2.dp)
                        .then(
                            if (state.editMode) Modifier.clickable {
                                editingCustomText = Triple("earn_heading", "Heading", earnHeading)
                            } else Modifier
                        )
                )
            }

            // Earnings Progress Card
            item {
                val progTitle = state.text("earn_prog_title", stringResource(R.string.earnings_progress))
                StudioCard {
                    Text(
                        text = progTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (state.editMode) studio.crimson else studio.textPrimary,
                        modifier = Modifier.then(
                            if (state.editMode) Modifier.clickable {
                                editingCustomText = Triple("earn_prog_title", "Card Title", progTitle)
                            } else Modifier
                        )
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = state.earnThresholdText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.editMode) studio.crimson else studio.textMuted,
                        modifier = Modifier.then(
                            if (state.editMode) Modifier.clickable { editingThreshold = true } else Modifier
                        )
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = Formatters.formatCurrency(baseRevenue),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (state.editMode) studio.crimson else studio.textPrimary,
                        modifier = Modifier.then(
                            if (state.editMode) Modifier.clickable { editingAmount = true } else Modifier
                        )
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (state.editMode) 22.dp else 10.dp)
                            .onSizeChanged { barWidthPx = it.width.coerceAtLeast(1) }
                            .then(
                                if (state.editMode) {
                                    Modifier.pointerInput(Unit) {
                                        detectHorizontalDragGestures { change, _ ->
                                            change.consume()
                                            val frac = (change.position.x / barWidthPx.toFloat()).coerceIn(0f, 1f)
                                            viewModel.updateEarnProgress(frac)
                                        }
                                    }
                                } else Modifier
                            ),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(studio.cardBorder)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.coerceIn(0.02f, 1f))
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (state.editMode) studio.emerald else studio.teal)
                        )
                        if (state.editMode) {
                            val thumbX = (progress * barWidthPx).roundToInt()
                            Box(
                                modifier = Modifier
                                    .offset { IntOffset(x = (thumbX - 18).coerceAtLeast(0), y = 0) }
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(studio.teal)
                            )
                        }
                    }
                }
            }

            item {
                val waysHeading = state.text("earn_ways_title", stringResource(R.string.ways_earning))
                Text(
                    text = waysHeading,
                    style = MaterialTheme.typography.titleLarge,
                    color = if (state.editMode) studio.crimson else studio.textPrimary,
                    modifier = Modifier
                        .padding(top = 8.dp, bottom = 2.dp)
                        .then(
                            if (state.editMode) Modifier.clickable {
                                editingCustomText = Triple("earn_ways_title", "Section Title", waysHeading)
                            } else Modifier
                        )
                )
            }

            item {
                val wayWatch = state.text("earn_way_watch", "Watch Page Ads")
                val wayShorts = state.text("earn_way_shorts", "Shorts Feed Ads")
                val waySupers = state.text("earn_way_supers", "Supers")
                val wayShopping = state.text("earn_way_shopping", "Shopping")
                Column {
                    EarnActionRow(
                        icon = Icons.Filled.OndemandVideo,
                        iconTint = studio.crimson,
                        title = wayWatch,
                        editMode = state.editMode,
                        onClick = {
                            if (state.editMode) {
                                editingCustomText = Triple("earn_way_watch", "Option Label", wayWatch)
                            } else {
                                detailSheetInfo = wayWatch to "Earn a share of revenue from ads shown before, during, or after your long-form videos."
                            }
                        }
                    )
                    EarnActionRow(
                        icon = Icons.Filled.Bolt,
                        iconTint = Color(0xFFF59E0B),
                        title = wayShorts,
                        editMode = state.editMode,
                        onClick = {
                            if (state.editMode) {
                                editingCustomText = Triple("earn_way_shorts", "Option Label", wayShorts)
                            } else {
                                detailSheetInfo = wayShorts to "Earn from creator revenue pool allocations based on Shorts views and audio licensing."
                            }
                        }
                    )
                    EarnActionRow(
                        icon = Icons.Filled.Favorite,
                        iconTint = studio.purpleMid,
                        title = waySupers,
                        editMode = state.editMode,
                        onClick = {
                            if (state.editMode) {
                                editingCustomText = Triple("earn_way_supers", "Option Label", waySupers)
                            } else {
                                detailSheetInfo = waySupers to "Super Chat, Super Stickers, and Super Thanks let fans highlight their support directly."
                            }
                        }
                    )
                    EarnActionRow(
                        icon = Icons.Filled.ShoppingBag,
                        iconTint = studio.skyBlue,
                        title = wayShopping,
                        editMode = state.editMode,
                        onClick = {
                            if (state.editMode) {
                                editingCustomText = Triple("earn_way_shopping", "Option Label", wayShopping)
                            } else {
                                detailSheetInfo = wayShopping to "Connect your store or tag eligible creator merchandise directly beneath your content."
                            }
                        }
                    )
                }
            }

            item {
                val moreWaysText = state.text("earn_more_ways", "More ways to earn")
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = studio.surfaceMuted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .clickable {
                            if (state.editMode) {
                                editingCustomText = Triple("earn_more_ways", "Button Label", moreWaysText)
                            } else {
                                detailSheetInfo = moreWaysText to "Channel Memberships, BrandConnect partnerships, and Affiliate integrations unlock as your audience grows."
                            }
                        }
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = moreWaysText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = if (state.editMode) studio.crimson else studio.textPrimary
                        )
                    }
                }
            }

            item {
                val resourcesHeading = state.text("earn_resources_title", stringResource(R.string.creator_resources))
                Text(
                    text = resourcesHeading,
                    style = MaterialTheme.typography.titleLarge,
                    color = if (state.editMode) studio.crimson else studio.textPrimary,
                    modifier = Modifier
                        .padding(top = 10.dp, bottom = 2.dp)
                        .then(
                            if (state.editMode) Modifier.clickable {
                                editingCustomText = Triple("earn_resources_title", "Section Title", resourcesHeading)
                            } else Modifier
                        )
                )
            }

            item {
                val resPayment = state.text("earn_res_payment", "Your payment activity")
                val resSupport = state.text("earn_res_support", "Creator Support")
                val resCopyright = state.text("earn_res_copyright", "Copyright Match Tool")
                Column {
                    EarnActionRow(
                        icon = Icons.Filled.MonetizationOn,
                        iconTint = studio.positiveGreen,
                        title = resPayment,
                        editMode = state.editMode,
                        onClick = {
                            if (state.editMode) {
                                editingCustomText = Triple("earn_res_payment", "Resource Label", resPayment)
                            } else {
                                detailSheetInfo = "Payment Activity" to "Current threshold progress: ${Formatters.formatCurrency(baseRevenue)} of $100.00 minimum payout."
                            }
                        }
                    )
                    EarnActionRow(
                        icon = Icons.Filled.SupportAgent,
                        iconTint = studio.skyBlue,
                        title = resSupport,
                        editMode = state.editMode,
                        onClick = {
                            if (state.editMode) {
                                editingCustomText = Triple("earn_res_support", "Resource Label", resSupport)
                            } else {
                                detailSheetInfo = resSupport to "Review monetization eligibility guidelines, payout timelines, and policy checklists."
                            }
                        }
                    )
                    EarnActionRow(
                        icon = Icons.Filled.Copyright,
                        iconTint = studio.textMuted,
                        title = resCopyright,
                        editMode = state.editMode,
                        onClick = {
                            if (state.editMode) {
                                editingCustomText = Triple("earn_res_copyright", "Resource Label", resCopyright)
                            } else {
                                detailSheetInfo = resCopyright to "Monitor re-uploads of your original content and manage usage claims."
                            }
                        }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
            }
        }
    }

    detailSheetInfo?.let { (title, message) ->
        AlertDialog(
            onDismissRequest = { detailSheetInfo = null },
            title = { Text(title) },
            text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = { detailSheetInfo = null }) {
                    Text("Close")
                }
            }
        )
    }

    if (editingAmount) {
        EditValueDialog(
            title = "Earnings Amount ($)",
            initialValue = String.format(Locale.US, "%.2f", baseRevenue),
            isNumeric = true,
            onDismiss = { editingAmount = false },
            onConfirm = { viewModel.updateEarnAmountExact(it) }
        )
    }

    if (editingThreshold) {
        EditValueDialog(
            title = "Threshold Note",
            initialValue = state.earnThresholdText,
            isNumeric = false,
            onDismiss = { editingThreshold = false },
            onConfirm = { viewModel.updateEarnThresholdText(it) }
        )
    }

    editingCustomText?.let { (key, label, current) ->
        EditValueDialog(
            title = label,
            initialValue = current,
            isNumeric = false,
            onDismiss = { editingCustomText = null },
            onConfirm = { viewModel.updateCustomText(key, it) }
        )
    }
}

@Composable
private fun EarnActionRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    editMode: Boolean,
    onClick: () -> Unit
) {
    val studio = LocalStudioColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = if (editMode) studio.crimson else studio.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = studio.textMuted
        )
    }
}
