// ============================================================================
// ফাইল: WaterReminderComponents.kt
// উদ্দেশ্য: Water Reminder-এর সব Reusable UI Component।
// ডিজাইন: HomeScreen-এর স্টাইল হুবহু অনুসরণ করা হয়েছে:
//   - কার্ড: RoundedCornerShape(20.dp) + surface + 1.dp outline বর্ডার
//   - বাটন: ১৪dp কোণ, primary রং, ১৪sp Medium টেক্সট
//   - আইকন বক্স: ১২dp কোণ, surfaceVariant ব্যাকগ্রাউন্ড, primary tint
// Preview: @LightDarkPreview একটি মাল্টি-প্রিভিউ যা Light ও Dark দুটোই দেখায়।
// ============================================================================
package com.example.phonementor.waterreminder

import android.content.res.Configuration
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.phonementor.ui.theme.PhoneMentorTheme

/** Light + Dark দুই মোডের Preview একসাথে */
@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
annotation class LightDarkPreview

/** Preview-এর জন্য থিম ও ব্যাকগ্রাউন্ড র‍্যাপার */
@Composable
internal fun WaterPreviewSurface(content: @Composable ColumnScope.() -> Unit) {
    PhoneMentorTheme {
        Column(
            Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            content = content
        )
    }
}

/** টপবার: বাম পাশে ঐচ্ছিক Back, ডান পাশে ঐচ্ছিক অ্যাকশন আইকন (HomeScreen-এর TopBar-এর মতো) */
@Composable
fun WaterTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actionIcon: ImageVector? = null,
    actionDescription: String? = null,
    onActionClick: () -> Unit = {}
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).clickable { onBack() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(Modifier.width(4.dp))
        }
        Text(
            title,
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        if (actionIcon != null) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).clickable { onActionClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    actionIcon,
                    contentDescription = actionDescription,
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    }
}

/** সেকশন লেবেল (HomeScreen-এর "Features" লেবেলের মতো) */
@Composable
fun WaterSectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 13.sp,
        modifier = modifier
    )
}

/** মূল কার্ড কন্টেইনার */
@Composable
fun WaterCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .padding(20.dp),
        content = content
    )
}

/** আইকন বক্স (১২dp কোণ) */
@Composable
fun WaterIconBox(icon: ImageVector, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
    }
}

/** প্রাইমারি বাটন */
@Composable
fun WaterPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Row(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.primary)
            .clickable { onClick() }
            .padding(vertical = 14.dp, horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text,
            color = MaterialTheme.colorScheme.onPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

/** সেকেন্ডারি বাটন (surfaceVariant ব্যাকগ্রাউন্ড) */
@Composable
fun WaterSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Row(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable { onClick() }
            .padding(vertical = 14.dp, horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

/** − মান + স্টেপার (দৈনিক লক্ষ্যের জন্য) */
@Composable
fun WaterStepper(
    valueText: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        StepperButton(Icons.Outlined.Remove, "Decrease", onMinus)
        Text(
            valueText,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 28.sp,
            fontWeight = FontWeight.Light,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
        StepperButton(Icons.Outlined.Add, "Increase", onPlus)
    }
}

@Composable
private fun StepperButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = MaterialTheme.colorScheme.primary)
    }
}

/** একটি সারিতে সমান-প্রস্থের চিপ; একটি নির্বাচিত থাকে */
@Composable
fun WaterChipRow(
    options: List<Int>,
    selected: Int,
    label: (Int) -> String,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            val isSelected = option == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .clickable { onSelect(option) }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label(option),
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

/** সেটিংস সারি: আইকন + শিরোনাম + ঐচ্ছিক সাবটাইটেল + ডান পাশে ট্রেইলিং কন্টেন্ট */
@Composable
fun WaterSettingRow(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {}
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WaterIconBox(icon)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
            if (subtitle != null) {
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            }
        }
        trailing()
    }
}

/** সময় নির্বাচনের সারি; ট্যাপ করলে onClick কল হয় (TimePicker পরে যুক্ত হবে) */
@Composable
fun WaterTimeRow(
    icon: ImageVector,
    label: String,
    timeText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    WaterSettingRow(icon = icon, title = label, onClick = onClick, modifier = modifier) {
        Text(
            timeText,
            color = MaterialTheme.colorScheme.primary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

/** থিম-মিলানো সুইচ */
@Composable
fun WaterSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
            checkedTrackColor = MaterialTheme.colorScheme.primary,
            uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
            uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
            uncheckedBorderColor = MaterialTheme.colorScheme.outline
        )
    )
}

