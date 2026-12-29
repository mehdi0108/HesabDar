package com.example.ui.screens.modules

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.ParsedTransactionDraft
import com.example.data.model.TransactionType
import com.example.ui.AiChatMessage
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalGlassTokens
import com.example.util.JalaliCalendar

@Composable
fun AiAssistantScreen(
  messages: List<AiChatMessage>,
  streamingText: String?,
  isBusy: Boolean,
  errorMessage: String?,
  parsedDraft: ParsedTransactionDraft?,
  financialContext: String,
  currency: String,
  onAskAi: (prompt: String, context: String) -> Unit,
  onParseText: (text: String, currency: String) -> Unit,
  onParseInvoiceBitmap: (Bitmap, String) -> Unit,
  onConfirmSaveDraft: (ParsedTransactionDraft) -> Unit,
  onDismissDraft: () -> Unit,
  onDismissError: () -> Unit,
  onBack: () -> Unit,
) {
  val tokens = LocalGlassTokens.current
  val context = LocalContext.current
  var input by remember { mutableStateOf("") }
  var mode by remember { mutableStateOf("CHAT") }

  val photoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      runCatching {
        val rawBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
          val src = ImageDecoder.createSource(context.contentResolver, uri)
          ImageDecoder.decodeBitmap(src) { decoder, _, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
          }
        } else {
          @Suppress("DEPRECATION")
          MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
        val maxSide = 1280
        val scaled = if (rawBitmap.width > maxSide || rawBitmap.height > maxSide) {
          val ratio = maxSide.toFloat() / maxOf(rawBitmap.width, rawBitmap.height)
          Bitmap.createScaledBitmap(
            rawBitmap,
            (rawBitmap.width * ratio).toInt().coerceAtLeast(1),
            (rawBitmap.height * ratio).toInt().coerceAtLeast(1),
            true,
          )
        } else rawBitmap
        onParseInvoiceBitmap(scaled, currency)
      }
    }
  }

  ModuleScaffold(
    title = "دستیار هوش مصنوعی",
    subtitle = "تحلیل مالی فارسی، ثبت متنی و خواندن فاکتور",
    onBack = onBack,
  ) {
    GlassChipRow(
      items = listOf("CHAT" to "مشاوره و چت", "SMART" to "ثبت هوشمند"),
      selectedKey = mode,
      onSelect = { mode = it },
      modifier = Modifier.padding(vertical = 8.dp),
    )

    if (errorMessage != null) {
      GlassCard(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        cornerRadius = 16.dp,
        tintColor = tokens.expenseColor,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = errorMessage,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.expenseColor,
            modifier = Modifier.weight(1f),
          )
          TextButton(onClick = onDismissError) {
            Text("بستن", color = tokens.onGlassPrimary)
          }
        }
      }
    }

    parsedDraft?.let { draft ->
      GlassCard(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        cornerRadius = 20.dp,
        tintColor = if (draft.type == TransactionType.INCOME) tokens.incomeColor else tokens.primaryAccent,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = tokens.primaryAccent)
            Spacer(Modifier.width(8.dp))
            Text("پیش‌نویس استخراج‌شده توسط هوش مصنوعی", fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary)
          }
          Text("نوع: ${draft.type.labelFa} • دسته‌بندی: ${draft.category.labelFa}", color = tokens.onGlassSecondary)
          Text("عنوان: ${draft.title}", fontWeight = FontWeight.SemiBold, color = tokens.onGlassPrimary)
          Text(
            "مبلغ: ${JalaliCalendar.formatAmount(draft.amount, true, currency)}",
            fontWeight = FontWeight.Bold,
            color = if (draft.type == TransactionType.INCOME) tokens.incomeColor else tokens.expenseColor,
          )
          if (draft.note.isNotBlank()) {
            Text("توضیحات: ${draft.note}", style = MaterialTheme.typography.bodySmall, color = tokens.onGlassSecondary)
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = { onConfirmSaveDraft(draft) },
              enabled = draft.amount > 0L,
              colors = ButtonDefaults.buttonColors(containerColor = tokens.incomeColor, contentColor = Color.White),
              modifier = Modifier.weight(1f).height(48.dp).testTag("ai_save_draft_button"),
            ) { Text("ذخیره تراکنش") }
            OutlinedButton(
              onClick = onDismissDraft,
              modifier = Modifier.height(48.dp),
            ) { Text("لغو") }
          }
        }
      }
    }

    if (mode == "SMART") {
      GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            "تراکنش را به زبان فارسی بنویسید یا تصویر فاکتور را انتخاب کنید:",
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.onGlassPrimary,
            fontWeight = FontWeight.SemiBold,
          )
          GlassInputField(
            value = input,
            onValueChange = { input = it },
            label = "مثلاً: ۳۵۰ هزار تومان خرید سوپرمارکت",
            singleLine = false,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = { onParseText(input, currency) },
              enabled = !isBusy && input.isNotBlank(),
              colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = Color.White),
              modifier = Modifier.weight(1f).height(50.dp).testTag("ai_parse_text_button"),
            ) {
              if (isBusy) CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
              else {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("تحلیل متن")
              }
            }
            OutlinedButton(
              onClick = {
                photoPicker.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
              },
              enabled = !isBusy,
              modifier = Modifier.weight(1f).height(50.dp).testTag("ai_pick_invoice_button"),
            ) {
              Icon(Icons.Rounded.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("انتخاب فاکتور")
            }
          }
        }
      }
      Spacer(Modifier.height(100.dp))
    } else {
      val quickPrompts = listOf(
        "هزینه‌های این ماه من را تحلیل کن و بگو کجا می‌توانم صرفه‌جویی کنم.",
        "بر اساس وضعیت فعلی، چطور برای پس‌انداز ماهانه برنامه‌ریزی کنم؟",
        "خرج ماه آینده من را بر اساس روند فعلی پیش‌بینی کن.",
      )
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(bottom = 8.dp),
      ) {
        items(quickPrompts) { qp ->
          AssistChip(
            onClick = { onAskAi(qp, financialContext) },
            label = { Text(qp.take(26) + "…", maxLines = 1) },
            leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
          )
        }
      }

      LazyColumn(
        modifier = Modifier.weight(1f),
        contentPadding = PaddingValues(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (messages.isEmpty() && streamingText == null) {
          item {
            EmptyModuleState("هر سوال مالی به فارسی بپرسید یا از پیشنهادهای سریع بالا استفاده کنید.")
          }
        }
        items(messages, key = { it.id }) { msg ->
          Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = if (msg.isUser) Alignment.CenterStart else Alignment.CenterEnd,
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth(0.9f)
                .clip(RoundedCornerShape(18.dp))
                .background(
                  if (msg.isUser) tokens.primaryAccent.copy(alpha = 0.25f) else tokens.glassFillTop,
                )
                .border(1.dp, tokens.glassBorderStart.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                .padding(12.dp),
            ) {
              Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = tokens.onGlassPrimary)
            }
          }
        }
        if (streamingText != null) {
          item {
            Box(
              modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(18.dp))
                .background(tokens.glassFillTop)
                .border(1.dp, tokens.primaryAccent.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                .padding(12.dp),
            ) {
              if (streamingText.isEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = tokens.primaryAccent)
                  Text("در حال تحلیل هوشمند...", color = tokens.onGlassSecondary)
                }
              } else {
                Text(streamingText, style = MaterialTheme.typography.bodyMedium, color = tokens.onGlassPrimary)
              }
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 96.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        GlassInputField(
          value = input,
          onValueChange = { input = it },
          label = "سوال مالی شما...",
          modifier = Modifier.weight(1f),
        )
        IconButton(
          onClick = {
            val txt = input
            input = ""
            onAskAi(txt, financialContext)
          },
          enabled = !isBusy && input.isNotBlank(),
          modifier = Modifier
            .size(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.primaryAccent)
            .testTag("ai_send_chat_button"),
        ) {
          Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "ارسال", tint = Color.White)
        }
      }
    }
  }
}
