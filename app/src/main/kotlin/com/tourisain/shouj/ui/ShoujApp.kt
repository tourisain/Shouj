package com.tourisain.shouj.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.tourisain.shouj.data.CollectionFilter
import com.tourisain.shouj.data.CollectionStore
import com.tourisain.shouj.data.DefaultCollection
import com.tourisain.shouj.data.Cover
import com.tourisain.shouj.util.ImageStore

private data class EditorSession(
    val token: Long,
    val existing: Cover?
)

private data class ConfirmRequest(
    val title: String,
    val message: String,
    val actionLabel: String,
    val action: () -> Unit
)

@Composable
fun ShoujApp() {
    val context = LocalContext.current
    val store = remember(context) { CollectionStore(context) }
    val prefs = remember(context) {
        context.getSharedPreferences("shouj.preferences", android.content.Context.MODE_PRIVATE)
    }
    val initialCovers = remember {
        val loaded = store.load()
        DefaultCollection.seedIfNeeded(context, store, loaded)
    }
    var covers by remember { mutableStateOf(initialCovers) }
    var filterName by rememberSaveable {
        mutableStateOf(prefs.getString("filter", CollectionFilter.ALL.name) ?: CollectionFilter.ALL.name)
    }
    val filter = runCatching { CollectionFilter.valueOf(filterName) }
        .getOrDefault(CollectionFilter.ALL)

    var settingsVisible by remember { mutableStateOf(false) }
    var editorSession by remember { mutableStateOf<EditorSession?>(null) }
    var editorVisible by remember { mutableStateOf(false) }
    var detailCover by remember { mutableStateOf<Cover?>(null) }
    var detailVisible by remember { mutableStateOf(false) }
    var confirmRequest by remember { mutableStateOf<ConfirmRequest?>(null) }
    var confirmVisible by remember { mutableStateOf(false) }

    val mainBackdrop = rememberLayerBackdrop()

    LaunchedEffect(filterName) {
        prefs.edit().putString("filter", filterName).apply()
    }

    fun persist(next: List<Cover>) {
        covers = next
        store.save(next)
    }

    fun openEditor(existing: Cover?) {
        editorSession = EditorSession(System.nanoTime(), existing)
        editorVisible = true
    }

    fun openConfirm(request: ConfirmRequest) {
        confirmRequest = request
        confirmVisible = true
    }

    fun saveCover(updated: Cover, previousImagePath: String?) {
        val old = covers.firstOrNull { it.id == updated.id }
        val oldPath = old?.imagePath ?: previousImagePath
        if (!oldPath.isNullOrBlank() && oldPath != updated.imagePath) {
            store.deleteImage(oldPath)
            ImageStore.evict(oldPath)
        }
        val next = (covers.filterNot { it.id == updated.id } + updated)
            .sortedByDescending { it.addedAt }
        persist(next)
        if (detailCover?.id == updated.id) detailCover = updated
        editorVisible = false
    }

    fun removeCover(cover: Cover) {
        store.deleteImage(cover.imagePath)
        ImageStore.evict(cover.imagePath)
        persist(covers.filterNot { it.id == cover.id })
        detailVisible = false
        confirmVisible = false
    }

    fun clearCollection() {
        covers.forEach { ImageStore.evict(it.imagePath) }
        store.clearAll()
        covers = emptyList()
        detailVisible = false
        settingsVisible = false
        confirmVisible = false
    }

    BackHandler(
        enabled = confirmVisible || editorVisible || detailVisible || settingsVisible
    ) {
        when {
            confirmVisible -> confirmVisible = false
            editorVisible -> editorVisible = false
            detailVisible -> detailVisible = false
            settingsVisible -> settingsVisible = false
        }
    }

    val visibleCovers = remember(covers, filter) {
        filter.kind?.let { kind -> covers.filter { it.kind == kind } } ?: covers
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Palette.Limestone)
    ) {
        // Everything the glass can sample lives in this recorded layer.
        Box(
            Modifier
                .fillMaxSize()
                .layerBackdrop(mainBackdrop)
        ) {
            ShoujBackground(Modifier.fillMaxSize())
            HomeContent(
                covers = visibleCovers,
                totalCount = covers.size,
                onOpen = { cover ->
                    detailCover = cover
                    detailVisible = true
                }
            )
        }

        ShoujTopBar(
            backdrop = mainBackdrop,
            onSettings = { settingsVisible = true }
        )

        BottomChrome(
            backdrop = mainBackdrop,
            selected = filter,
            onSelected = { selected ->
                filterName = selected.name
            },
            onAdd = { openEditor(null) }
        )

        SettingsOverlay(
            visible = settingsVisible,
            backdrop = mainBackdrop,
            coverCount = covers.size,
            onDismiss = { settingsVisible = false },
            onClear = {
                openConfirm(
                    ConfirmRequest(
                        title = "清空收藏？",
                        message = "所有封面与记录都会从本机删除，且无法恢复。",
                        actionLabel = "清空"
                    ) {
                        clearCollection()
                    }
                )
            }
        )

        AnimatedVisibility(
            visible = detailVisible,
            enter = slideInHorizontally(
                animationSpec = tween(360, easing = FastOutSlowInEasing),
                initialOffsetX = { it }
            ) + fadeIn(tween(180)),
            exit = slideOutHorizontally(
                animationSpec = tween(280, easing = FastOutSlowInEasing),
                targetOffsetX = { it }
            ) + fadeOut(tween(160)),
            modifier = Modifier.fillMaxSize()
        ) {
            detailCover?.let { cover ->
                DetailScreen(
                    cover = cover,
                    onClose = { detailVisible = false },
                    onEdit = {
                        detailVisible = false
                        openEditor(cover)
                    },
                    onDelete = {
                        openConfirm(
                            ConfirmRequest(
                                title = "移除这件收藏？",
                                message = "封面与记录会从本机删除。",
                                actionLabel = "移除"
                            ) {
                                removeCover(cover)
                            }
                        )
                    }
                )
            }
        }

        AnimatedVisibility(
            visible = editorVisible,
            enter = slideInVertically(
                animationSpec = tween(420, easing = FastOutSlowInEasing),
                initialOffsetY = { it }
            ) + fadeIn(tween(160)),
            exit = slideOutVertically(
                animationSpec = tween(300, easing = FastOutSlowInEasing),
                targetOffsetY = { it }
            ) + fadeOut(tween(160)),
            modifier = Modifier.fillMaxSize()
        ) {
            editorSession?.let { session ->
                AddCoverScreen(
                    key = session.token,
                    initial = session.existing,
                    onClose = { editorVisible = false },
                    onSave = { updated, previousPath ->
                        saveCover(updated, previousPath)
                    }
                )
            }
        }

        AnimatedVisibility(
            visible = confirmVisible,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(160)),
            modifier = Modifier.fillMaxSize()
        ) {
            confirmRequest?.let { request ->
                ConfirmOverlay(
                    backdrop = mainBackdrop,
                    title = request.title,
                    message = request.message,
                    actionLabel = request.actionLabel,
                    onDismiss = { confirmVisible = false },
                    onConfirm = {
                        request.action()
                        confirmVisible = false
                    }
                )
            }
        }
    }
}

