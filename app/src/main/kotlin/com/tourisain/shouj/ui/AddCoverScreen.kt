package com.tourisain.shouj.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.tourisain.shouj.data.Cover
import com.tourisain.shouj.data.CoverKind
import com.tourisain.shouj.data.MediaSearch
import com.tourisain.shouj.data.SearchHit
import com.tourisain.shouj.util.ImageStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

@Composable
fun AddCoverScreen(
    key: Long,
    initial: Cover?,
    onClose: () -> Unit,
    onSave: (Cover, String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val overlayBackdrop = rememberLayerBackdrop()
    val coversDir = remember(context) { File(context.filesDir, "covers").apply { mkdirs() } }

    var kind by remember(key) { mutableStateOf(initial?.kind ?: CoverKind.FILM) }
    var title by remember(key) { mutableStateOf(initial?.title.orEmpty()) }
    var creator by remember(key) { mutableStateOf(initial?.creator.orEmpty()) }
    var year by remember(key) { mutableStateOf(initial?.year.orEmpty()) }
    var genre by remember(key) { mutableStateOf(initial?.genre.orEmpty()) }
    var rating by remember(key) { mutableStateOf(initial?.rating.orEmpty()) }
    var summary by remember(key) { mutableStateOf(initial?.summary.orEmpty()) }
    var pendingPath by remember(key) { mutableStateOf(initial?.imagePath) }
    var isImporting by remember(key) { mutableStateOf(false) }
    var importError by remember(key) { mutableStateOf<String?>(null) }
    var searchQuery by remember(key) { mutableStateOf("") }
    var searchResults by remember(key) { mutableStateOf<List<SearchHit>>(emptyList()) }
    var resultsKind by remember(key) { mutableStateOf<CoverKind?>(null) }
    var isSearching by remember(key) { mutableStateOf(false) }
    var searchTouched by remember(key) { mutableStateOf(false) }
    var searchFailed by remember(key) { mutableStateOf(false) }
    var searchNotice by remember(key) { mutableStateOf<String?>(null) }
    var fetchingHitId by remember(key) { mutableStateOf<String?>(null) }
    val cleanup = remember(key) { EditorCleanup(pendingPath) }
    DisposableEffect(key) {
        onDispose {
            if (!cleanup.committed) {
                val path = cleanup.path
                if (!path.isNullOrBlank() && path != initial?.imagePath) {
                    File(path).delete()
                }
            }
        }
    }

    fun replacePending(newPath: String) {
        val old = pendingPath
        if (!old.isNullOrBlank() && old != initial?.imagePath && old != newPath) {
            File(old).delete()
        }
        pendingPath = newPath
        cleanup.path = newPath
    }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isImporting = true
        importError = null
        scope.launch {
            val imported = ImageStore.import(context, uri, coversDir)
            if (imported != null) {
                replacePending(imported)
            } else {
                importError = "无法读取这张图片，请换一张。"
            }
            isImporting = false
        }
    }

    LaunchedEffect(searchQuery, kind) {
        val q = searchQuery.trim()
        if (q.length < 2) {
            searchResults = emptyList()
            resultsKind = null
            isSearching = false
            searchTouched = false
            searchFailed = false
            return@LaunchedEffect
        }
        delay(500)
        isSearching = true
        searchFailed = false
        searchNotice = null
        searchResults = emptyList()
        resultsKind = kind
        val outcome = runCatching { MediaSearch.search(kind, q) }
        if (!isActive) return@LaunchedEffect
        outcome.onSuccess {
            searchResults = it
            searchTouched = true
        }.onFailure {
            searchResults = emptyList()
            searchTouched = true
            searchFailed = true
        }
        isSearching = false
    }

    fun applySearchHit(hit: SearchHit) {
        if (fetchingHitId != null) return
        fetchingHitId = hit.stableKey()
        searchNotice = null
        scope.launch {
            val enriched = MediaSearch.enrich(hit)
            val file = MediaSearch.downloadImage(context, hit)
            val imported = if (file != null) {
                ImageStore.import(context, Uri.fromFile(file), coversDir)
            } else {
                null
            }
            file?.delete()
            if (imported != null) {
                replacePending(imported)
            }
            title = enriched.title
            creator = enriched.creator
            year = enriched.year.take(4)
            genre = enriched.genre
            rating = enriched.rating
            summary = enriched.summary
            kind = enriched.kind
            importError = null
            searchNotice = if (imported != null) {
                "已抓取封面与相关信息"
            } else {
                "封面抓取失败，但信息已填入；可重试或手动选择封面。"
            }
            fetchingHitId = null
        }
    }

    val visibleResults = if (resultsKind == kind) searchResults else emptyList()
    val canSave = title.trim().isNotEmpty() && pendingPath != null && !isImporting && fetchingHitId == null
    val coverAspect by animateFloatAsState(
        targetValue = kind.aspect,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f),
        label = "cover-aspect"
    )
    val shape = RoundedCornerShape(26.dp)

    Box(
        Modifier
            .fillMaxSize()
            .background(Palette.Limestone)
    ) {
        // The sheet's own paper is recorded so its glass controls refract it.
        Box(
            Modifier
                .fillMaxSize()
                .layerBackdrop(overlayBackdrop)
        ) {
            PaperBackdrop(Modifier.fillMaxSize())
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(top = 122.dp)
            ) {
                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp)
                        .padding(top = 12.dp, bottom = 130.dp)
                ) {
                    FieldLabel("SEARCH · 搜索")
                    Spacer(Modifier.height(9.dp))
                    SearchField(
                        value = searchQuery,
                        onValueChange = { if (it.length <= 64) searchQuery = it },
                        placeholder = when (kind) {
                            CoverKind.FILM -> "搜索电影 · 全球"
                            CoverKind.ALBUM -> "搜索专辑 · 国内 / 全球"
                            CoverKind.BOOK -> "搜索书籍漫画 · 全球"
                        },
                        isSearching = isSearching
                    )

                    if (visibleResults.isNotEmpty()) {
                        Spacer(Modifier.height(16.dp))
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(end = 8.dp)
                        ) {
                            items(
                                items = visibleResults,
                                key = { "${it.source.name}-${it.sourceId}-${it.imageUrl}" }
                            ) { hit ->
                                SearchResultCard(
                                    hit = hit,
                                    isFetching = fetchingHitId == hit.stableKey(),
                                    enabled = fetchingHitId == null,
                                    onClick = { applySearchHit(hit) }
                                )
                            }
                        }
                    }

                    if (searchFailed) {
                        Spacer(Modifier.height(10.dp))
                        BasicText(
                            text = "网络搜索失败，请稍后重试。",
                            style = LabelStyle.copy(fontSize = 10.5.sp, color = Palette.InkSoft)
                        )
                    } else if (!isSearching && searchTouched && visibleResults.isEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        BasicText(
                            text = "没有找到，换个关键词试试。",
                            style = LabelStyle.copy(fontSize = 10.5.sp, color = Palette.Muted)
                        )
                    }

                    if (isSearching) {
                        Spacer(Modifier.height(10.dp))
                        BasicText(
                            text = "正在搜索…",
                            style = EyebrowStyle.copy(
                                fontSize = 7.5.sp,
                                letterSpacing = 1.8.sp,
                                color = Palette.Muted
                            )
                        )
                    }

                    if (fetchingHitId != null) {
                        Spacer(Modifier.height(10.dp))
                        BasicText(
                            text = "正在抓取封面…",
                            style = EyebrowStyle.copy(
                                fontSize = 7.5.sp,
                                letterSpacing = 1.8.sp,
                                color = Palette.InkSoft
                            )
                        )
                    }

                    if (searchNotice != null) {
                        Spacer(Modifier.height(10.dp))
                        BasicText(
                            text = searchNotice!!,
                            style = LabelStyle.copy(fontSize = 10.5.sp, color = Palette.InkSoft)
                        )
                    }

                    Spacer(Modifier.height(30.dp))

                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .fillMaxWidth(0.64f)
                            .widthIn(max = 236.dp)
                            .aspectRatio(coverAspect)
                            .animateContentSize()
                            .clip(shape)
                            .border(0.8.dp, Palette.Ink.copy(alpha = 0.14f), shape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Palette.LimestoneBright.copy(alpha = 0.55f),
                                        Palette.LimestoneDeep.copy(alpha = 0.46f)
                                    )
                                )
                            )
                            .semantics(mergeDescendants = true) {
                                contentDescription = if (pendingPath == null) "选择封面" else "更换封面"
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button
                            ) {
                                if (!isImporting) {
                                    picker.launch(
                                        PickVisualMediaRequest(
                                            ActivityResultContracts.PickVisualMedia.ImageOnly
                                        )
                                    )
                                }
                            }
                    ) {
                        if (pendingPath != null) {
                            CoverImage(
                                path = pendingPath!!,
                                contentDescription = "封面预览",
                                modifier = Modifier.fillMaxSize(),
                                maxDimension = 1100
                            )
                        } else {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                PlusGlyph(Modifier.size(22.dp))
                                Spacer(Modifier.height(12.dp))
                                BasicText(
                                    text = "选择封面",
                                    style = EyebrowStyle.copy(
                                        fontSize = 8.sp,
                                        letterSpacing = 2.8.sp,
                                        color = Palette.Muted
                                    )
                                )
                            }
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = isImporting,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .background(Palette.Limestone.copy(alpha = 0.90f)),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(
                                    text = "正在读取封面…",
                                    style = EyebrowStyle.copy(color = Palette.InkSoft, letterSpacing = 1.6.sp)
                                )
                            }
                        }
                    }

                    if (importError != null) {
                        Spacer(Modifier.height(10.dp))
                        BasicText(
                            text = importError!!,
                            style = LabelStyle.copy(
                                color = Palette.InkSoft,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(Modifier.height(34.dp))

                    FieldLabel("TITLE")
                    Spacer(Modifier.height(9.dp))
                    EditorialField(
                        value = title,
                        onValueChange = { if (it.length <= 80) title = it },
                        placeholder = "作品标题",
                        textStyle = TextStyle(
                            fontFamily = titleFamily(title.ifBlank { "标题" }),
                            fontWeight = FontWeight.Normal,
                            fontSize = 27.sp,
                            lineHeight = 34.sp,
                            letterSpacing = 0.sp,
                            color = Palette.Ink
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        )
                    )

                    Spacer(Modifier.height(28.dp))

                    FieldLabel(kind.creatorLabel.uppercase())
                    Spacer(Modifier.height(9.dp))
                    EditorialField(
                        value = creator,
                        onValueChange = { if (it.length <= 60) creator = it },
                        placeholder = "姓名，可选",
                        textStyle = TextStyle(
                            fontFamily = FontFamily.Serif,
                            fontSize = 18.sp,
                            lineHeight = 25.sp,
                            color = Palette.Ink
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        )
                    )

                    Spacer(Modifier.height(28.dp))

                    FieldLabel("YEAR")
                    Spacer(Modifier.height(9.dp))
                    EditorialField(
                        value = year,
                        onValueChange = { input ->
                            if (input.length <= 4 && input.all { it.isDigit() }) year = input
                        },
                        placeholder = "年份，如 2024",
                        textStyle = TextStyle(
                            fontFamily = MonoFamily,
                            fontSize = 15.sp,
                            lineHeight = 22.sp,
                            letterSpacing = 0.6.sp,
                            color = Palette.Ink
                        ),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { focusManager.clearFocus() }
                        )
                    )

                    if (genre.isNotBlank() || rating.isNotBlank()) {
                        Spacer(Modifier.height(22.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BasicText(
                                text = genre,
                                style = LabelStyle.copy(fontSize = 11.sp, color = Palette.Muted),
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (rating.isNotBlank()) {
                                Spacer(Modifier.width(12.dp))
                                BasicText(
                                    text = "★ $rating",
                                    style = MonoMetaStyle.copy(fontSize = 10.sp, color = Palette.InkSoft)
                                )
                            }
                        }
                    }

                    if (summary.isNotBlank()) {
                        Spacer(Modifier.height(24.dp))
                        FieldLabel("SYNOPSIS · 简介")
                        Spacer(Modifier.height(9.dp))
                        BasicText(
                            text = summary,
                            style = SerifTitleStyle.copy(
                                fontSize = 14.sp,
                                lineHeight = 22.sp,
                                color = Palette.InkSoft
                            ),
                            maxLines = 6,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Header and controls are siblings of the recorded layer, so the glass
        // samples the paper rather than sampling itself.
        Column(
            Modifier
                .statusBarsPadding()
                .padding(horizontal = 24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    text = if (initial == null) "New cover" else "Edit cover",
                    style = DisplayStyle.copy(fontSize = 30.sp, lineHeight = 36.sp)
                )
                Spacer(Modifier.weight(1f))
                GlassIconButton(
                    backdrop = overlayBackdrop,
                    onClick = onClose,
                    contentDescription = "关闭",
                    size = 42.dp
                ) {
                    CloseGlyph(Modifier.size(17.dp))
                }
            }
            GlassSegmentedBar(
                backdrop = overlayBackdrop,
                labels = CoverKind.entries.map { it.label },
                selectedIndex = kind.ordinal,
                onSelected = { index -> kind = CoverKind.entries[index] },
                modifier = Modifier.fillMaxWidth(),
                height = 48.dp,
                contentDescription = "封面分类"
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            GlassPillButton(
                backdrop = overlayBackdrop,
                label = "保存",
                onClick = {
                    val path = pendingPath ?: return@GlassPillButton
                    if (!canSave) return@GlassPillButton
                    cleanup.committed = true
                    onSave(
                        Cover(
                            id = initial?.id ?: UUID.randomUUID().toString(),
                            kind = kind,
                            title = title.trim(),
                            creator = creator.trim(),
                            year = year.trim(),
                            genre = genre.trim(),
                            rating = rating.trim(),
                            summary = summary.trim(),
                            imagePath = path,
                            addedAt = initial?.addedAt ?: System.currentTimeMillis()
                        ),
                        initial?.imagePath
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = canSave,
                dark = true,
                height = 54.dp
            )
        }
    }
}

private fun SearchHit.stableKey(): String = "${source.name}-${sourceId}-${imageUrl}"

@Composable
private fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isSearching: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SearchGlyph(Modifier.size(17.dp))
            Spacer(Modifier.width(12.dp))
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.weight(1f),
                textStyle = TextStyle(
                    fontFamily = FontFamily.Serif,
                    fontSize = 17.sp,
                    lineHeight = 23.sp,
                    color = Palette.Ink
                ),
                cursorBrush = SolidColor(Palette.Ink),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { }),
                decorationBox = { innerTextField ->
                    Box {
                        if (value.isEmpty()) {
                            BasicText(
                                text = placeholder,
                                style = TextStyle(
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 17.sp,
                                    lineHeight = 23.sp,
                                    color = Palette.Muted.copy(alpha = 0.45f)
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        innerTextField()
                    }
                }
            )
            if (isSearching) {
                Spacer(Modifier.width(10.dp))
                BasicText(
                    text = "搜索中",
                    style = EyebrowStyle.copy(
                        fontSize = 7.5.sp,
                        letterSpacing = 1.6.sp,
                        color = Palette.Muted
                    )
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(0.7.dp)
                .background(Palette.Hairline)
        )
    }
}

@Composable
private fun SearchResultCard(
    hit: SearchHit,
    isFetching: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .width(112.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(if (hit.kind == CoverKind.ALBUM) 1f else 2f / 3f)
                .clip(shape)
                .border(0.7.dp, Color.White.copy(alpha = 0.28f), shape)
                .background(Palette.LimestoneDeep.copy(alpha = 0.55f))
        ) {
            RemoteCover(hit = hit, modifier = Modifier.fillMaxSize())
            if (isFetching) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Palette.Limestone.copy(alpha = 0.90f)),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "抓取中…",
                        style = EyebrowStyle.copy(
                            fontSize = 7.5.sp,
                            letterSpacing = 1.4.sp,
                            color = Palette.InkSoft
                        )
                    )
                }
            }
        }
        Spacer(Modifier.height(9.dp))
        BasicText(
            text = hit.title,
            style = SerifTitleStyle.copy(
                fontFamily = titleFamily(hit.title),
                fontSize = 12.sp,
                lineHeight = 16.sp
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(3.dp))
        val meta = listOfNotNull(
            hit.creator.ifBlank { hit.note }.takeIf { it.isNotBlank() },
            hit.year.take(4).takeIf { it.isNotBlank() }
        ).joinToString(" · ")
        BasicText(
            text = meta,
            style = MonoMetaStyle.copy(fontSize = 7.sp, lineHeight = 10.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun RemoteCover(hit: SearchHit, modifier: Modifier = Modifier) {
    val image by produceState<ImageBitmap?>(initialValue = null, hit.imageUrl) {
        value = MediaSearch.loadThumbnail(hit)
    }
    Box(modifier.background(Palette.LimestoneDeep.copy(alpha = 0.55f))) {
        image?.let { bitmap ->
            Image(
                bitmap = bitmap,
                contentDescription = hit.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } ?: BasicText(
            text = "S",
            style = DisplayStyle.copy(
                fontSize = 34.sp,
                lineHeight = 38.sp,
                color = Palette.Ink.copy(alpha = 0.10f)
            ),
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

private class EditorCleanup(var path: String?) {
    var committed: Boolean = false
}

@Composable
private fun FieldLabel(text: String) {
    BasicText(
        text = text,
        style = EyebrowStyle.copy(
            fontSize = 8.sp,
            letterSpacing = 2.6.sp,
            color = Palette.Muted.copy(alpha = 0.86f)
        )
    )
}

@Composable
private fun EditorialField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    Column(modifier) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            textStyle = textStyle,
            cursorBrush = SolidColor(Palette.Ink),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            singleLine = true,
            decorationBox = { innerTextField ->
                Box {
                    if (value.isEmpty()) {
                        BasicText(
                            text = placeholder,
                            style = textStyle.copy(color = Palette.Muted.copy(alpha = 0.45f)),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    innerTextField()
                }
            }
        )
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(0.7.dp)
                .background(Palette.Hairline)
        )
    }
}
