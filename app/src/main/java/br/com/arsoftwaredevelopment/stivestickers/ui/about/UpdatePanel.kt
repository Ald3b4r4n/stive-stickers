package br.com.arsoftwaredevelopment.stivestickers.ui.about

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import br.com.arsoftwaredevelopment.stivestickers.R
import br.com.arsoftwaredevelopment.stivestickers.ui.components.PopButton
import br.com.arsoftwaredevelopment.stivestickers.ui.components.openUrl
import br.com.arsoftwaredevelopment.stivestickers.ui.components.popInk
import br.com.arsoftwaredevelopment.stivestickers.ui.theme.Brand
import br.com.arsoftwaredevelopment.stivestickers.update.UpdateChecker
import br.com.arsoftwaredevelopment.stivestickers.update.UpdateInstaller
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

private sealed interface DlState {
    data object Idle : DlState
    data class Downloading(val progress: Float?) : DlState
    data class NeedPermission(val apk: File) : DlState
    data class Ready(val apk: File) : DlState
    data class Failed(val reason: UpdateInstaller.Reason) : DlState
}

/** Baixa, confere e instala a nova versão sem sair do app. */
@Composable
fun UpdatePanel(release: UpdateChecker.Release) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember(release.version) { mutableStateOf<DlState>(DlState.Idle) }
    var job by remember { mutableStateOf<Job?>(null) }

    fun installOrAsk(apk: File) {
        if (UpdateInstaller.canInstall(context)) {
            state = DlState.Ready(apk)
            runCatching { UpdateInstaller.install(context, apk) }
        } else {
            state = DlState.NeedPermission(apk)
        }
    }

    fun start() {
        job?.cancel()
        state = DlState.Downloading(null)
        job = scope.launch {
            try {
                val apk = UpdateInstaller.download(context, release) { p -> state = DlState.Downloading(p) }
                installOrAsk(apk)
            } catch (e: UpdateInstaller.UpdateException) {
                state = DlState.Failed(e.reason)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (t: Throwable) {
                state = DlState.Failed(UpdateInstaller.Reason.NETWORK)
            }
        }
    }

    // Volta das configurações com a permissão concedida: segue direto para a instalação.
    LifecycleResumeEffect(state) {
        (state as? DlState.NeedPermission)?.let { if (UpdateInstaller.canInstall(context)) installOrAsk(it.apk) }
        onPauseOrDispose { }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (release.apkSize > 0) {
            Text(
                "v${release.version} · " + stringResource(
                    R.string.update_size,
                    String.format(Locale.getDefault(), "%.1f", release.apkSize / 1_048_576f),
                ),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        when (val s = state) {
            DlState.Idle -> PopButton(
                stringResource(R.string.update_install), Icons.Rounded.Download, ::start,
                modifier = Modifier.fillMaxWidth(), enabled = release.apkUrl != null,
            )
            is DlState.Downloading -> {
                Text(
                    s.progress?.let { stringResource(R.string.update_downloading, (it * 100).toInt()) }
                        ?: stringResource(R.string.update_downloading_unknown),
                    style = MaterialTheme.typography.bodyMedium,
                )
                val mod = Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(50))
                    .border(1.5.dp, popInk(), RoundedCornerShape(50))
                if (s.progress != null) {
                    LinearProgressIndicator(
                        progress = { s.progress }, modifier = mod, color = Brand.Mint,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerLowest, gapSize = 0.dp, drawStopIndicator = {},
                    )
                } else {
                    LinearProgressIndicator(mod, color = Brand.Mint, trackColor = MaterialTheme.colorScheme.surfaceContainerLowest)
                }
                TextButton(onClick = { job?.cancel(); state = DlState.Idle }) { Text(stringResource(R.string.cancel)) }
            }
            is DlState.NeedPermission -> {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.Security, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.update_permission_text), style = MaterialTheme.typography.bodyMedium)
                }
                PopButton(
                    stringResource(R.string.update_permission_button), Icons.Rounded.InstallMobile,
                    { UpdateInstaller.openInstallPermission(context) }, modifier = Modifier.fillMaxWidth(),
                )
            }
            is DlState.Ready -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Verified, null, Modifier.size(18.dp), tint = Brand.Mint)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.update_verified), style = MaterialTheme.typography.labelLarge)
                }
                Text(stringResource(R.string.update_ready), style = MaterialTheme.typography.bodyMedium)
                PopButton(
                    stringResource(R.string.update_install_now), Icons.Rounded.InstallMobile,
                    { runCatching { UpdateInstaller.install(context, s.apk) } },
                    modifier = Modifier.fillMaxWidth(), container = Brand.Mint,
                )
            }
            is DlState.Failed -> {
                Text(
                    stringResource(
                        when (s.reason) {
                            UpdateInstaller.Reason.CHECKSUM -> R.string.update_fail_checksum
                            UpdateInstaller.Reason.WRONG_PACKAGE -> R.string.update_fail_package
                            UpdateInstaller.Reason.SIGNATURE -> R.string.update_fail_signature
                            UpdateInstaller.Reason.NOT_NEWER -> R.string.update_fail_not_newer
                            UpdateInstaller.Reason.NETWORK, UpdateInstaller.Reason.NO_APK -> R.string.update_fail_network
                        }
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
                PopButton(stringResource(R.string.update_retry), Icons.Rounded.Refresh, ::start, modifier = Modifier.fillMaxWidth())
            }
        }
        TextButton(onClick = { openUrl(context, release.pageUrl) }) {
            Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(16.dp)); Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.update_open_github))
        }
    }
}