/** গোল প্রগ্রেস রিং; মাঝখানে দুই লাইন টেক্সট */
@Composable
fun WaterProgressRing(
    progress: Float,
    centerTop: String,
    centerBottom: String,
    modifier: Modifier = Modifier,
    size: Dp = 200.dp
) {
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f), label = "waterProgress")
    val track = MaterialTheme.colorScheme.surfaceVariant
    val arc = MaterialTheme.colorScheme.primary
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 14.dp.toPx()
            val inset = stroke / 2
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            val topLeft = androidx.compose.ui.geometry.Offset(inset, inset)
            drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
            drawArc(
                arc, -90f, 360f * animated, false, topLeft, arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                centerTop,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 32.sp,
                fontWeight = FontWeight.Light
            )
            Text(
                centerBottom,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp
            )
        }
    }
}

/** ছোট স্ট্যাট টাইল (HomeScreen-এর FeatureTile-এর মতো ১৬dp কোণ, ৮৮dp উচ্চতা) */
@Composable
fun WaterStatTile(
    icon: ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .height(88.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column {
            Text(value, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        }
    }
}

/** আজকের লগের একটি সারি */
@Composable
fun WaterLogItem(
    entry: WaterLogEntry,
    onDelete: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WaterIconBox(Icons.Outlined.WaterDrop)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(formatMl(entry.amountMl), color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
            Text(entry.timeLabel, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        }
        Box(
            Modifier.size(40.dp).clip(CircleShape).clickable { onDelete(entry.id) },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Outlined.Delete,
                contentDescription = "Delete log",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ------------------------------ Previews ------------------------------

@LightDarkPreview
@Composable
private fun WaterTopBarPreview() = WaterPreviewSurface {
    WaterTopBar("Water Reminder", onBack = {}, actionIcon = Icons.Outlined.Settings, actionDescription = "Settings")
}

@LightDarkPreview
@Composable
private fun WaterCardPreview() = WaterPreviewSurface {
    WaterSectionLabel("Daily goal")
    Spacer(Modifier.height(8.dp))
    WaterCard {
        WaterStepper("2,000 ml", onMinus = {}, onPlus = {})
    }
}

@LightDarkPreview
@Composable
private fun WaterButtonsPreview() = WaterPreviewSurface {
    WaterPrimaryButton("Add 250 ml", onClick = {}, icon = Icons.Outlined.Add, modifier = Modifier.fillMaxWidth())
    Spacer(Modifier.height(12.dp))
    WaterSecondaryButton("Custom", onClick = {}, icon = Icons.Outlined.Edit, modifier = Modifier.fillMaxWidth())
}

@LightDarkPreview
@Composable
private fun WaterChipRowPreview() = WaterPreviewSurface {
    WaterChipRow(WaterOptions.glassSizesMl, 250, { "$it ml" }, {})
}

@LightDarkPreview
@Composable
private fun WaterSettingRowPreview() = WaterPreviewSurface {
    WaterCard {
        WaterSettingRow(Icons.Outlined.NotificationsActive, "Reminders", subtitle = "Every 90 min") {
            WaterSwitch(checked = true, onCheckedChange = {})
        }
        WaterTimeRow(Icons.Outlined.WbSunny, "Wake up", "07:00 AM", onClick = {})
    }
}

@LightDarkPreview
@Composable
private fun WaterProgressRingPreview() = WaterPreviewSurface {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        WaterProgressRing(0.62f, "1,250 ml", "of 2,000 ml")
    }
}

@LightDarkPreview
@Composable
private fun WaterStatTilePreview() = WaterPreviewSurface {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        WaterStatTile(Icons.Outlined.LocalFireDepartment, "3 days", "Streak", Modifier.weight(1f))
        WaterStatTile(Icons.Outlined.WaterDrop, "750 ml", "Remaining", Modifier.weight(1f))
    }
}

@LightDarkPreview
@Composable
private fun WaterLogItemPreview() = WaterPreviewSurface {
    WaterCard { WaterLogItem(WaterLogEntry(1, "08:10 AM", 250), onDelete = {}) }
}