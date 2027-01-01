package com.flxrs.dankchat.preferences.storage

import android.text.format.Formatter
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.flxrs.dankchat.R
import com.flxrs.dankchat.data.api.cache.MIB
import com.flxrs.dankchat.data.api.cache.cacheLimits
import com.flxrs.dankchat.preferences.components.PreferenceItem
import com.flxrs.dankchat.preferences.components.PreferenceListDialog
import com.flxrs.dankchat.preferences.components.SwitchPreferenceItem
import com.flxrs.dankchat.preferences.overview.searchTarget
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import org.koin.compose.koinInject

private val Category.label get() = when (this) {
    Category.Images -> R.string.storage_images
    Category.Metadata -> R.string.storage_metadata
    Category.Updates -> R.string.storage_updates
    Category.All -> R.string.storage_clear_all
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StorageScreen(onBack: () -> Unit) {
    val repository = koinInject<StorageRepository>()
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var usage by remember { mutableStateOf<Usage?>(null) }
    var busy by remember { mutableStateOf(false) }
    var confirm by rememberSaveable { mutableStateOf<Category?>(null) }
    fun runAction(action: suspend () -> Int? = { null }) {
        if (busy) return
        busy = true
        scope.launch {
            val result = try {
                val message = action()
                usage = repository.usage()
                message
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                usage = null
                R.string.storage_error
            } finally {
                busy = false
            }
            if (result != null) {
                snackbar.currentSnackbarData?.dismiss()
                snackbar.showSnackbar(resources.getString(result))
            }
        }
    }

    LifecycleResumeEffect(Unit) {
        runAction()
        onPauseOrDispose { }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.storage_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(enabled = !busy, onClick = { runAction() }) {
                        Icon(Icons.Default.Refresh, stringResource(R.string.storage_refresh))
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())) {
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            val data = usage
            if (data == null) {
                if (!busy) PreferenceItem(title = stringResource(R.string.storage_refresh), onClick = { runAction() })
                return@Column
            }
            val colors = MaterialTheme.colorScheme
            val categories = listOf(
                Category.Images to colors.primary,
                Category.Metadata to colors.tertiary,
                Category.Updates to colors.secondary,
            )
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                shape = MaterialTheme.shapes.large,
                color = colors.surfaceContainerHigh,
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.storage_total), style = MaterialTheme.typography.labelLarge)
                    Text(Formatter.formatFileSize(context, data.total), style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth().height(9.dp).clip(CircleShape).background(colors.surfaceVariant)) {
                        categories.forEach { (category, color) ->
                            val bytes = data.bytes(category)
                            if (bytes > 0) {
                                Box(Modifier.weight(bytes.toFloat() / data.total).fillMaxHeight().background(color))
                            }
                        }
                    }
                }
            }
            categories.forEach { (category, color) ->
                val title = stringResource(category.label)
                val size = data.bytes(category)
                Row(
                    Modifier.fillMaxWidth().searchTarget(title).padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(10.dp).background(color, CircleShape))
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(title, style = MaterialTheme.typography.bodyLarge)
                        Text(Formatter.formatFileSize(context, size), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    }
                    TextButton(enabled = !busy && size > 0, onClick = { confirm = category }) {
                        Text(stringResource(R.string.clear))
                    }
                }
            }
            val clearAll = stringResource(Category.All.label)
            OutlinedButton(
                enabled = !busy && data.total > 0,
                onClick = { confirm = Category.All },
                modifier = Modifier.fillMaxWidth().searchTarget(clearAll).padding(horizontal = 16.dp, vertical = 8.dp),
            ) { Text(clearAll) }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            val limits = cacheLimits.toImmutableList()
            val labels = limits.map {
                when (it) {
                    0 -> stringResource(R.string.storage_auto, data.automaticLimit / MIB)
                    1024 -> stringResource(R.string.storage_gb)
                    else -> stringResource(R.string.storage_mb, it)
                }
            }.toImmutableList()
            val target = if (data.limit == 0) data.automaticLimit else data.limit * MIB
            LaunchedEffect(target, data.activeLimit) {
                while (target != usage?.activeLimit) {
                    delay(1500)
                    if (!busy) runAction()
                }
            }
            PreferenceListDialog(
                title = stringResource(R.string.storage_limit),
                summary = labels[limits.indexOf(data.limit)] + if (target == data.activeLimit) "" else stringResource(R.string.storage_wait),
                values = limits,
                entries = labels,
                selected = data.limit,
                isEnabled = !busy,
                onChange = { limit -> runAction { repository.setLimit(limit); null } },
            )
            SwitchPreferenceItem(
                title = stringResource(R.string.storage_auto_cleanup),
                summary = stringResource(R.string.storage_auto_summary),
                isChecked = data.autoClean,
                isEnabled = !busy,
                onClick = { enabled -> runAction { repository.setAutoClean(enabled); null } },
            )
            Spacer(Modifier.height(12.dp))
        }
    }

    confirm?.let { category ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text(if (category == Category.All) stringResource(R.string.storage_confirm_all) else stringResource(R.string.storage_confirm, stringResource(category.label))) },
            text = { Text(stringResource(R.string.storage_warning)) },
            confirmButton = {
                TextButton(enabled = !busy, onClick = {
                    confirm = null
                    runAction {
                        if (repository.clear(category)) R.string.storage_done else R.string.storage_protected
                    }
                }) { Text(stringResource(R.string.clear)) }
            },
            dismissButton = {
                TextButton(onClick = { confirm = null }) { Text(stringResource(R.string.dialog_cancel)) }
            },
        )
    }
}
