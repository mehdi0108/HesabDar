package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CategorySummary
import com.example.data.model.DailyPoint
import com.example.data.model.MonthComparisonPoint
import com.example.data.model.TransactionCategory
import com.example.ui.theme.LocalGlassTokens
import com.example.util.JalaliCalendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InteractiveDonutChart(
  summaries: List<CategorySummary>,
  totalAmount: Long,
  currency: String,
  centerLabel: String,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalGlassTokens.current
  var selectedCategory by remember(summaries) { mutableStateOf<TransactionCategory?>(null) }

  val sweepProgress = remember(summaries) { Animatable(0f) }
  LaunchedEffect(summaries) {
    sweepProgress.snapTo(0f)
    sweepProgress.animateTo(1f, tween(durationMillis = 360, easing = FastOutSlowInEasing))
  }

  val activeSummary = summaries.firstOrNull { it.category == selectedCategory }

  Column(
    modifier = modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = Modifier.size(196.dp),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
        val strokeBase = 24.dp.toPx()
        val trackColor = if (tokens.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)

        drawArc(
          color = trackColor,
          startAngle = 0f,
          sweepAngle = 360f,
          useCenter = false,
          style = Stroke(width = strokeBase, cap = StrokeCap.Round),
        )

        if (summaries.isNotEmpty() && totalAmount > 0L) {
          var startAngle = -90f
          val gapAngle = if (summaries.size > 1) 4f else 0f
          val maxSweep = 360f * sweepProgress.value

          summaries.forEach { item ->
            val rawSweep = (item.total.toFloat() / totalAmount.toFloat()) * 360f
            val sweep = (rawSweep - gapAngle).coerceAtLeast(1.5f)
            val drawSweep = (sweep).coerceAtMost((maxSweep - (startAngle + 90f)).coerceAtLeast(0f))
            val isSelected = item.category == selectedCategory
            if (drawSweep > 0f) {
              drawArc(
                color = item.category.color.copy(
                  alpha = if (selectedCategory == null || isSelected) 0.96f else 0.35f,
                ),
                startAngle = startAngle + gapAngle / 2f,
                sweepAngle = drawSweep,
                useCenter = false,
                style = Stroke(
                  width = if (isSelected) strokeBase + 7.dp.toPx() else strokeBase,
                  cap = StrokeCap.Butt,
                ),
              )
            }
            startAngle += rawSweep
          }
        }
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 32.dp),
      ) {
        Text(
          text = activeSummary?.category?.labelFa ?: centerLabel,
          style = MaterialTheme.typography.labelMedium,
          color = tokens.onGlassSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
          text = JalaliCalendar.formatCompactAmount(activeSummary?.total ?: totalAmount),
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = activeSummary?.category?.color ?: tokens.onGlassPrimary,
          maxLines = 1,
        )
        Text(
          text = if (activeSummary != null) {
            "${JalaliCalendar.toPersianDigits(activeSummary.percentage.toInt())}٪"
          } else currency,
          style = MaterialTheme.typography.labelSmall,
          color = tokens.onGlassSecondary,
        )
      }
    }

    if (summaries.isNotEmpty()) {
      Spacer(Modifier.height(10.dp))
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        summaries.take(6).forEach { item ->
          val isSelected = item.category == selectedCategory
          Row(
            modifier = Modifier
              .clip(RoundedCornerShape(50))
              .background(
                if (isSelected) item.category.color.copy(alpha = 0.25f)
                else (if (tokens.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f)),
              )
              .border(
                width = 1.dp,
                color = if (isSelected) item.category.color else Color.Transparent,
                shape = RoundedCornerShape(50),
              )
              .clickable {
                selectedCategory = if (isSelected) null else item.category
              }
              .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(item.category.color),
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = "${item.category.labelFa} ${JalaliCalendar.toPersianDigits(item.percentage.toInt())}٪",
              style = MaterialTheme.typography.labelSmall,
              color = tokens.onGlassPrimary,
              fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            )
          }
        }
      }
    }
  }
}

@Composable
fun DailyExpenseBarChart(
  points: List<DailyPoint>,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalGlassTokens.current
  val maxAmount = (points.maxOfOrNull { it.amount } ?: 0L).coerceAtLeast(1L)
  val animProgress = remember(points) { Animatable(0f) }

  LaunchedEffect(points) {
    animProgress.snapTo(0f)
    animProgress.animateTo(1f, tween(durationMillis = 320, easing = FastOutSlowInEasing))
  }

  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(128.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Bottom,
    ) {
      points.forEachIndexed { idx, point ->
        val ratio = (point.amount.toFloat() / maxAmount.toFloat()) * animProgress.value
        val color = tokens.chartPalette[idx % tokens.chartPalette.size]
        Column(
          modifier = Modifier.weight(1f),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Bottom,
        ) {
          if (point.amount > 0L) {
            Text(
              text = JalaliCalendar.formatCompactAmount(point.amount),
              style = MaterialTheme.typography.labelSmall,
              color = tokens.onGlassSecondary,
              maxLines = 1,
            )
            Spacer(Modifier.height(4.dp))
          }
          Box(
            modifier = Modifier
              .width(20.dp)
              .weight(1f, fill = false)
              .height((88f * ratio).coerceAtLeast(if (point.amount > 0) 8f else 4f).dp)
              .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
              .background(
                if (point.amount > 0) {
                  Brush.verticalGradient(listOf(color, color.copy(alpha = 0.45f)))
                } else {
                  Brush.verticalGradient(
                    listOf(
                      tokens.onGlassSecondary.copy(alpha = 0.16f),
                      tokens.onGlassSecondary.copy(alpha = 0.08f),
                    ),
                  )
                },
              ),
          )
          Spacer(Modifier.height(6.dp))
          Text(
            text = point.label,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.onGlassSecondary,
            fontWeight = FontWeight.Medium,
          )
        }
      }
    }
  }
}

