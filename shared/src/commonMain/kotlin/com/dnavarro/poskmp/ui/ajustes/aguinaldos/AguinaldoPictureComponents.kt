package com.dnavarro.poskmp.ui.ajustes.aguinaldos

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.dnavarro.poskmp.data.AguinaldoPictureLoader
import com.dnavarro.poskmp.domain.model.AguinaldoPicture
import com.dnavarro.poskmp.domain.model.MAX_AGUINALDO_PICTURES
import com.dnavarro.poskmp.theme.ShapeDefaults
import com.dnavarro.poskmp.util.QuoteShareHelper
import com.dnavarro.poskmp.util.decodePictureBitmap
import com.dnavarro.poskmp.util.isAndroid
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import poskmp.shared.generated.resources.Res
import poskmp.shared.generated.resources.aguinaldo_picture_load_failed
import poskmp.shared.generated.resources.aguinaldo_picture_retry_button
import poskmp.shared.generated.resources.aguinaldo_picture_viewer_counter_fmt
import poskmp.shared.generated.resources.aguinaldo_picture_viewer_next_desc
import poskmp.shared.generated.resources.aguinaldo_picture_viewer_previous_desc
import poskmp.shared.generated.resources.aguinaldo_picture_viewer_title
import poskmp.shared.generated.resources.aguinaldo_pictures_preview_desc
import poskmp.shared.generated.resources.aguinaldo_pictures_remove_desc
import poskmp.shared.generated.resources.aguinaldo_quote_share_button
import poskmp.shared.generated.resources.back
import poskmp.shared.generated.resources.close
import poskmp.shared.generated.resources.close_button
import poskmp.shared.generated.resources.share
import poskmp.shared.generated.resources.sync
import poskmp.shared.generated.resources.warning
import com.dnavarro.poskmp.ui.components.AppDialog

sealed interface AguinaldoPictureSource {
    val key: String
    val mimeType: String

    data class LocalBytes(
        override val key: String,
        val bytes: ByteArray,
        override val mimeType: String = "image/webp"
    ) : AguinaldoPictureSource {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other == null || this::class != other::class) return false
            other as LocalBytes
            if (key != other.key) return false
            if (mimeType != other.mimeType) return false
            if (!bytes.contentEquals(other.bytes)) return false
            return true
        }

        override fun hashCode(): Int {
            var result = key.hashCode()
            result = 31 * result + mimeType.hashCode()
            result = 31 * result + bytes.contentHashCode()
            return result
        }
    }

    data class Stored(
        val picture: AguinaldoPicture
    ) : AguinaldoPictureSource {
        override val key: String
            get() = "stored:${picture.id}:${picture.storagePath}"
        override val mimeType: String
            get() = picture.mimeType
    }
}

fun AguinaldoDraftPicture.toPictureSource(): AguinaldoPictureSource {
    val bytes = localBytes
    return if (bytes != null) {
        AguinaldoPictureSource.LocalBytes(
            key = draftKey,
            bytes = bytes,
            mimeType = mimeType
        )
    } else {
        AguinaldoPictureSource.Stored(
            AguinaldoPicture(
                id = existingId ?: draftKey,
                aguinaldoId = "",
                storagePath = storagePath.orEmpty(),
                mimeType = mimeType,
                fileSizeBytes = fileSizeBytes,
                sortOrder = sortOrder,
                isActive = true,
                localFilePath = localFilePath
            )
        )
    }
}

fun AguinaldoPicture.toPictureSource(): AguinaldoPictureSource =
    AguinaldoPictureSource.Stored(this)

private sealed interface PictureLoadState {
    data object Loading : PictureLoadState
    class Loaded(val bitmap: ImageBitmap, val bytes: ByteArray? = null) : PictureLoadState
    data object Failed : PictureLoadState
}

