package br.com.arsoftwaredevelopment.stivestickers.ui.about

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.arsoftwaredevelopment.stivestickers.BuildConfig
import br.com.arsoftwaredevelopment.stivestickers.R
import br.com.arsoftwaredevelopment.stivestickers.ui.components.openUrl
import br.com.arsoftwaredevelopment.stivestickers.ui.theme.Brand
import br.com.arsoftwaredevelopment.stivestickers.ui.components.PopButton
import br.com.arsoftwaredevelopment.stivestickers.ui.components.Wordmark
import androidx.compose.material.icons.rounded.Refresh
import br.com.arsoftwaredevelopment.stivestickers.ui.components.pop
import br.com.arsoftwaredevelopment.stivestickers.ui.components.popInk
import br.com.arsoftwaredevelopment.stivestickers.update.UpdateChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private sealed interface CheckState {
    data object Idle : CheckState
    data object Checking : CheckState
    data class Done(val status: UpdateChecker.Status) : CheckState
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Reaproveita a verificação automática feita na tela inicial.
    var check by remember {
        mutableStateOf<CheckState>(UpdateChecker.latest.value?.let { CheckState.Done(it) } ?: CheckState.Idle)
    }
    var showChangelog by remember { mutableStateOf(false) }
    val changelog by produceState("") {
        value = withContext(Dispatchers.IO) {
            runCatching { context.assets.open("CHANGELOG.md").bufferedReader().use { it.readText() } }.getOrDefault("")
        }
    }
    val repoUrl = "https://github.com/${BuildConfig.GITHUB_REPO}"

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.about_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Cabeçalho do app
                Column(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        Modifier.padding(end = 5.dp, bottom = 5.dp).size(104.dp)
                            .pop(Brand.Lemon, popInk(), RoundedCornerShape(28.dp), shadow = 5.dp),
                    ) {
                        Image(painterResource(R.drawable.ic_launcher_background), null, Modifier.fillMaxSize())
                        Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.fillMaxSize())
                    }
                    Wordmark(stringResource(R.string.app_name), MaterialTheme.typography.headlineMedium)
                    Text(
                        stringResource(R.string.about_tagline),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Surface(
                        shape = RoundedCornerShape(50), color = Brand.Mint,
                        border = BorderStroke(1.5.dp, popInk()),
                    ) {
                        Text(
                            stringResource(R.string.version_label, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                            style = MaterialTheme.typography.labelLarge,
                            color = Brand.Ink,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                }

                // Atualizações / versões
                AboutCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CardIcon(Icons.Rounded.SystemUpdate)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.check_updates), style = MaterialTheme.typography.titleMedium)
                            val statusText = when (val c = check) {
                                CheckState.Idle -> null
                                CheckState.Checking -> stringResource(R.string.checking)
                                is CheckState.Done -> when (val s = c.status) {
                                    UpdateChecker.Status.UpToDate -> stringResource(R.string.up_to_date)
                                    is UpdateChecker.Status.Available -> stringResource(R.string.update_available, s.release.version)
                                    is UpdateChecker.Status.Error -> stringResource(R.string.update_error)
                                }
                            }
                            statusText?.let {
                                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (check == CheckState.Checking) {
                            CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    val available = (check as? CheckState.Done)?.status as? UpdateChecker.Status.Available
                    if (available != null) {
                        UpdatePanel(available.release)
                    } else {
                        PopButton(
                            stringResource(R.string.check_updates), Icons.Rounded.Refresh,
                            enabled = check != CheckState.Checking,
                            onClick = {
                                check = CheckState.Checking
                                scope.launch { check = CheckState.Done(UpdateChecker.check()) }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (changelog.isNotBlank()) {
                        TextButton(onClick = { showChangelog = !showChangelog }) {
                            Icon(Icons.Rounded.NewReleases, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.whats_new), Modifier.weight(1f))
                            Icon(if (showChangelog) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null)
                        }
                        AnimatedVisibility(showChangelog) { ChangelogView(changelog) }
                    }
                }

                // Desenvolvedor
                AboutCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.padding(end = 3.dp, bottom = 3.dp).size(56.dp)
                                .pop(Brand.Coral, popInk(), CircleShape, shadow = 3.dp),
                            contentAlignment = Alignment.Center,
                        ) { Text("AR", color = Brand.Ink, style = MaterialTheme.typography.titleLarge) }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.developer), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text(stringResource(R.string.dev_name), style = MaterialTheme.typography.titleLarge)
                            Text(stringResource(R.string.dev_role), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.dev_bio), style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    LinkRow(Icons.Rounded.Person, "antoniorafael.com.br") { openUrl(context, BuildConfig.DEV_SITE) }
                }

                // Empresa
                AboutCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CardIcon(Icons.Rounded.Business)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.company), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text(stringResource(R.string.company_name), style = MaterialTheme.typography.titleLarge)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(stringResource(R.string.company_tagline), style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    LinkRow(Icons.Rounded.Business, "arsoftwaredevelopment.com.br") { openUrl(context, BuildConfig.COMPANY_SITE) }
                }

                // Código aberto e privacidade
                AboutCard {
                    LinkRow(Icons.Rounded.Code, stringResource(R.string.source_code)) { openUrl(context, repoUrl) }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Rounded.Shield, null, tint = Brand.Mint, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(stringResource(R.string.privacy_title), style = MaterialTheme.typography.titleSmall)
                            Text(stringResource(R.string.privacy_text), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                Text(
                    stringResource(R.string.made_with) + " · " + stringResource(R.string.license),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun AboutCard(content: @Composable () -> Unit) {
    Box(
        Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)
            .pop(MaterialTheme.colorScheme.surfaceContainerLowest, popInk(), RoundedCornerShape(22.dp)),
    ) {
        Column(Modifier.padding(18.dp)) { content() }
    }
}

@Composable
private fun CardIcon(icon: ImageVector) {
    Box(
        Modifier.padding(end = 3.dp, bottom = 3.dp).size(56.dp)
            .pop(Brand.Sky, popInk(), RoundedCornerShape(16.dp), shadow = 3.dp),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = Brand.Ink) }
}

@Composable
private fun LinkRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Icon(icon, null, Modifier.size(18.dp)); Spacer(Modifier.width(10.dp))
        Text(label, Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(16.dp))
    }
}

/** Renderização simples do CHANGELOG.md (títulos, itens e parágrafos). */
@Composable
private fun ChangelogView(markdown: String) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        markdown.lines().forEach { raw ->
            val line = raw.trimEnd()
            when {
                line.startsWith("# ") || line.isBlank() || line.startsWith("<!--") || line.startsWith("[") -> Unit
                line.startsWith("## ") -> Text(
                    line.removePrefix("## ").replace("[", "").replace("]", ""),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp),
                )
                line.startsWith("### ") -> Text(line.removePrefix("### "), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                line.trimStart().startsWith("- ") -> Text("•  " + line.trimStart().removePrefix("- ").replace("**", ""), style = MaterialTheme.typography.bodySmall)
                else -> Text(line.replace("**", ""), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
