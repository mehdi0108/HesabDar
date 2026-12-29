package com.example.ui.screens.modules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.auth.BiometricHelper
import com.example.auth.findFragmentActivity
import com.example.data.AppPreferences
import com.example.ui.components.GlassAtmosphereBackground
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalGlassTokens

@Composable
fun PinLockOverlay(
  storedHash: String,
  biometricEnabled: Boolean,
  onUnlocked: () -> Unit,
) {
  val tokens = LocalGlassTokens.current
  val context = LocalContext.current
  val activity = remember(context) { context.findFragmentActivity() }
  val canUseBiometric = remember(context, biometricEnabled, activity) {
    biometricEnabled && activity != null && BiometricHelper.isAvailable(context)
  }

  var pin by remember { mutableStateOf("") }
  var wrong by remember { mutableStateOf(false) }
  var bioError by remember { mutableStateOf<String?>(null) }

  fun launchBiometric() {
    val host = activity ?: return
    bioError = null
    BiometricHelper.authenticate(
      activity = host,
      onSuccess = onUnlocked,
      onError = { bioError = it },
    )
  }

  LaunchedEffect(canUseBiometric) {
    if (canUseBiometric) {
      launchBiometric()
    }
  }

  GlassAtmosphereBackground {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(24.dp),
      contentAlignment = Alignment.Center,
    ) {
      GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 28.dp) {
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            imageVector = if (canUseBiometric) Icons.Rounded.Fingerprint else Icons.Rounded.Lock,
            contentDescription = "قفل برنامه",
            tint = tokens.primaryAccent,
            modifier = Modifier.size(48.dp),
          )
          Text(
            text = "حسابدار قفل است",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = tokens.onGlassPrimary,
          )
          Text(
            text = if (canUseBiometric) {
              "با اثر انگشت/چهره یا رمز ۴ رقمی وارد شوید"
            } else {
              "برای ورود رمز ۴ رقمی خود را وارد کنید"
            },
            style = MaterialTheme.typography.bodySmall,
            color = tokens.onGlassSecondary,
            textAlign = TextAlign.Center,
          )

          if (storedHash.isNotBlank()) {
            GlassInputField(
              value = pin,
              onValueChange = {
                pin = it.take(4)
                wrong = false
              },
              label = "رمز ۴ رقمی",
              isNumber = true,
            )
            if (wrong) {
              Text(
                text = "رمز وارد شده اشتباه است",
                color = tokens.expenseColor,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
              )
            }
            Spacer(Modifier.height(2.dp))
            Button(
              onClick = {
                if (AppPreferences.verifyPin(pin, storedHash)) {
                  onUnlocked()
                } else {
                  wrong = true
                  pin = ""
                }
              },
              enabled = pin.length == 4,
              colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = Color.White),
              modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("pin_unlock_button"),
            ) {
              Text("ورود با رمز", fontWeight = FontWeight.Bold)
            }
          }

          if (canUseBiometric) {
            OutlinedButton(
              onClick = { launchBiometric() },
              modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("biometric_unlock_button"),
            ) {
              Icon(Icons.Rounded.Fingerprint, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text("باز کردن با اثر انگشت / چهره", fontWeight = FontWeight.Bold)
            }
          }
          if (bioError != null) {
            Text(bioError ?: "", color = tokens.expenseColor, style = MaterialTheme.typography.labelSmall)
          }
        }
      }
    }
  }
}
