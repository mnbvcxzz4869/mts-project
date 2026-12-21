package com.medical.dosely.ui.screens.scanner

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.medical.dosely.ui.theme.DoselyColors
import java.io.File

@Composable
fun CameraView(
    message: String,
    busy: Boolean,
    onAlbum: () -> Unit,
    onPhoto: (Uri) -> Unit,
    modifier: Modifier,
    topPadding: Dp = 0.dp,
    bottomControlsPadding: Dp = 0.dp
) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var allowed by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED)
    }
    var flash by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed = it }
    val controller = remember { LifecycleCameraController(context) }

    LaunchedEffect(Unit) { if (!allowed) permission.launch(Manifest.permission.CAMERA) }
    DisposableEffect(allowed, owner) {
        if (allowed) controller.bindToLifecycle(owner)
        onDispose { controller.unbind() }
    }

    fun takePhoto() {
        val file = File(context.cacheDir, "label.jpg")
        controller.takePicture(
            ImageCapture.OutputFileOptions.Builder(file).build(),
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(results: ImageCapture.OutputFileResults) = onPhoto(Uri.fromFile(file))
                override fun onError(e: ImageCaptureException) {
                    Log.e("Camera", "Capture failed", e)
                }
            })
    }

    Box(modifier.clipToBounds()) {
        if (allowed) AndroidView(
            factory = { PreviewView(it).apply { this.controller = controller } },
            modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().padding(44.dp, 64.dp + topPadding, 44.dp, 120.dp + bottomControlsPadding)
            .border(2.dp, DoselyColors.Neutral, RoundedCornerShape(24.dp)))
        Surface(Modifier.align(Alignment.TopCenter).padding(start = 72.dp, end = 72.dp, top = 12.dp + topPadding, bottom = 12.dp),
            shape = RoundedCornerShape(16.dp),
            color = DoselyColors.Neutral) {
            Text(if (allowed) message else "Camera permission is off. Use the album instead.",
                Modifier.padding(12.dp, 8.dp), color = DoselyColors.PrimaryText)
        }
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 20.dp + bottomControlsPadding),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            RoundButton("Album", !busy, onAlbum)
            Button(onClick = ::takePhoto, enabled = allowed && !busy, shape = CircleShape,
                border = BorderStroke(6.dp, DoselyColors.Neutral),
                colors = ButtonDefaults.buttonColors(containerColor = DoselyColors.Ping),
                modifier = Modifier.size(76.dp)) {}
            RoundButton(if (flash) "Flash on" else "Flash", allowed) {
                flash = !flash
                controller.enableTorch(flash)
            }
        }
    }
}

@Composable
private fun RoundButton(text: String, enabled: Boolean, onClick: () -> Unit) =
    TextButton(onClick, enabled = enabled, modifier = Modifier.width(96.dp)
        .background(DoselyColors.Neutral, CircleShape)) {
        Text(text, color = DoselyColors.PrimaryText)
    }
