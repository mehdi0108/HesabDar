package com.example.ui.screens.modules

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalGlassTokens
import com.example.util.JalaliCalendar

@Composable
fun ModuleScaffold(
  title: String,
  subtitle: String,
  onBack: () -> Unit,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val tokens = LocalGlassTokens.current
  BackHandler(onBack = onBack)

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      IconButton(
        onClick = onBack,
        modifier = Modifier
          .clip(CircleShape)
          .background(tokens.glassFillTop)
          .border(1.dp, tokens.glassBorderStart.copy(alpha = 0.5f), CircleShape)
          .testTag("module_back_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
          contentDescription = "بازگشت",
          tint = tokens.onGlassPrimary,
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = tokens.onGlassPrimary,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = tokens.onGlassSecondary,
        )
      }
      if (actionLabel != null && onAction != null) {
        Button(
          onClick = onAction,
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = tokens.primaryAccent,
            contentColor = Color.White,
          ),
          modifier = Modifier
            .height(48.dp)
            .testTag("module_primary_add_button"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text(actionLabel, fontWeight = FontWeight.Bold)
        }
      }
    }
    content()
  }
}

@Composable
fun GlassChipRow(
  items: List<Pair<String, String>>,
  selectedKey: String,
  onSelect: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalGlassTokens.current
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    items.forEach { (key, label) ->
      val selected = key == selectedKey
      Box(
        modifier = Modifier
          .weight(1f)
          .height(48.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(if (selected) tokens.primaryAccent else tokens.onGlassPrimary.copy(alpha = 0.08f))
          .border(
            1.dp,
            if (selected) tokens.primaryAccent else tokens.glassBorderStart.copy(alpha = 0.3f),
            RoundedCornerShape(14.dp),
          )
          .clickable { onSelect(key) },
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium,
          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
          color = if (selected) Color.White else tokens.onGlassPrimary,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
fun GlassInputField(
  value: String,
  onValueChange: (String) -> Unit,
  label: String,
  isNumber: Boolean = false,
  modifier: Modifier = Modifier,
  singleLine: Boolean = true,
) {
  val tokens = LocalGlassTokens.current
  OutlinedTextField(
    value = value,
    onValueChange = { next ->
      if (isNumber) onValueChange(JalaliCalendar.normalizeDigitsToAscii(next))
      else onValueChange(next)
    },
    label = { Text(label) },
    singleLine = singleLine,
    keyboardOptions = if (isNumber) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
    colors = OutlinedTextFieldDefaults.colors(
      focusedBorderColor = tokens.primaryAccent,
      unfocusedBorderColor = tokens.glassBorderStart.copy(alpha = 0.45f),
      focusedLabelColor = tokens.primaryAccent,
      unfocusedLabelColor = tokens.onGlassSecondary,
      focusedTextColor = tokens.onGlassPrimary,
      unfocusedTextColor = tokens.onGlassPrimary,
      cursorColor = tokens.primaryAccent,
    ),
    shape = RoundedCornerShape(14.dp),
    modifier = modifier.fillMaxWidth(),
  )
}

@Composable
fun SummaryMetricCard(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalGlassTokens.current
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(18.dp))
      .background(accent.copy(alpha = if (tokens.isDark) 0.16f else 0.12f))
      .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
      .padding(12.dp),
  ) {
    Text(label, style = MaterialTheme.typography.labelSmall, color = tokens.onGlassSecondary, maxLines = 1)
    Spacer(Modifier.height(4.dp))
    Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = accent, maxLines = 1)
  }
}

@Composable
fun EmptyModuleState(text: String) {
  val tokens = LocalGlassTokens.current
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 32.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = tokens.onGlassSecondary)
  }
}
