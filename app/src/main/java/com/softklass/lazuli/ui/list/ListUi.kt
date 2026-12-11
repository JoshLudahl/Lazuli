package com.softklass.lazuli.ui.list

import android.content.Context
import android.content.Intent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.softklass.lazuli.R
import com.softklass.lazuli.data.models.Item
import com.softklass.lazuli.data.models.ListItem
import com.softklass.lazuli.data.models.Parent
import com.softklass.lazuli.ui.composables.SwipeToDismissContainer

@Composable
fun DisplayList(
    list: List<ListItem?>,
    onItemClick: (Int) -> Unit,
    onDeleteIconClick: (ListItem) -> Unit,
    onEditItemClick: (ListItem) -> Unit,
    isListItemDetail: Boolean = false,
    itemCounts: Map<Int, Int>? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    resetOnSwipeDelete: Boolean = true,
) {
    LazyColumn(
        modifier =
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = contentPadding,
    ) {
        items(list, key = { it?.id ?: 0 }) { item ->

            SwipeToDismissContainer(
                item = item,
                onSwipeRightToLeft = { item?.let { onDeleteIconClick(item) } },
                onSwipeLeftToRight = { item?.let { onEditItemClick(item) } },
                resetOnEndToStart = resetOnSwipeDelete,
            ) {
                item?.content?.let { content ->
                    Card(
                        shape = MaterialTheme.shapes.largeIncreased,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp)
                                .padding(bottom = 8.dp, top = 8.dp)
                                .animateItem()
                                .animateContentSize()
                                .combinedClickable(
                                    onClick = {
                                        onItemClick(item.id)
                                    },
                                    onLongClick = {
                                        onDeleteIconClick(item)
                                    },
                                ),
                        elevation =
                            CardDefaults.cardElevation(
                                defaultElevation = 2.dp,
                            ),
                        colors =
                            CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                    ) {
                        Row {
                            Column(
                                modifier =
                                    Modifier
                                        .padding(
                                            start = 16.dp,
                                            top = 16.dp,
                                            bottom = 16.dp,
                                            end = 8.dp,
                                        ).align(Alignment.CenterVertically)
                                        .weight(.9f)
                                        .fillMaxWidth(),
                            ) {
                                BasicText(
                                    modifier = Modifier.testTag(item.content),
                                    text = content,
                                    autoSize =
                                        TextAutoSize.StepBased(
                                            minFontSize = 12.sp,
                                            maxFontSize = 16.sp,
                                        ),
                                    style =
                                        MaterialTheme.typography.labelMedium.copy(
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        ),
                                )
                                if (!isListItemDetail) {
                                    val reminderAt = (item as? Item)?.reminderAt
                                    if (reminderAt != null) {
                                        val isPastDue = reminderAt < System.currentTimeMillis()
                                        val textColor =
                                            if (isPastDue) {
                                                MaterialTheme.colorScheme.errorContainer
                                            } else {
                                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = .6f)
                                            }
                                        Text(
                                            text = "Due ${formatReminder(reminderAt)}",
                                            style =
                                                MaterialTheme.typography.labelMedium.copy(
                                                    color = textColor,
                                                ),
                                            modifier =
                                                Modifier
                                                    .padding(top = 4.dp),
                                        )
                                    }
                                }
                                if (isListItemDetail) {
                                    val count = itemCounts?.get(item.id) ?: 0

                                    val text =
                                        when (count) {
                                            0 -> {
                                                "Empty List"
                                            }

                                            1 -> {
                                                "$count Item"
                                            }

                                            else -> {
                                                "$count Items"
                                            }
                                        }

                                    Text(
                                        text = text,
                                        style =
                                            MaterialTheme.typography.labelMedium.copy(
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            ),
                                        modifier =
                                            Modifier
                                                .padding(top = 4.dp)
                                                .alpha(0.6f),
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    onEditItemClick(item)
                                },
                                colors =
                                    IconButtonDefaults.filledIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                    ),
                                modifier =
                                    Modifier
                                        .align(Alignment.CenterVertically),
                            ) {
                                Icon(
                                    imageVector = ImageVector.vectorResource(id = R.drawable.edit_note_24px),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    contentDescription = "Edit item.",
                                    modifier =
                                        Modifier
                                            .size(24.dp)
                                            .testTag("edit_icon"),
                                )
                            }

                            if (isListItemDetail) {
                                IconButton(
                                    onClick = {
                                        onItemClick(item.id)
                                    },
                                    modifier =
                                        Modifier
                                            .align(Alignment.CenterVertically),
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        contentDescription = "View Item",
                                        modifier = Modifier.size(32.dp),
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.padding(end = 16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyList(message: String) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.work),
                    contentDescription = "Empty list icon", // Provide meaningful description for accessibility
                    contentScale = ContentScale.Fit,
                    modifier =
                        Modifier
                            .padding(32.dp)
                            .fillMaxWidth(.50f),
                )
                Text(text = message, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}

@Preview
@Composable
fun DisplayListPreviewChild() {
    val list =
        listOf(
            Parent(1, "Parent 1"),
            Parent(2, "Parent 2"),
            Parent(3, "Parent 3"),
        )
    DisplayList(
        list,
        onItemClick = {},
        onDeleteIconClick = {},
        onEditItemClick = {},
        isListItemDetail = false,
        itemCounts = mapOf(1 to 3, 2 to 5, 3 to 2),
    )
}

@Preview
@Composable
fun DisplayListPreviewParent() {
    val list =
        listOf(
            Parent(1, "Parent 1"),
            Parent(2, "Parent 2"),
            Parent(3, "Parent 3"),
        )
    DisplayList(
        list,
        onItemClick = {},
        onDeleteIconClick = {},
        onEditItemClick = {},
        isListItemDetail = true,
        itemCounts = mapOf(1 to 3, 2 to 5, 3 to 2),
    )
}

@Preview
@Composable
fun EmptyListPreview() {
    EmptyList("No lists created.")
}

fun shareList(
    title: String = "Lazuli List",
    list: List<ListItem?>,
    context: Context,
) {
    val shareText =
        buildString {
            appendLine(" List: $title")
            appendLine("----------")
            list
                .map { it?.content ?: "" }
                .sortedWith(String.CASE_INSENSITIVE_ORDER)
                .forEach { item ->
                    appendLine(item)
                }
            appendLine("----------")
            appendLine("Shared from Lazuli")
        }

    val sendIntent =
        Intent().apply {
            action = Intent.ACTION_SEND
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }

    val shareIntent = Intent.createChooser(sendIntent, "Sharing List")
    context.startActivity(shareIntent)
}

private fun formatReminder(epochMillis: Long): String {
    val cal =
        java.util.Calendar
            .getInstance()
            .apply { timeInMillis = epochMillis }
    val month = java.text.SimpleDateFormat("MMMM", java.util.Locale.getDefault()).format(cal.time)
    val day = cal.get(java.util.Calendar.DAY_OF_MONTH)
    val hourMinute =
        java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault()).format(cal.time)
    return "$month ${ordinal(day)} at $hourMinute"
}

private fun ordinal(day: Int): String {
    if (day in 11..13) return "${day}th"
    return when (day % 10) {
        1 -> "${day}st"
        2 -> "${day}nd"
        3 -> "${day}rd"
        else -> "${day}th"
    }
}
