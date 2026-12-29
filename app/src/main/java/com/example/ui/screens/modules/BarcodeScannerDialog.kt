package com.example.ui.screens.modules

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.LocalGlassTokens
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

@OptIn(ExperimentalGetImage::class)
@Composable
fun BarcodeScannerDialog(
  onBarcodeScanned: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val tokens = LocalGlassTokens.current
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  var hasPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED,
    )
  }
  var scannedOnce by remember { mutableStateOf(false) }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasPermission = granted
  }

  LaunchedEffect(Unit) {
    if (!hasPermission) {
      permissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  Dialog(onDismissRequest = onDismiss) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(26.dp))
        .background(tokens.glassStrongFill)
        .border(1.dp, tokens.glassBorderStart.copy(alpha = 0.5f), RoundedCornerShape(26.dp))
        .padding(16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "اسکن بارکد کالا",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = tokens.onGlassPrimary,
      )

      if (hasPermission) {
        val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
        val barcodeScanner = remember { BarcodeScanning.getClient() }
        val previewView = remember { PreviewView(context) }

        DisposableEffect(lifecycleOwner) {
          val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
          val listener = Runnable {
            try {
              val cameraProvider = cameraProviderFuture.get()
              val preview = Preview.Builder().build().also {
                it.surfaceProvider = previewView.surfaceProvider
              }
              val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also { imageAnalysis ->
                  imageAnalysis.setAnalyzer(analysisExecutor) { imageProxy ->
                    val mediaImage = imageProxy.image
                    if (mediaImage != null && !scannedOnce) {
                      val input = InputImage.fromMediaImage(
                        mediaImage,
                        imageProxy.imageInfo.rotationDegrees,
                      )
                      barcodeScanner.process(input)
                        .addOnSuccessListener { barcodes ->
                          val value = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                          if (!value.isNullOrBlank() && !scannedOnce) {
                            scannedOnce = true
                            onBarcodeScanned(value)
                          }
                        }
                        .addOnFailureListener { e ->
                          Log.w("BarcodeScanner", "Barcode scan failed", e)
                        }
                        .addOnCompleteListener {
                          imageProxy.close()
                        }
                    } else {
                      imageProxy.close()
                    }
                  }
                }
              cameraProvider.unbindAll()
              cameraProvider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                analysis,
              )
            } catch (e: Exception) {
              Log.e("BarcodeScanner", "Failed to start CameraX", e)
            }
          }
          cameraProviderFuture.addListener(listener, ContextCompat.getMainExecutor(context))

          onDispose {
            runCatching { cameraProviderFuture.get().unbindAll() }
            runCatching { barcodeScanner.close() }
            analysisExecutor.shutdown()
          }
        }

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(260.dp)
            .clip(RoundedCornerShape(20.dp))
            .border(2.dp, tokens.primaryAccent, RoundedCornerShape(20.dp)),
          contentAlignment = Alignment.Center,
        ) {
          AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize(),
          )
          Box(
            modifier = Modifier
              .size(width = 210.dp, height = 110.dp)
              .border(2.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(14.dp)),
          )
        }
        Text(
          text = "بارکد کالا را داخل کادر قرار دهید",
          style = MaterialTheme.typography.bodySmall,
          color = tokens.onGlassSecondary,
        )
      } else {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.CameraAlt,
            contentDescription = null,
            tint = tokens.primaryAccent,
            modifier = Modifier.size(44.dp),
          )
          Text(
            text = "برای اسکن بارکد، دسترسی دوربین لازم است.",
            textAlign = TextAlign.Center,
            color = tokens.onGlassPrimary,
          )
          Button(
            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = Color.White),
          ) { Text("اجازه دسترسی دوربین") }
        }
      }

      TextButton(onClick = onDismiss) {
        Text("بستن", color = tokens.onGlassPrimary, fontWeight = FontWeight.Bold)
      }
    }
  }
}
