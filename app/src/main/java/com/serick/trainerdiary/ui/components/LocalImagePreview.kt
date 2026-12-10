package com.serick.trainerdiary.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.serick.trainerdiary.storage.ManagedImageStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun LocalImagePreview(
    path: String?,
    imageStore: ManagedImageStore,
    modifier: Modifier = Modifier,
    clipShape: Shape = RoundedCornerShape(0.dp),
    placeholderTag: String,
    imageTag: String? = null,
    contentDescription: String? = null,
    placeholderContent: @Composable () -> Unit = {
        Text("Нет изображения", color = MaterialTheme.colorScheme.onSurfaceVariant)
    },
) {
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = path) {
        value = path?.let { imageStore.loadSampledBitmap(it, MAX_PREVIEW_DIMENSION) }
    }
    if (bitmap == null) {
        Box(
            modifier = modifier
                .clip(clipShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .testTag(placeholderTag),
            contentAlignment = Alignment.Center,
        ) {
            placeholderContent()
        }
    } else {
        Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .clip(clipShape)
                .then(imageTag?.let(Modifier::testTag) ?: Modifier),
        )
    }
}

@Composable
fun LocalUriPreview(
    uri: android.net.Uri,
    modifier: Modifier = Modifier,
    clipShape: Shape = RoundedCornerShape(0.dp),
    placeholderTag: String,
    imageTag: String? = null,
    contentDescription: String? = null,
    placeholderContent: @Composable () -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = uri.toString()) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val bounds = android.graphics.BitmapFactory.Options().apply {
                        inJustDecodeBounds = true
                    }
                    android.graphics.BitmapFactory.decodeStream(stream, null, bounds)
                    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                        return@runCatching null
                    }
                    val sampleSize = calculateInSampleSize(
                        width = bounds.outWidth,
                        height = bounds.outHeight,
                        maxDimension = MAX_PREVIEW_DIMENSION,
                    )
                    context.contentResolver.openInputStream(uri)?.use { sampledStream ->
                        android.graphics.BitmapFactory.decodeStream(
                            sampledStream,
                            null,
                            android.graphics.BitmapFactory.Options().apply {
                                inSampleSize = sampleSize
                                inPreferredConfig = Bitmap.Config.RGB_565
                            },
                        )
                    }
                }
            }.getOrNull()
        }
    }
    if (bitmap == null) {
        Box(
            modifier = modifier
                .clip(clipShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .testTag(placeholderTag),
            contentAlignment = Alignment.Center,
        ) {
            placeholderContent()
        }
    } else {
        Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .clip(clipShape)
                .then(imageTag?.let(Modifier::testTag) ?: Modifier),
        )
    }
}

private const val MAX_PREVIEW_DIMENSION = 512

private fun calculateInSampleSize(width: Int, height: Int, maxDimension: Int): Int {
    var sampleSize = 1
    while (width / sampleSize > maxDimension || height / sampleSize > maxDimension) {
        sampleSize *= 2
    }
    return sampleSize
}
