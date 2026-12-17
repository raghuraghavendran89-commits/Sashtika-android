package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SashtikaBlue
import com.example.ui.theme.SashtikaNavy
import com.example.ui.theme.SashtikaNavyDeep
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerBg
import java.text.NumberFormat
import java.util.Locale

fun formatCurrency(amount: Double): String {
  val formatter = NumberFormat.getNumberInstance(Locale.Builder().setLanguage("en").setRegion("IN").build())
  formatter.maximumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
  return "₹${formatter.format(amount)}"
}

@Composable
fun SashtikaCard(
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  val colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
  if (onClick != null) {
    Card(
      onClick = onClick,
      modifier = modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.medium,
      colors = colors,
      border = border,
      elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
      content = content,
    )
  } else {
    Card(
      modifier = modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.medium,
      colors = colors,
      border = border,
      elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
      content = content,
    )
  }
}

@Composable
fun StatusPill(
  label: String,
  foreground: Color,
  background: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    color = background,
    shape = RoundedCornerShape(50),
  ) {
    Text(
      text = label,
      color = foreground,
      style = MaterialTheme.typography.labelSmall,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun SectionHeader(
  title: String,
  subtitle: String? = null,
  actionLabel: String? = null,
  actionTag: String = "section_action",
  onAction: (() -> Unit)? = null,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    if (actionLabel != null && onAction != null) {
      TextButton(
        onClick = onAction,
        modifier = Modifier.testTag(actionTag),
      ) {
        Text(actionLabel)
      }
    }
  }
}

@Composable
fun HeroExecutiveBanner(
  occupiedUnits: Int,
  totalUnits: Int,
  collectedRent: Double,
  totalBilledRent: Double,
  openWorkOrders: Int,
  onPrimaryAction: () -> Unit,
) {
  val occupancyRatio = if (totalUnits > 0) occupiedUnits.toFloat() / totalUnits.toFloat() else 0f
  val collectionRatio =
    if (totalBilledRent > 0.0) (collectedRent / totalBilledRent).toFloat().coerceIn(0f, 1f) else 0f

  Box(
    modifier =
      Modifier.fillMaxWidth()
        .clip(MaterialTheme.shapes.large)
        .background(
          Brush.linearGradient(
            colors = listOf(SashtikaNavyDeep, SashtikaNavy, Color(0xFF1A3A6E))
          )
        )
        .padding(20.dp)
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          color = Color.White.copy(alpha = 0.14f),
          shape = RoundedCornerShape(50),
        ) {
          Text(
            text = "SASHTIKA OPERATIONS",
            color = Color(0xFFBFDBFE),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
        Surface(
          color = SashtikaBlue,
          shape = RoundedCornerShape(50),
        ) {
          Text(
            text = "$openWorkOrders open tasks",
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = "Every unit, clearly managed.",
          style = MaterialTheme.typography.headlineSmall,
          color = Color.White,
        )
        Text(
          text = "Empower your team, cut operating stress, and keep every resident informed.",
          style = MaterialTheme.typography.bodyMedium,
          color = Color(0xFFCBD5E1),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          modifier = Modifier.weight(1f),
          color = Color.White.copy(alpha = 0.10f),
          shape = MaterialTheme.shapes.medium,
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "OCCUPANCY",
              style = MaterialTheme.typography.labelSmall,
              color = Color(0xFF93C5FD),
            )
            Text(
              text = "$occupiedUnits / $totalUnits",
              fontFamily = JetBrainsMono,
              fontWeight = FontWeight.SemiBold,
              fontSize = 18.sp,
              color = Color.White,
            )
            LinearProgressIndicator(
              progress = { occupancyRatio },
              modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
              color = Color(0xFF38BDF8),
              trackColor = Color.White.copy(alpha = 0.18f),
            )
          }
        }

        Surface(
          modifier = Modifier.weight(1f),
          color = Color.White.copy(alpha = 0.10f),
          shape = MaterialTheme.shapes.medium,
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "RENT COLLECTED",
              style = MaterialTheme.typography.labelSmall,
              color = Color(0xFF93C5FD),
            )
            Text(
              text = formatCurrency(collectedRent),
              fontFamily = JetBrainsMono,
              fontWeight = FontWeight.SemiBold,
              fontSize = 18.sp,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            LinearProgressIndicator(
              progress = { collectionRatio },
              modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
              color = Color(0xFF34D399),
              trackColor = Color.White.copy(alpha = 0.18f),
            )
          }
        }
      }

      Button(
        onClick = onPrimaryAction,
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("hero_add_unit_button"),
        colors = ButtonDefaults.buttonColors(containerColor = SashtikaBlue),
        shape = MaterialTheme.shapes.small,
      ) {
        Text("Add Property Unit or Lease")
      }
    }
  }
}

@Composable
fun ModuleTileCard(
  title: String,
  description: String,
  badgeText: String,
  icon: ImageVector,
  accentColor: Color,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  SashtikaCard(
    onClick = onClick,
    modifier = modifier.testTag(testTag),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier.size(40.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(accentColor.copy(alpha = 0.12f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = accentColor,
            modifier = Modifier.size(22.dp),
          )
        }
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant,
          shape = RoundedCornerShape(50),
        ) {
          Text(
            text = badgeText,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            maxLines = 1,
          )
        }
      }
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = description,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun EmptySectionCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  primaryLabel: String,
  primaryTag: String,
  onPrimary: () -> Unit,
  secondaryLabel: String? = null,
  secondaryTag: String = "empty_secondary_button",
  onSecondary: (() -> Unit)? = null,
) {
  SashtikaCard {
    Column(
      modifier = Modifier.fillMaxWidth().padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(56.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(28.dp),
        )
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Button(
        onClick = onPrimary,
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag(primaryTag),
      ) {
        Text(primaryLabel)
      }
      if (secondaryLabel != null && onSecondary != null) {
        OutlinedButton(
          onClick = onSecondary,
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag(secondaryTag),
        ) {
          Text(secondaryLabel)
        }
      }
    }
  }
}

@Composable
fun ErrorBanner(message: String, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    color = StatusDangerBg,
    shape = MaterialTheme.shapes.small,
    border = BorderStroke(1.dp, StatusDanger.copy(alpha = 0.25f)),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = Icons.Outlined.ErrorOutline,
        contentDescription = "Error",
        tint = StatusDanger,
        modifier = Modifier.size(20.dp),
      )
      Text(
        text = message,
        style = MaterialTheme.typography.bodySmall,
        color = StatusDanger,
      )
    }
  }
}