@Composable
fun SixMonthComparisonChart(
  points: List<MonthComparisonPoint>,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalGlassTokens.current
  val maxVal = points.maxOfOrNull { maxOf(it.income, it.expense) }?.coerceAtLeast(1L) ?: 1L
  val animProgress = remember(points) { Animatable(0f) }

  LaunchedEffect(points) {
    animProgress.snapTo(0f)
    animProgress.animateTo(1f, tween(durationMillis = 360, easing = FastOutSlowInEasing))
  }

  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(148.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Bottom,
    ) {
      points.forEach { p ->
        val incRatio = (p.income.toFloat() / maxVal.toFloat()) * animProgress.value
        val expRatio = (p.expense.toFloat() / maxVal.toFloat()) * animProgress.value
        val barCorner = 6.dp

        Column(
          modifier = Modifier.weight(1f),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Bottom,
        ) {
          Canvas(
            modifier = Modifier
              .width(30.dp)
              .height(112.dp),
          ) {
            val h = size.height
            val barW = 11.dp.toPx()
            val gap = 4.dp.toPx()
            val cr = CornerRadius(barCorner.toPx(), barCorner.toPx())

            // Track backgrounds
            val track = tokens.onGlassSecondary.copy(alpha = 0.12f)
            drawRoundRect(track, Offset(2.dp.toPx(), 0f), Size(barW, h), cr)
            drawRoundRect(track, Offset(2.dp.toPx() + barW + gap, 0f), Size(barW, h), cr)

            if (p.income > 0) {
              val incH = (h * incRatio).coerceAtLeast(6.dp.toPx())
              drawRoundRect(
                brush = Brush.verticalGradient(
                  listOf(tokens.incomeColor, tokens.incomeColor.copy(alpha = 0.55f)),
                ),
                topLeft = Offset(2.dp.toPx(), h - incH),
                size = Size(barW, incH),
                cornerRadius = cr,
              )
            }
            if (p.expense > 0) {
              val expH = (h * expRatio).coerceAtLeast(6.dp.toPx())
              drawRoundRect(
                brush = Brush.verticalGradient(
                  listOf(tokens.expenseColor, tokens.expenseColor.copy(alpha = 0.55f)),
                ),
                topLeft = Offset(2.dp.toPx() + barW + gap, h - expH),
                size = Size(barW, expH),
                cornerRadius = cr,
              )
            }
          }
          Spacer(Modifier.height(6.dp))
          Text(
            text = p.label,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.onGlassSecondary,
            maxLines = 1,
          )
        }
      }
    }

    Spacer(Modifier.height(10.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      LegendDot(color = tokens.incomeColor, label = "درآمد")
      LegendDot(color = tokens.expenseColor, label = "خرج")
    }
  }
}

@Composable
private fun LegendDot(color: Color, label: String) {
  val tokens = LocalGlassTokens.current
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
    Spacer(Modifier.width(6.dp))
    Text(label, style = MaterialTheme.typography.labelSmall, color = tokens.onGlassSecondary)
  }
}

@Composable
fun CategoryProgressRow(
  summary: CategorySummary,
  currency: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalGlassTokens.current
  val fraction by animateFloatAsState(
    targetValue = (summary.percentage / 100f).coerceIn(0f, 1f),
    animationSpec = spring(dampingRatio = 0.85f),
    label = "catProgress",
  )

  Column(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .padding(vertical = 8.dp, horizontal = 4.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(36.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(summary.category.color.copy(alpha = 0.22f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = summary.category.icon,
          contentDescription = summary.category.labelFa,
          tint = summary.category.color,
          modifier = Modifier.size(20.dp),
        )
      }
      Spacer(Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = summary.category.labelFa,
          style = MaterialTheme.typography.titleSmall,
          color = tokens.onGlassPrimary,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = "${JalaliCalendar.toPersianDigits(summary.count)} تراکنش • ${JalaliCalendar.toPersianDigits(summary.percentage.toInt())}٪",
          style = MaterialTheme.typography.labelSmall,
          color = tokens.onGlassSecondary,
        )
      }
      Text(
        text = JalaliCalendar.formatAmount(summary.total, showCurrency = true, currency = currency),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = tokens.onGlassPrimary,
      )
    }
    Spacer(Modifier.height(8.dp))
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(7.dp)
        .clip(RoundedCornerShape(50))
        .background(tokens.onGlassSecondary.copy(alpha = 0.14f)),
    ) {
      Box(
        modifier = Modifier
          .fillMaxHeight()
          .fillMaxWidth(fraction.coerceAtLeast(0.03f))
          .clip(RoundedCornerShape(50))
          .background(
            Brush.horizontalGradient(
              listOf(summary.category.color, summary.category.color.copy(alpha = 0.65f)),
            ),
          ),
      )
    }
  }
}

@Composable
fun GlassProgressBar(
  progress: Float,
  accentColor: Color,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalGlassTokens.current
  val animated by animateFloatAsState(
    targetValue = progress.coerceIn(0f, 1f),
    animationSpec = tween(280),
    label = "budgetProgress",
  )
  val glowHeight by animateDpAsState(targetValue = 9.dp, label = "h")

  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(glowHeight)
      .clip(RoundedCornerShape(50))
      .background(if (tokens.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)),
  ) {
    Box(
      modifier = Modifier
        .fillMaxHeight()
        .fillMaxWidth(animated.coerceAtLeast(if (progress > 0f) 0.03f else 0f))
        .clip(RoundedCornerShape(50))
        .background(
          Brush.horizontalGradient(listOf(accentColor, accentColor.copy(alpha = 0.72f))),
        ),
    )
  }
}
