package com.example.ran_training.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.ran_training.R
import com.example.ran_training.domain.model.MatrixCell
import com.example.ran_training.domain.model.RanMatrix
import com.example.ran_training.domain.model.StimulusItem
import com.example.ran_training.domain.model.StimulusLanguage
import com.example.ran_training.ui.UiTestTags
import com.example.ran_training.ui.settings.ObjectIconPack
import com.example.ran_training.ui.theme.CalmAccentBlue
import com.example.ran_training.ui.theme.CalmAccentContainerLight
import com.example.ran_training.ui.theme.SemanticError
import com.example.ran_training.ui.theme.TestDividerLight
import com.example.ran_training.ui.theme.TestInkHighContrast
import com.example.ran_training.ui.theme.TestSurfacePureWhite
import com.example.ran_training.ui.theme.TestSurfaceWarm
import kotlin.math.ceil

/**
 * Responsive clinical RAN/RAS/Stroop matrix renderer.
 *
 * - In landscape / tablet (or grids with cols < 8), fits the entire matrix on a single screen
 *   without scrolling, auto-scaling typography and icons to maximize legibility.
 * - In portrait on narrow screens when cols >= 8, displays a compact "Rotate for full grid"
 *   hint and comfortable column pagination so symbols are never cramped or tiny.
 */