@Composable
private fun ShoujTopBar(
    backdrop: com.kyant.backdrop.Backdrop,
    onSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 24.dp, end = 20.dp, top = 8.dp)
            .height(52.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicText(
            text = "Shouj",
            style = WordmarkStyle
        )
        Spacer(Modifier.weight(1f))
        GlassIconButton(
            backdrop = backdrop,
            onClick = onSettings,
            contentDescription = "设置",
            size = 42.dp
        ) {
            TuneGlyph(Modifier.size(19.dp))
        }
    }
}

@Composable
private fun HomeContent(
    covers: List<Cover>,
    totalCount: Int,
    onOpen: (Cover) -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 66.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                text = "PRIVATE ARCHIVE",
                style = EyebrowStyle
            )
            Spacer(Modifier.weight(1f))
            BasicText(
                text = "${covers.size.toString().padStart(2, '0')} ${if (covers.size == 1) "PIECE" else "PIECES"}",
                style = MonoMetaStyle
            )
        }

        Box(Modifier.weight(1f)) {
            if (covers.isEmpty()) {
                EmptyArchive(totalCount = totalCount)
            } else {
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Adaptive(minSize = 150.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 22.dp,
                        end = 22.dp,
                        top = 10.dp,
                        bottom = 172.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalItemSpacing = 26.dp
                ) {
                    items(covers, key = { it.id }) { cover ->
                        CoverCard(cover = cover, onOpen = { onOpen(cover) })
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyArchive(totalCount: Int) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 38.dp)
            .padding(bottom = 124.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        BasicText(
            text = "S",
            style = DisplayStyle.copy(
                fontSize = 118.sp,
                lineHeight = 126.sp,
                color = Palette.Ink.copy(alpha = 0.10f)
            )
        )
        Spacer(Modifier.height(20.dp))
        BasicText(
            text = if (totalCount == 0) "收藏，从一张封面开始。" else "这一栏还是空的。",
            style = SerifDisplayStyle.copy(
                fontSize = 23.sp,
                lineHeight = 31.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun CoverCard(
    cover: Cover,
    onOpen: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.982f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 700f),
        label = "cover-press"
    )
    val shape = RoundedCornerShape(20.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics(mergeDescendants = true) {
                contentDescription = "${cover.title}，${cover.kind.label}"
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpen()
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(cover.kind.aspect)
                .shadow(
                    elevation = 18.dp,
                    shape = shape,
                    ambientColor = Color(0x1A12110E),
                    spotColor = Color(0x2612110E)
                )
                .clip(shape)
                .background(Palette.LimestoneDeep.copy(alpha = 0.6f))
        ) {
            CoverImage(
                path = cover.imagePath,
                contentDescription = cover.title,
                modifier = Modifier.fillMaxSize(),
                maxDimension = 800
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .border(0.7.dp, Color.White.copy(alpha = 0.30f), shape)
            )
        }

        Spacer(Modifier.height(12.dp))
        BasicText(
            text = cover.title,
            style = SerifTitleStyle.copy(
                fontFamily = titleFamily(cover.title),
                fontSize = 18.sp,
                lineHeight = 24.sp
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(5.dp))
        BasicText(
            text = "${cover.kind.english} · ${cover.displayYear}",
            style = MonoMetaStyle.copy(fontSize = 8.5.sp)
        )
    }
}

@Composable
private fun BottomChrome(
    backdrop: com.kyant.backdrop.Backdrop,
    selected: CollectionFilter,
    onSelected: (CollectionFilter) -> Unit,
    onAdd: () -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        GlassSegmentedBar(
            backdrop = backdrop,
            labels = CollectionFilter.entries.map { it.label },
            selectedIndex = CollectionFilter.entries.indexOf(selected),
            onSelected = { index -> onSelected(CollectionFilter.entries[index]) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 14.dp)
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
            height = 56.dp,
            contentDescription = "收藏分类"
        )

        GlassIconButton(
            backdrop = backdrop,
            onClick = onAdd,
            contentDescription = "添加收藏",
            size = 56.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 86.dp)
        ) {
            PlusGlyph(Modifier.size(21.dp))
        }
    }
}
