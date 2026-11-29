package com.leanote.next.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leanote.next.data.transfer.ExportFormat
import com.leanote.next.ui.components.LeanoteTopAppBar
import com.leanote.next.ui.theme.LocalCardCorner
import com.leanote.next.ui.theme.LocalUiSpacing
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DataTransferScreen(
    onBack: () -> Unit,
    viewModel: DataTransferViewModel = hiltViewModel(),
) {
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val status by viewModel.status.collectAsStateWithLifecycle()
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val format by viewModel.format.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val spacing = LocalUiSpacing.current

    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        uri?.let(viewModel::backup)
    }
    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        uri?.let(viewModel::restore)
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.importFiles(uris)
    }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        uri?.let(viewModel::exportAll)
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbar.showSnackbar(it) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            LeanoteTopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = !busy) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
                title = { Text("备份与导入导出") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                horizontal = spacing.pageHorizontal,
                vertical = spacing.pageVertical,
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.itemGap),
        ) {
            if (busy) {
                item {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(spacing.inlineGap))
                            Text(
                                text = status,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = "${progress.first} / ${progress.second}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(spacing.inlineGap))
                        val fraction = if (progress.second > 0) {
                            (progress.first.toFloat() / progress.second).coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            item { TransferSectionTitle("备份与恢复") }
            item {
                TransferCard {
                    TransferDescription(
                        "备份当前账户的全部笔记（含回收站）、笔记本、应用设置和已保存的本地图片。",
                    )
                    Spacer(Modifier.height(spacing.contentVertical))
                    Button(
                        onClick = { backupLauncher.launch(backupFileName()) },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("备份全部笔记与设置")
                    }
                    Spacer(Modifier.height(spacing.itemGap))
                    OutlinedButton(
                        onClick = { restoreLauncher.launch(arrayOf("application/zip")) },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("从备份恢复")
                    }
                    Spacer(Modifier.height(spacing.itemGap))
                    Text(
                        text = "恢复到当前账户：同 serverId 的笔记会覆盖为备份版本，并保留现有本地 ID。",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item { TransferSectionTitle("导入笔记") }
            item {
                TransferCard {
                    TransferDescription(
                        "支持 .md、.markdown、.txt、.html、.htm、Evernote .enex 和蚂蚁笔记 .leanote。文件将导入当前账户的第一个顶层笔记本，并标记为待同步。",
                    )
                    Spacer(Modifier.height(spacing.contentVertical))
                    Button(
                        onClick = {
                            importLauncher.launch(
                                arrayOf(
                                    "text/markdown",
                                    "text/plain",
                                    "text/html",
                                    "application/octet-stream",
                                    "*/*",
                                ),
                            )
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("选择要导入的文件")
                    }
                }
            }

            item { TransferSectionTitle("导出笔记") }
            item {
                TransferCard {
                    TransferDescription("导出当前账户全部非回收站笔记。")
                    Spacer(Modifier.height(spacing.contentVertical))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
                        verticalArrangement = Arrangement.spacedBy(spacing.itemGap),
                    ) {
                        ExportFormat.entries.forEach { item ->
                            FilterChip(
                                selected = format == item,
                                onClick = { viewModel.selectFormat(item) },
                                enabled = !busy,
                                label = { Text(item.label) },
                            )
                        }
                    }
                    Spacer(Modifier.height(spacing.itemGap))
                    Text(
                        text = when (format) {
                            ExportFormat.MARKDOWN -> "Markdown 笔记保存为 .md，富文本笔记保存为完整 .html 文档。"
                            ExportFormat.HTML -> "全部保存为完整 .html 文档，Markdown 源文保留在 pre 元素中。"
                            ExportFormat.ENEX -> "全部笔记合并为一个 .enex 文件，包含标签、创建时间和更新时间。"
                            ExportFormat.LEANOTE -> "全部笔记合并为一个 .leanote 文件（蚂蚁笔记专用格式），包含正文、标签、时间和图片，可在电脑版/网页版恢复。"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(spacing.contentVertical))
                    Button(
                        onClick = { exportLauncher.launch(null) },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("导出全部笔记")
                    }
                }
            }
        }
    }
}

@Composable
private fun TransferCard(content: @Composable ColumnScope.() -> Unit) {
    val spacing = LocalUiSpacing.current
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(LocalCardCorner.current.dp),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(
                horizontal = spacing.cardHorizontal,
                vertical = spacing.cardVertical,
            ),
            content = content,
        )
    }
}

@Composable
private fun TransferSectionTitle(text: String) {
    val spacing = LocalUiSpacing.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(
            start = spacing.inlineGap,
            top = spacing.sectionGap - spacing.itemGap,
        ),
    )
}

@Composable
private fun TransferDescription(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private fun backupFileName(): String =
    "leanote_backup_${SimpleDateFormat("yyyyMMdd", Locale.CHINA).format(Date())}.zip"