@Composable
fun RanMatrixGrid(
    matrix: RanMatrix,
    language: StimulusLanguage,
    modifier: Modifier = Modifier,
    highlightedRow: Int? = null,
    pacerCellIndex: Int? = null,
    errorCellIndices: Set<Int> = emptySet(),
    matchedCellIndices: Set<Int> = emptySet(),
    cellInkColors: Map<Int, Long> = emptyMap(),
    increasedLineSpacing: Boolean = false,
    forceLightSurface: Boolean = true,
    objectIconPack: ObjectIconPack = ObjectIconPack.TWEMOJI,
    onCellClick: ((Int) -> Unit)? = null
) {
    val surfaceColor = if (forceLightSurface) TestSurfacePureWhite else MaterialTheme.colorScheme.surface
    val inkColor = if (forceLightSurface) TestInkHighContrast else MaterialTheme.colorScheme.onSurface
    val mutedBorder = if (forceLightSurface) TestDividerLight else MaterialTheme.colorScheme.outlineVariant

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(surfaceColor)
            .testTag(UiTestTags.MatrixGrid)
    ) {
        val isNarrowLargeGrid = matrix.columns >= 8 && maxWidth < 480.dp
        var portraitRowMode by remember(matrix.seed) { mutableStateOf(true) }
        var portraitRowIndex by remember(matrix.seed, matrix.rows) { mutableIntStateOf(0) }

        val colsPerPage = if (isNarrowLargeGrid) {
            (matrix.columns + 1) / 2
        } else {
            matrix.columns
        }
        val totalPages = ceil(matrix.columns.toFloat() / colsPerPage.toFloat()).toInt().coerceAtLeast(1)
        var currentPage by remember(matrix.seed, totalPages) { mutableIntStateOf(0) }
        val safePage = currentPage.coerceIn(0, totalPages - 1)

        // Auto-follow pacer in portrait row mode or paginated column mode
        val effectivePortraitRow = if (isNarrowLargeGrid && portraitRowMode && pacerCellIndex != null) {
            (pacerCellIndex / matrix.columns).coerceIn(0, matrix.rows - 1)
        } else {
            portraitRowIndex.coerceIn(0, matrix.rows - 1)
        }
        val effectivePage = if (isNarrowLargeGrid && !portraitRowMode && pacerCellIndex != null) {
            val pacerCol = pacerCellIndex % matrix.columns
            (pacerCol / colsPerPage).coerceIn(0, totalPages - 1)
        } else {
            safePage
        }

        val startCol = effectivePage * colsPerPage
        val endColExclusive = (startCol + colsPerPage).coerceAtMost(matrix.columns)
        val visibleCols = if (isNarrowLargeGrid && portraitRowMode) {
            colsPerPage
        } else {
            (endColExclusive - startCol).coerceAtLeast(1)
        }

        val hintBarHeight = if (isNarrowLargeGrid) 42.dp else 0.dp
        val rowSpacing = if (increasedLineSpacing) 12.dp else 6.dp
        val colSpacing = 4.dp
        val horizontalPad = 8.dp
        val verticalPad = 6.dp

        val visibleRowsCount = if (isNarrowLargeGrid && portraitRowMode) {
            ceil(matrix.columns.toFloat() / colsPerPage.toFloat()).toInt().coerceAtLeast(1)
        } else {
            matrix.rows
        }

        val availableHeight = (maxHeight - hintBarHeight - verticalPad * 2 - rowSpacing * (visibleRowsCount - 1).coerceAtLeast(0))
            .coerceAtLeast(120.dp)
        val availableWidth = (maxWidth - horizontalPad * 2 - colSpacing * (visibleCols - 1).coerceAtLeast(0))
            .coerceAtLeast(120.dp)

        val cellHeight = availableHeight / visibleRowsCount
        val cellWidth = availableWidth / visibleCols

        var swipeAccum by remember { mutableStateOf(0f) }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = horizontalPad, vertical = verticalPad)
                .then(
                    if (isNarrowLargeGrid && portraitRowMode) {
                        Modifier.pointerInput(matrix.seed, matrix.rows) {
                            detectHorizontalDragGestures(
                                onDragStart = { swipeAccum = 0f },
                                onHorizontalDrag = { _, dragAmount -> swipeAccum += dragAmount },
                                onDragEnd = {
                                    if (swipeAccum < -70f) {
                                        portraitRowIndex = (portraitRowIndex + 1).coerceAtMost(matrix.rows - 1)
                                    } else if (swipeAccum > 70f) {
                                        portraitRowIndex = (portraitRowIndex - 1).coerceAtLeast(0)
                                    }
                                    swipeAccum = 0f
                                }
                            )
                        }
                    } else {
                        Modifier
                    }
                ),
            verticalArrangement = Arrangement.spacedBy(rowSpacing)
        ) {
            if (isNarrowLargeGrid) {
                NarrowPortraitHintBar(
                    portraitRowMode = portraitRowMode,
                    onToggleMode = { portraitRowMode = !portraitRowMode },
                    indicatorText = if (portraitRowMode) {
                        stringResource(R.string.row_indicator_fmt, effectivePortraitRow + 1, matrix.rows)
                    } else {
                        stringResource(R.string.page_indicator_fmt, startCol + 1, endColExclusive, matrix.columns)
                    },
                    canPrev = if (portraitRowMode) effectivePortraitRow > 0 else effectivePage > 0,
                    canNext = if (portraitRowMode) effectivePortraitRow < matrix.rows - 1 else effectivePage < totalPages - 1,
                    onPrev = {
                        if (portraitRowMode) {
                            portraitRowIndex = (effectivePortraitRow - 1).coerceAtLeast(0)
                        } else {
                            currentPage = (effectivePage - 1).coerceAtLeast(0)
                        }
                    },
                    onNext = {
                        if (portraitRowMode) {
                            portraitRowIndex = (effectivePortraitRow + 1).coerceAtMost(matrix.rows - 1)
                        } else {
                            currentPage = (effectivePage + 1).coerceAtMost(totalPages - 1)
                        }
                    },
                    forceLightSurface = forceLightSurface
                )
            }

            if (isNarrowLargeGrid && portraitRowMode) {
                // Row-by-Row Portrait Mode: splits the active row (e.g. 10 items) into 2 crisp 5-item sub-rows
                val rowStart = effectivePortraitRow * matrix.columns
                val rowCells = (0 until matrix.columns).map { c -> matrix.cells[rowStart + c] }
                val subRows = rowCells.chunked(colsPerPage)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(rowSpacing)
                ) {
                    subRows.forEach { subRowCells ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(colSpacing),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            subRowCells.forEach { cell ->
                                RanCellView(
                                    cell = cell,
                                    language = language,
                                    cellWidth = cellWidth,
                                    cellHeight = cellHeight,
                                    defaultInkColor = inkColor,
                                    overrideInkHex = cellInkColors[cell.index],
                                    mutedBorder = mutedBorder,
                                    isPacerActive = pacerCellIndex == cell.index,
                                    hasError = cell.index in errorCellIndices,
                                    isMatched = cell.index in matchedCellIndices,
                                    objectIconPack = objectIconPack,
                                    onClick = onCellClick?.let { handler -> { handler(cell.index) } },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(rowSpacing)
            ) {
                for (rowIdx in 0 until matrix.rows) {
                    val isRowDimmed = highlightedRow != null && highlightedRow != rowIdx
                    val isRowActive = highlightedRow != null && highlightedRow == rowIdx

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .alpha(if (isRowDimmed) 0.22f else 1f)
                            .then(
                                if (isRowActive) {
                                    Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(CalmAccentContainerLight.copy(alpha = 0.45f))
                                        .border(
                                            width = 1.5.dp,
                                            color = CalmAccentBlue.copy(alpha = 0.55f),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .padding(horizontal = 2.dp, vertical = 2.dp)
                                } else {
                                    Modifier
                                }
                            ),
                        horizontalArrangement = Arrangement.spacedBy(colSpacing),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (colIdx in startCol until endColExclusive) {
                            val cell = matrix.cellAt(rowIdx, colIdx)
                            RanCellView(
                                cell = cell,
                                language = language,
                                cellWidth = cellWidth,
                                cellHeight = cellHeight,
                                defaultInkColor = inkColor,
                                overrideInkHex = cellInkColors[cell.index],
                                mutedBorder = mutedBorder,
                                isPacerActive = pacerCellIndex == cell.index,
                                hasError = cell.index in errorCellIndices,
                                isMatched = cell.index in matchedCellIndices,
                                objectIconPack = objectIconPack,
                                onClick = onCellClick?.let { handler -> { handler(cell.index) } },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun NarrowPortraitHintBar(
    portraitRowMode: Boolean,
    onToggleMode: () -> Unit,
    indicatorText: String,
    canPrev: Boolean,
    canNext: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    forceLightSurface: Boolean
) {
    Surface(
        color = if (forceLightSurface) TestSurfaceWarm else MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (forceLightSurface) TestDividerLight else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                color = CalmAccentBlue.copy(alpha = 0.12f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.clickable(onClick = onToggleMode)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ScreenRotation,
                        contentDescription = null,
                        tint = CalmAccentBlue,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(
                            if (portraitRowMode) R.string.portrait_mode_rows else R.string.portrait_mode_cols
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = CalmAccentBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onPrev,
                    enabled = canPrev,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = if (canPrev) CalmAccentBlue else TestDividerLight
                    )
                }
                Text(
                    text = indicatorText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (forceLightSurface) TestInkHighContrast else MaterialTheme.colorScheme.onSurface
                )
                IconButton(
                    onClick = onNext,
                    enabled = canNext,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = if (canNext) CalmAccentBlue else TestDividerLight
                    )
                }
            }
        }
    }
}

@Composable
private fun RanCellView(
    cell: MatrixCell,
    language: StimulusLanguage,
    cellWidth: Dp,
    cellHeight: Dp,
    defaultInkColor: Color,
    overrideInkHex: Long?,
    mutedBorder: Color,
    isPacerActive: Boolean,
    hasError: Boolean,
    isMatched: Boolean = false,
    objectIconPack: ObjectIconPack,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val minDim = min(cellWidth, cellHeight)
    val density = LocalDensity.current
    val accessibilityText = cell.stimulus.accessibilityLabel(language)

    val cellShape = RoundedCornerShape(10.dp)
    val stateBgModifier = when {
        hasError -> Modifier.background(SemanticError.copy(alpha = 0.24f), cellShape)
        isMatched -> Modifier.background(Color(0xFFCFD8DC), cellShape)
        else -> Modifier
    }
    val borderModifier = when {
        hasError -> Modifier.border(2.5.dp, SemanticError, cellShape)
        isPacerActive -> Modifier.border(2.5.dp, CalmAccentBlue, cellShape)
        isMatched -> Modifier.border(1.5.dp, Color(0xFF90A4AE), cellShape)
        else -> Modifier
    }
    val contentAlpha = if (isMatched && !hasError) 0.35f else 1f

    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(cellShape)
            .then(stateBgModifier)
            .then(borderModifier)
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
            .semantics { contentDescription = accessibilityText },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .alpha(contentAlpha),
            contentAlignment = Alignment.Center
        ) {
        when (val item = cell.stimulus) {
            is StimulusItem.Letter -> {
                val fontSp = with(density) { (minDim * 0.56f).toSp() }.value.coerceIn(18f, 44f).sp
                val ink = overrideInkHex?.let { Color(it) } ?: defaultInkColor
                Text(
                    text = item.symbol,
                    fontSize = fontSp,
                    fontWeight = FontWeight.Bold,
                    color = ink,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }

            is StimulusItem.Digit -> {
                val fontSp = with(density) { (minDim * 0.56f).toSp() }.value.coerceIn(18f, 44f).sp
                val ink = overrideInkHex?.let { Color(it) } ?: defaultInkColor
                Text(
                    text = item.symbol,
                    fontSize = fontSp,
                    fontWeight = FontWeight.Bold,
                    color = ink,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }

            is StimulusItem.ColorPatch -> {
                val swatchSize = (minDim * 0.68f).coerceIn(24.dp, 64.dp)
                Box(
                    modifier = Modifier
                        .size(swatchSize)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(item.color.argbHex))
                        .border(1.dp, mutedBorder.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
                )
            }

            is StimulusItem.ObjectIcon -> {
                val iconSize = (minDim * 0.72f).coerceIn(26.dp, 62.dp)
                val context = LocalContext.current
                val assetPath = when (objectIconPack) {
                    ObjectIconPack.TWEMOJI -> "objects_twemoji/${item.stimulusObject.iconKey}.png"
                    ObjectIconPack.OPENMOJI -> item.stimulusObject.assetFileName
                    ObjectIconPack.SYSTEM_EMOJI -> null
                }
                val iconBitmap = remember(assetPath, objectIconPack) {
                    if (assetPath != null) {
                        ObjectAssetBitmapCache.load(context, assetPath)
                            ?: item.stimulusObject.assetFileName?.let { ObjectAssetBitmapCache.load(context, it) }
                    } else {
                        null
                    }
                }
                val coloredFrameBg = overrideInkHex?.let { Color(it).copy(alpha = 0.22f) }
                val coloredFrameBorder = overrideInkHex?.let { Color(it) }

                Box(
                    modifier = Modifier
                        .size(iconSize)
                        .then(
                            if (coloredFrameBg != null && coloredFrameBorder != null) {
                                Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(coloredFrameBg)
                                    .border(2.dp, coloredFrameBorder, RoundedCornerShape(10.dp))
                                    .padding(3.dp)
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        iconBitmap != null -> {
                            Image(
                                bitmap = iconBitmap,
                                contentDescription = item.stimulusObject.localizedLabel(language),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        !item.stimulusObject.emoji.isNullOrBlank() -> {
                            val emojiSp = with(density) { (iconSize * 0.72f).toSp() }.value.coerceIn(18f, 44f).sp
                            Text(
                                text = item.stimulusObject.emoji,
                                fontSize = emojiSp,
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        }

                        else -> {
                            val tint = overrideInkHex?.let { Color(it) }
                                ?: item.stimulusObject.tintArgbHex?.let { Color(it) }
                                ?: defaultInkColor
                            Icon(
                                painter = painterResource(id = ObjectIconRegistry.drawableFor(item.stimulusObject.iconKey)),
                                contentDescription = item.stimulusObject.localizedLabel(language),
                                tint = tint,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }

            is StimulusItem.StroopWord -> {
                val baseSp = with(density) { (cellWidth * 0.22f).toSp() }.value
                val heightCapSp = with(density) { (cellHeight * 0.40f).toSp() }.value
                val fontSp = minOf(baseSp, heightCapSp).coerceIn(12f, 24f).sp
                Text(
                    text = item.wordText,
                    fontSize = fontSp,
                    fontWeight = FontWeight.Bold,
                    color = Color(item.inkColor.argbHex),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
            }
        }
        }

        if (hasError) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(3.dp)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(SemanticError),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "×",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 10.sp
                )
            }
        } else if (isMatched) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(3.dp)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF78909C)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "✓",
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 9.sp
                )
            }
        }
    }
}

private object ObjectAssetBitmapCache {
    private val cache = object : LruCache<String, ImageBitmap>(160) {}

    fun load(context: Context, assetPath: String): ImageBitmap? {
        cache.get(assetPath)?.let { return it }
        return runCatching {
            context.assets.open(assetPath).use { stream ->
                BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        }.getOrNull()?.also { bmp ->
            cache.put(assetPath, bmp)
        }
    }
}