@Composable
private fun rememberLoadedPictureState(
    source: AguinaldoPictureSource,
    pictureLoader: AguinaldoPictureLoader?,
    maxDimension: Int,
    retryTrigger: Int = 0,
    retainBytes: Boolean = false
): PictureLoadState {
    return produceState<PictureLoadState>(
        initialValue = PictureLoadState.Loading,
        key1 = source.key,
        key2 = pictureLoader,
        key3 = retryTrigger
    ) {
        value = PictureLoadState.Loading
        val bytes = when (source) {
            is AguinaldoPictureSource.LocalBytes -> source.bytes
            is AguinaldoPictureSource.Stored -> {
                if (pictureLoader == null) {
                    null
                } else {
                    try {
                        pictureLoader.loadPictureBytes(source.picture)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        null
                    }
                }
            }
        }
        val bitmap = if (bytes != null && bytes.isNotEmpty()) {
            withContext(Dispatchers.Default) {
                decodePictureBitmap(bytes, maxDimension = maxDimension)
            }
        } else {
            null
        }
        value = if (bitmap != null) {
            PictureLoadState.Loaded(bitmap = bitmap, bytes = if (retainBytes) bytes else null)
        } else {
            PictureLoadState.Failed
        }
    }.value
}

@Composable
fun AguinaldoPictureThumbnail(
    source: AguinaldoPictureSource,
    pictureLoader: AguinaldoPictureLoader?,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    contentDescription: String? = null,
    onClick: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
    removeEnabled: Boolean = true
) {
    val loadState = rememberLoadedPictureState(
        source = source,
        pictureLoader = pictureLoader,
        maxDimension = 256
    )

    Box(modifier = modifier.size(size)) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(8.dp))
                .then(
                    if (onClick != null) {
                        Modifier.clickable(onClick = onClick)
                    } else {
                        Modifier
                    }
                ),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                when (loadState) {
                    PictureLoadState.Loading -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    }
                    is PictureLoadState.Loaded -> {
                        Image(
                            bitmap = loadState.bitmap,
                            contentDescription = contentDescription,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    PictureLoadState.Failed -> {
                        Icon(
                            painter = painterResource(Res.drawable.warning),
                            contentDescription = contentDescription,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        if (onRemove != null) {
            Surface(
                onClick = onRemove,
                enabled = removeEnabled,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(20.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(Res.drawable.close),
                        contentDescription = stringResource(Res.string.aguinaldo_pictures_remove_desc),
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AguinaldoPictureStrip(
    pictures: List<AguinaldoPicture>,
    pictureLoader: AguinaldoPictureLoader?,
    onPictureClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    thumbnailSize: Dp = 44.dp
) {
    val capped = remember(pictures) { pictures.take(MAX_AGUINALDO_PICTURES) }
    if (capped.isEmpty()) return

    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        capped.forEachIndexed { index, pic ->
            AguinaldoPictureThumbnail(
                source = pic.toPictureSource(),
                pictureLoader = pictureLoader,
                size = thumbnailSize,
                contentDescription = stringResource(
                    Res.string.aguinaldo_pictures_preview_desc,
                    index + 1,
                    capped.size
                ),
                onClick = { onPictureClick(index) }
            )
        }
    }
}

@Composable
fun AguinaldoPictureViewerDialog(
    pictures: List<AguinaldoPictureSource>,
    initialIndex: Int = 0,
    title: String? = null,
    pictureLoader: AguinaldoPictureLoader? = null,
    onDismiss: () -> Unit
) {
    val capped = remember(pictures) { pictures.take(MAX_AGUINALDO_PICTURES) }
    if (capped.isEmpty()) return

    val sourceKeys = remember(capped) { capped.map { it.key } }
    val pagerState = rememberPagerState(
        initialPage = initialIndex.coerceIn(0, capped.lastIndex),
        pageCount = { capped.size }
    )
    LaunchedEffect(sourceKeys) {
        val targetPage = initialIndex.coerceIn(0, capped.lastIndex)
        if (pagerState.currentPage != targetPage) {
            pagerState.scrollToPage(targetPage)
        }
    }

    val coroutineScope = rememberCoroutineScope()
    val clampedIndex = pagerState.currentPage.coerceIn(0, capped.lastIndex)
    val currentSource = capped[clampedIndex]
    val loadedBytesByKey = remember(sourceKeys) { mutableStateMapOf<String, ByteArray>() }
    val currentBytes = when (currentSource) {
        is AguinaldoPictureSource.LocalBytes -> currentSource.bytes
        is AguinaldoPictureSource.Stored -> loadedBytesByKey[currentSource.key]
    }
    var shareFeedback by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    LaunchedEffect(clampedIndex) {
        shareFeedback = null
    }

    val resolvedTitle = title?.takeIf { it.isNotBlank() }
        ?: stringResource(Res.string.aguinaldo_picture_viewer_title)
    val swipeEnabled = remember { isAndroid() } && capped.size > 1

    AppDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 900.dp)
                .fillMaxWidth(0.94f)
                .heightIn(min = 360.dp, max = 760.dp),
            shape = ShapeDefaults.cardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = resolvedTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(
                                Res.string.aguinaldo_picture_viewer_counter_fmt,
                                clampedIndex + 1,
                                capped.size
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(
                            painter = painterResource(Res.drawable.close),
                            contentDescription = stringResource(Res.string.close_button)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    HorizontalPager(
                        state = pagerState,
                        userScrollEnabled = swipeEnabled,
                        key = { index -> capped[index].key },
                        modifier = Modifier.fillMaxSize()
                    ) { pageIndex ->
                        val pageSource = capped[pageIndex]
                        var retryTrigger by remember(pageSource.key) { mutableIntStateOf(0) }
                        val loadState = rememberLoadedPictureState(
                            source = pageSource,
                            pictureLoader = pictureLoader,
                            maxDimension = 1920,
                            retryTrigger = retryTrigger,
                            retainBytes = true
                        )

                        LaunchedEffect(pageSource.key, loadState) {
                            if (loadState is PictureLoadState.Loaded && loadState.bytes != null) {
                                loadedBytesByKey[pageSource.key] = loadState.bytes
                            }
                        }

                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            when (loadState) {
                                PictureLoadState.Loading -> {
                                    CircularProgressIndicator()
                                }
                                is PictureLoadState.Loaded -> {
                                    Image(
                                        bitmap = loadState.bitmap,
                                        contentDescription = stringResource(
                                            Res.string.aguinaldo_pictures_preview_desc,
                                            pageIndex + 1,
                                            capped.size
                                        ),
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(8.dp)
                                    )
                                }
                                PictureLoadState.Failed -> {
                                    Column(
                                        modifier = Modifier
                                            .widthIn(max = 340.dp)
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(Res.drawable.warning),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(36.dp)
                                        )
                                        Text(
                                            text = stringResource(Res.string.aguinaldo_picture_load_failed),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                        OutlinedButton(onClick = { retryTrigger++ }) {
                                            Icon(
                                                painter = painterResource(Res.drawable.sync),
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(stringResource(Res.string.aguinaldo_picture_retry_button))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (capped.size > 1) {
                        FilledTonalIconButton(
                            onClick = {
                                if (clampedIndex > 0) {
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(clampedIndex - 1)
                                    }
                                }
                            },
                            enabled = clampedIndex > 0,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.85f)
                            ),
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(8.dp)
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.back),
                                contentDescription = stringResource(Res.string.aguinaldo_picture_viewer_previous_desc)
                            )
                        }

                        FilledTonalIconButton(
                            onClick = {
                                if (clampedIndex < capped.lastIndex) {
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(clampedIndex + 1)
                                    }
                                }
                            },
                            enabled = clampedIndex < capped.lastIndex,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.85f)
                            ),
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(8.dp)
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.back),
                                contentDescription = stringResource(Res.string.aguinaldo_picture_viewer_next_desc),
                                modifier = Modifier.graphicsLayer { scaleX = -1f }
                            )
                        }
                    }
                }

                shareFeedback?.let { (message, isError) ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = {
                            val bytesToShare = currentBytes ?: return@FilledTonalButton
                            val sanitizedTitle = resolvedTitle
                                .replace(Regex("[^a-zA-Z0-9._-]+"), "_")
                                .trim('_')
                                .ifEmpty { "aguinaldo" }
                            shareFeedback = null
                            QuoteShareHelper.shareImage(
                                bytes = bytesToShare,
                                mimeType = currentSource.mimeType,
                                defaultFileName = "${sanitizedTitle}_foto_${clampedIndex + 1}",
                                title = resolvedTitle,
                                onSuccess = { message ->
                                    if (!isAndroid()) {
                                        shareFeedback = message to false
                                    }
                                },
                                onError = { error ->
                                    shareFeedback = error to true
                                }
                            )
                        },
                        enabled = currentBytes != null && currentBytes.isNotEmpty()
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.share),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(Res.string.aguinaldo_quote_share_button))
                    }

                    TextButton(onClick = onDismiss) {
                        Text(stringResource(Res.string.close_button))
                    }
                }
            }
        }
    }
}
