package com.edgerunners.dl

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.edgerunners.dl.ui.MainViewModel
import com.edgerunners.dl.ui.screens.MainScreen
import com.edgerunners.dl.ui.theme.EdgerunnersTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* Queue UI continues working even if notification permission is declined. */ }

    private val storagePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (!granted) {
            viewModel.showToast(
                "برای ذخیره فایل در پوشه Downloads در اندروید ۷ تا ۹، مجوز حافظه لازم است.",
                isError = true,
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        requestRuntimePermissionsIfNeeded()
        if (savedInstanceState == null) {
            handleIncomingShare(intent)
        }

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            LaunchedEffect(state.settings.isDarkTheme) {
                // Header and footer remain obsidian in both modes, so keep light status/nav icons for crisp contrast.
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                    navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                )
            }
            EdgerunnersTheme(
                isDark = state.settings.isDarkTheme,
                fxEnabled = state.settings.fxEnabled,
            ) {
                MainScreen(
                    state = state,
                    onUrlChanged = viewModel::onUrlChanged,
                    onInspect = viewModel::inspectCurrentUrl,
                    onPasteAndInspect = viewModel::pasteAndInspect,
                    onSelectTab = viewModel::selectTab,
                    onToggleTheme = viewModel::toggleTheme,
                    onToggleFx = viewModel::toggleFx,
                    onToggleSettings = viewModel::toggleSettings,
                    onSelectContainer = viewModel::setContainer,
                    onToggleEmbedThumbnail = viewModel::setEmbedThumbnail,
                    onOpenSubtitleSheet = viewModel::openSubtitleSheet,
                    onSelectSubtitle = viewModel::selectSubtitle,
                    onUpdateYtDlp = viewModel::updateYtDlp,
                    onDownloadVideo = viewModel::enqueueVideo,
                    onDownloadAudio = viewModel::enqueueAudio,
                    onCancelJob = viewModel::cancelJob,
                    onRetryJob = viewModel::retryJob,
                    onRemoveJob = viewModel::removeJob,
                    onClearFinished = viewModel::clearFinished,
                    onOpenJob = { job ->
                        viewModel.buildOpenIntent(job)?.let { launchIntentSafely(it) }
                    },
                    onShareJob = { job ->
                        viewModel.buildShareIntent(job)?.let { launchIntentSafely(it) }
                    },
                    onDismissToast = viewModel::dismissToast,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingShare(intent)
    }

    private fun handleIncomingShare(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type?.startsWith("text/plain", ignoreCase = true) == true) {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
            viewModel.onSharedText(sharedText)
        }
    }

    private fun requestRuntimePermissionsIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }
    }

    private fun launchIntentSafely(intent: Intent) {
        runCatching { startActivity(intent) }
            .onFailure { viewModel.showToast("برنامه‌ای برای باز کردن این فایل پیدا نشد.", isError = true) }
    }
}
