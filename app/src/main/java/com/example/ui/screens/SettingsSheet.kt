package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.auth.onGoogleSignInClicked
import com.example.data.ThemeConfig
import com.example.data.model.UserSettings
import com.example.ui.theme.LocalGlassTokens
import com.example.util.JalaliCalendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
  userEmail: String?,
  userDisplayName: String?,
  localPendingCount: Int,
  isSyncing: Boolean,
  themeConfig: ThemeConfig,
  userSettings: UserSettings,
  onCurrencyChange: (String) -> Unit,
  onSignInSuccess: () -> Unit,
  onSyncNow: () -> Unit,
  onSignOutClick: () -> Unit,
  onOpenThemeStudio: () -> Unit,
  onOpenBudgetSettings: () -> Unit,
  onDismiss: () -> Unit,
) {
  val tokens = LocalGlassTokens.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var isSigningIn by remember { mutableStateOf(false) }
  var authError by remember { mutableStateOf<String?>(null) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = tokens.glassStrongFill,
    contentColor = tokens.onGlassPrimary,
    shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
              Brush.linearGradient(listOf(tokens.primaryAccent, tokens.secondaryAccent)),
            ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Rounded.Settings, contentDescription = null, tint = Color.White)
        }
        Spacer(Modifier.width(12.dp))
        Column {
          Text(
            text = "تنظیمات و حساب ابری",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = tokens.onGlassPrimary,
          )
          Text(
            text = "پشتیبان‌گیری، واحد پول، تم شیشه‌ای و بودجه",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.onGlassSecondary,
          )
        }
      }

      // Direct Currency Toggle (تومان / ریال)
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(20.dp))
          .background(tokens.onGlassPrimary.copy(alpha = 0.06f))
          .border(1.dp, tokens.glassBorderStart.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
          .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(36.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(tokens.primaryAccent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.CurrencyExchange,
              contentDescription = "تغییر واحد پول",
              tint = tokens.primaryAccent,
              modifier = Modifier.size(20.dp),
            )
          }
          Spacer(Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "واحد پول",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = tokens.onGlassPrimary,
            )
            Text(
              text = "انتخاب نمایش مبالغ به تومان یا ریال",
              style = MaterialTheme.typography.labelSmall,
              color = tokens.onGlassSecondary,
            )
          }
        }

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.onGlassPrimary.copy(alpha = 0.06f))
            .padding(4.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf("تومان", "ریال").forEach { unit ->
            val selected = userSettings.currency == unit
            Box(
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (selected) tokens.primaryAccent else Color.Transparent)
                .clickable {
                  if (!selected) onCurrencyChange(unit)
                }
                .testTag(if (unit == "تومان") "settings_currency_toman" else "settings_currency_rial"),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = unit,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (selected) Color.White else tokens.onGlassSecondary,
              )
            }
          }
        }
      }

      // Cloud Email Backup Card
      val signedIn = !userEmail.isNullOrBlank() || !userDisplayName.isNullOrBlank()
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(22.dp))
          .background(
            if (signedIn) tokens.incomeSurface
            else tokens.onGlassPrimary.copy(alpha = 0.06f),
          )
          .border(
            width = 1.dp,
            color = if (signedIn) tokens.incomeColor.copy(alpha = 0.35f)
            else tokens.glassBorderStart.copy(alpha = 0.35f),
            shape = RoundedCornerShape(22.dp),
          )
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(42.dp)
              .clip(CircleShape)
              .background(
                if (signedIn) tokens.incomeColor.copy(alpha = 0.22f)
                else tokens.primaryAccent.copy(alpha = 0.18f),
              ),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = if (signedIn) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
              contentDescription = null,
              tint = if (signedIn) tokens.incomeColor else tokens.primaryAccent,
              modifier = Modifier.size(22.dp),
            )
          }
          Spacer(Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = if (signedIn) "متصل به فضای ابری" else "ذخیره‌سازی محلی (بدون ایمیل)",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = tokens.onGlassPrimary,
            )
            Text(
              text = if (signedIn) {
                userEmail ?: userDisplayName ?: "حساب گوگل متصل"
              } else if (localPendingCount > 0) {
                "${JalaliCalendar.toPersianDigits(localPendingCount)} تراکنش روی دستگاه ذخیره شده است"
              } else {
                "برای پشتیبان‌گیری و انتقال داده‌ها وارد شوید"
              },
              style = MaterialTheme.typography.labelSmall,
              color = tokens.onGlassSecondary,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        if (!signedIn) {
          Text(
            text = "با ورود به حساب گوگل، تمام هزینه‌ها، درآمدها و تنظیمات ثبت‌شده روی دستگاه به‌صورت خودکار به ایمیل شما منتقل و همگام‌سازی می‌شوند.",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.onGlassSecondary,
          )

          if (authError != null) {
            Text(
              text = authError ?: "",
              style = MaterialTheme.typography.labelSmall,
              color = tokens.expenseColor,
            )
          }

          Button(
            onClick = {
              isSigningIn = true
              authError = null
              onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                  isSigningIn = false
                  onSignInSuccess()
                },
                onAuthError = { msg ->
                  isSigningIn = false
                  authError = msg
                },
                scope = scope,
                onAuthCancelled = { isSigningIn = false },
              )
            },
            enabled = !isSigningIn,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = tokens.primaryAccent,
              contentColor = Color.White,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("settings_google_sign_in_button"),
          ) {
            if (isSigningIn) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = Color.White,
                strokeWidth = 2.dp,
              )
              Spacer(Modifier.width(8.dp))
              Text("در حال اتصال...", style = MaterialTheme.typography.titleSmall)
            } else {
              Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(20.dp))
              Spacer(Modifier.width(8.dp))
              Text(
                text = "ورود با گوگل و ذخیره همه اطلاعات",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        } else {
          if (localPendingCount > 0 || isSyncing) {
            Button(
              onClick = onSyncNow,
              enabled = !isSyncing,
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = tokens.incomeColor,
                contentColor = Color.White,
              ),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("settings_sync_now_button"),
            ) {
              if (isSyncing) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  color = Color.White,
                  strokeWidth = 2.dp,
                )
                Spacer(Modifier.width(8.dp))
                Text("در حال انتقال به فضای ابری...")
              } else {
                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("انتقال ${JalaliCalendar.toPersianDigits(localPendingCount)} تراکنش باقیمانده")
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
          ) {
            TextButton(
              onClick = onSignOutClick,
              modifier = Modifier.testTag("settings_sign_out_button"),
            ) {
              Icon(
                Icons.AutoMirrored.Rounded.Logout,
                contentDescription = null,
                tint = tokens.expenseColor,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = "خروج از حساب ایمیل",
                color = tokens.expenseColor,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }
      }

      // Theme Studio Entry
      SettingsMenuRow(
        icon = Icons.Rounded.Palette,
        title = "استودیو تم شیشه‌ای",
        subtitle = "${themeConfig.colorTheme.titleFa} • ${themeConfig.brightnessMode.labelFa} • ${themeConfig.frostLevel.labelFa}",
        tint = tokens.primaryAccent,
        onClick = {
          onDismiss()
          onOpenThemeStudio()
        },
        testTag = "settings_theme_row",
      )

      // Budget Entry
      SettingsMenuRow(
        icon = Icons.Rounded.Tune,
        title = "بودجه ماهانه",
        subtitle = if (userSettings.monthlyBudget > 0L) {
          JalaliCalendar.formatAmount(userSettings.monthlyBudget, true, userSettings.currency)
        } else {
          "بدون سقف بودجه ماهانه"
        },
        tint = tokens.secondaryAccent,
        onClick = {
          onDismiss()
          onOpenBudgetSettings()
        },
        testTag = "settings_budget_row",
      )

      // Creator / About Card (سازنده: مهدی رهنما)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(20.dp))
          .background(
            Brush.horizontalGradient(
              listOf(
                tokens.primaryAccent.copy(alpha = 0.16f),
                tokens.secondaryAccent.copy(alpha = 0.12f),
              ),
            ),
          )
          .border(
            width = 1.dp,
            brush = Brush.linearGradient(listOf(tokens.glassBorderStart, tokens.primaryAccent.copy(alpha = 0.35f))),
            shape = RoundedCornerShape(20.dp),
          )
          .padding(horizontal = 16.dp, vertical = 14.dp)
          .testTag("creator_info_card"),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(
              Brush.linearGradient(listOf(tokens.primaryAccent, tokens.secondaryAccent)),
            ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Person,
            contentDescription = "سازنده برنامه",
            tint = Color.White,
            modifier = Modifier.size(22.dp),
          )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "درباره سازنده",
            style = MaterialTheme.typography.labelSmall,
            color = tokens.onGlassSecondary,
          )
          Text(
            text = "سازنده: مهدی رهنما",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = tokens.onGlassPrimary,
          )
        }
        Text(
          text = "نسخه ۱.۰",
          style = MaterialTheme.typography.labelSmall,
          color = tokens.onGlassSecondary,
        )
      }

      Spacer(Modifier.height(8.dp))
    }
  }
}

@Composable
private fun SettingsMenuRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  tint: Color,
  onClick: () -> Unit,
  testTag: String,
) {
  val tokens = LocalGlassTokens.current
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .background(tokens.onGlassPrimary.copy(alpha = 0.06f))
      .border(1.dp, tokens.glassBorderStart.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 14.dp, vertical = 14.dp)
      .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = Modifier
        .size(40.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(tint.copy(alpha = 0.18f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(20.dp))
    }
    Spacer(Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = tokens.onGlassPrimary,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = tokens.onGlassSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    Icon(
      imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
      contentDescription = null,
      tint = tokens.onGlassSecondary,
    )
  }
}
