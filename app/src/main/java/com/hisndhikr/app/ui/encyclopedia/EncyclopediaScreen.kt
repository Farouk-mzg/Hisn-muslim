package com.hisndhikr.app.ui.encyclopedia

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hisndhikr.app.core.preferences.UserPreferencesRepository
import com.hisndhikr.app.data.encyclopedia.EncyclopediaCategories
import com.hisndhikr.app.data.encyclopedia.EncyclopediaCategory
import com.hisndhikr.app.data.encyclopedia.EncyclopediaChapter
import com.hisndhikr.app.data.encyclopedia.EncyclopediaItem
import com.hisndhikr.app.data.encyclopedia.EncyclopediaRepository
import com.hisndhikr.app.data.models.DhikrFont
import com.hisndhikr.app.ui.theme.GoldAccent
import com.hisndhikr.app.ui.theme.HisnFonts
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The full Hisn al-Muslim encyclopedia: every chapter of the book, with
 * Arabic-insensitive search, favorites, per-item repeat counters that
 * advance to the next item, sources, copy and share.
 */
@Composable
fun EncyclopediaScreen(
    encyclopediaRepository: EncyclopediaRepository,
    preferencesRepository: UserPreferencesRepository
) {
    val data = remember { encyclopediaRepository.load() }
    val favorites by preferencesRepository.favoriteItemIdsFlow
        .collectAsStateWithLifecycle(initialValue = emptySet())
    val scope = rememberCoroutineScope()

    var query by remember { mutableStateOf("") }
    var showFavoritesOnly by remember { mutableStateOf(false) }
    var openCategoryId by remember { mutableStateOf<String?>(null) }
    var openChapterId by remember { mutableStateOf<String?>(null) }
    var highlightItemId by remember { mutableStateOf<String?>(null) }

    val openChapter = data.chapters.firstOrNull { it.id == openChapterId }
    if (openChapter != null) {
        ChapterDetail(
            chapter = openChapter,
            highlightItemId = highlightItemId,
            favorites = favorites,
            onToggleFavorite = { itemId, favorite ->
                scope.launch { preferencesRepository.setFavorite(itemId, favorite) }
            },
            onBack = {
                openChapterId = null
                highlightItemId = null
            }
        )
        return
    }

    val searchHits = remember(query) {
        if (query.isBlank()) emptyList() else encyclopediaRepository.search(query)
    }
    val favoriteItems = remember(favorites, data) {
        data.chapters.flatMap { chapter ->
            chapter.items.filter { it.id in favorites }.map { chapter to it }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "موسوعة حصن المسلم",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "${data.chapters.size} باباً",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("ابحث في الأذكار والأبواب...") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = "بحث") },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Outlined.Clear, contentDescription = "مسح البحث")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 10.dp)
        )

        Row(
            modifier = Modifier.padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = !showFavoritesOnly,
                onClick = { showFavoritesOnly = false },
                label = { Text("الفئات") }
            )
            FilterChip(
                selected = showFavoritesOnly,
                onClick = { showFavoritesOnly = true },
                label = { Text("المفضلة (${favorites.size})") }
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when {
                query.isNotBlank() -> {
                    if (searchHits.isEmpty()) {
                        item {
                            Text(
                                text = "ما لقينا حتى نتيجة لـ «$query»",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 24.dp)
                            )
                        }
                    }
                    items(searchHits, key = { hit -> hit.chapter.id + (hit.item?.id ?: "") }) { hit ->
                        SearchHitCard(
                            chapterTitle = hit.chapter.title,
                            item = hit.item,
                            onClick = {
                                openChapterId = hit.chapter.id
                                highlightItemId = hit.item?.id
                            }
                        )
                    }
                }

                showFavoritesOnly -> {
                    if (favoriteItems.isEmpty()) {
                        item {
                            Text(
                                text = "ما عندك حتى ذكر في المفضلة. علّم النجمة على أي ذكر باش يبقى هنا.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 24.dp)
                            )
                        }
                    }
                    items(favoriteItems, key = { it.second.id }) { (chapter, item) ->
                        SearchHitCard(
                            chapterTitle = chapter.title,
                            item = item,
                            onClick = {
                                openChapterId = chapter.id
                                highlightItemId = item.id
                            }
                        )
                    }
                }

                else -> {
                    val openCategory = openCategoryId?.let { EncyclopediaCategories.byId(it) }
                    if (openCategory == null) {
                        // Categories first: 133 flat chapters is overwhelming.
                        items(EncyclopediaCategories.all, key = { it.id }) { category ->
                            CategoryRow(
                                category = category,
                                chapterCount = EncyclopediaCategories
                                    .chaptersOf(category, data.chapters).size,
                                onClick = { openCategoryId = category.id }
                            )
                        }
                    } else {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { openCategoryId = null }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                        contentDescription = "رجوع للفئات",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = "${openCategory.icon} ${openCategory.title}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${openCategory.chapterIds.size} باباً",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        items(
                            EncyclopediaCategories.chaptersOf(openCategory, data.chapters),
                            key = { it.id }
                        ) { chapter ->
                            ChapterRow(
                                chapter = chapter,
                                onClick = {
                                    openChapterId = chapter.id
                                    highlightItemId = null
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryRow(
    category: EncyclopediaCategory,
    chapterCount: Int,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = category.icon, fontSize = 26.sp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = category.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = category.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "$chapterCount باباً",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun ChapterRow(chapter: EncyclopediaChapter, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = chapter.title,
                fontFamily = HisnFonts.dhikr(DhikrFont.AMIRI),
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = "${chapter.items.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun SearchHitCard(
    chapterTitle: String,
    item: EncyclopediaItem?,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = chapterTitle,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            if (item != null) {
                Text(
                    text = item.text,
                    fontFamily = HisnFonts.dhikr(DhikrFont.AMIRI),
                    fontSize = 17.sp,
                    lineHeight = 30.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 3
                )
            }
        }
    }
}

@Composable
private fun ChapterDetail(
    chapter: EncyclopediaChapter,
    highlightItemId: String?,
    favorites: Set<String>,
    onToggleFavorite: (String, Boolean) -> Unit,
    onBack: () -> Unit
) {
    val listState = rememberLazyListState()
    // Remaining count per item id; starts at the item's repeat target.
    val remaining = remember(chapter.id) { mutableStateMapOf<String, Int>() }
    var currentIndex by remember(chapter.id) {
        mutableIntStateOf(
            chapter.items.indexOfFirst { it.id == highlightItemId }.coerceAtLeast(0)
        )
    }

    LaunchedEffect(currentIndex) {
        if (chapter.items.isNotEmpty()) {
            listState.animateScrollToItem(currentIndex.coerceIn(0, chapter.items.lastIndex))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "رجوع للأبواب",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = chapter.title,
                fontFamily = HisnFonts.dhikr(DhikrFont.AMIRI),
                fontSize = 20.sp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "${chapter.items.count { (remaining[it.id] ?: it.repeat) == 0 }} / ${chapter.items.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(chapter.items, key = { _, item -> item.id }) { index, item ->
                val left = remaining[item.id] ?: item.repeat
                EncyclopediaItemCard(
                    item = item,
                    remaining = left,
                    isCurrent = index == currentIndex,
                    isFavorite = item.id in favorites,
                    onToggleFavorite = { onToggleFavorite(item.id, item.id !in favorites) },
                    onCount = {
                        if (left > 0) {
                            val next = left - 1
                            remaining[item.id] = next
                            if (next == 0 && index < chapter.items.lastIndex) {
                                currentIndex = index + 1
                            }
                        }
                    },
                    onReset = { remaining[item.id] = item.repeat }
                )
            }
        }
    }
}

@Composable
private fun EncyclopediaItemCard(
    item: EncyclopediaItem,
    remaining: Int,
    isCurrent: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onCount: () -> Unit,
    onReset: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var copied by remember(item.id) { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1600L)
            copied = false
        }
    }

    val done = remaining == 0
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (done) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = if (isCurrent && !done) 1.5.dp else 1.dp,
            color = if (isCurrent && !done) {
                GoldAccent.copy(alpha = 0.85f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = item.text,
                fontFamily = HisnFonts.dhikr(DhikrFont.AMIRI),
                fontSize = 19.sp,
                lineHeight = 34.sp,
                color = MaterialTheme.colorScheme.onSurface
            )

            item.repeatNote?.takeIf { it.isNotBlank() }?.let { note ->
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (item.source.isNotBlank()) {
                Text(
                    text = item.source,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row {
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                            contentDescription = if (isFavorite) "نحّي من المفضلة" else "زيد في المفضلة",
                            tint = if (isFavorite) GoldAccent else MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(item.text))
                            copied = true
                        }
                    ) {
                        Icon(
                            imageVector = if (copied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                            contentDescription = "نسخ الذكر",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, item.text)
                            }
                            context.startActivity(Intent.createChooser(intent, "شارك الذكر"))
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "مشاركة الذكر",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (done) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = " تم",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        IconButton(onClick = onReset) {
                            Icon(
                                imageVector = Icons.Outlined.Clear,
                                contentDescription = "عاود العد",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    Button(onClick = onCount) {
                        Text(
                            text = if (item.repeat > 1) {
                                "اضغط للعد: $remaining / ${item.repeat}"
                            } else {
                                "قريتو ✓"
                            }
                        )
                    }
                }
            }
        }
    }
}
