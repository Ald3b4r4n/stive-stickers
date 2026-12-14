package br.com.arsoftwaredevelopment.stivestickers.ui.about

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Work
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
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NewReleases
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

private const val DEV_GITHUB = "https://github.com/Ald3b4r4n"
private const val DEV_LINKEDIN = "https://www.linkedin.com/in/antonio-rafael-souza-cruz-de-noronha-249539111/"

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
    val versions by produceState(emptyList<Version>()) {
        value = withContext(Dispatchers.IO) {
            runCatching { context.assets.open("CHANGELOG.md").bufferedReader().use { it.readText() } }
                .map(::parseVersions).getOrDefault(emptyList())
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
                }

                DeveloperCard()

                // Projeto
                AboutCard(stringResource(R.string.about_project)) {
                    LinkRow(Icons.Rounded.Code, stringResource(R.string.source_code), "github.com/${BuildConfig.GITHUB_REPO}") { openUrl(context, repoUrl) }
                    LinkRow(Icons.Rounded.NewReleases, stringResource(R.string.about_all_releases), null) { openUrl(context, "$repoUrl/releases") }
                    InfoRow(Icons.Rounded.Shield, stringResource(R.string.privacy_title), stringResource(R.string.privacy_text))
                }

                if (versions.isNotEmpty()) AboutCard(stringResource(R.string.about_versions)) {
                    versions.forEachIndexed { i, v ->
                        if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        VersionRow(v, startOpen = i == 0)
                    }
                }

                AboutCard(stringResource(R.string.about_licenses)) {
                    LicenseLine("Stive Stickers", stringResource(R.string.about_license_app))
                    LicenseLine("Kotlin, Jetpack Compose, Media3", "Apache License 2.0")
                    LicenseLine("Glide (GIF)", "BSD, MIT, Apache License 2.0")
                    LicenseLine("Google ML Kit", stringResource(R.string.about_license_mlkit))
                    LicenseLine("WhatsApp", stringResource(R.string.about_license_whatsapp))
                }

                Text(
                    stringResource(R.string.about_footer),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                )
            }
        }
    }
}

/** Desenvolvedor, no mesmo formato do Nephalem e do Sidekicker, com as cores do Stive. */
@Composable
private fun DeveloperCard() {
    val context = LocalContext.current
    AboutCard(stringResource(R.string.developer)) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Brand.Lemon)
                .border(2.dp, popInk(), RoundedCornerShape(18.dp))
                .padding(horizontal = 16.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painterResource(R.drawable.about_photo), stringResource(R.string.dev_name),
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(112.dp).clip(CircleShape).border(3.dp, Brand.Ink, CircleShape),
            )
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.dev_name), style = MaterialTheme.typography.headlineSmall, color = Brand.Ink)
            Text(stringResource(R.string.dev_role), style = MaterialTheme.typography.titleMedium, color = Brand.Ink, textAlign = TextAlign.Center)
            Text(
                stringResource(R.string.dev_company_role),
                style = MaterialTheme.typography.bodyMedium, color = Brand.Ink.copy(alpha = 0.78f), textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(stringResource(R.string.dev_bio), style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.dev_bio_personal),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        StackRow(
            Icons.Rounded.PhoneAndroid, "Android", stringResource(R.string.dev_android), Brand.Mint,
            listOf("Kotlin", "Jetpack Compose", "Flutter", "Dart", "Room"),
        )
        StackRow(
            Icons.Rounded.Computer, "Desktop", stringResource(R.string.dev_desktop), Brand.Sky,
            listOf("C++", "C#", "Python", "Kotlin", "Compose Multiplatform", "CMake"),
        )
        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
        LinkRow(Icons.Rounded.Language, stringResource(R.string.dev_site), "antoniorafael.com.br") { openUrl(context, BuildConfig.DEV_SITE) }
        LinkRow(Icons.Rounded.Business, "A&R Software Development", "arsoftwaredevelopment.com.br") { openUrl(context, BuildConfig.COMPANY_SITE) }
        LinkRow(Icons.Rounded.Code, "GitHub", "github.com/Ald3b4r4n") { openUrl(context, DEV_GITHUB) }
        LinkRow(Icons.Rounded.Work, "LinkedIn", "Antônio Rafael Souza Cruz de Noronha") { openUrl(context, DEV_LINKEDIN) }
        Spacer(Modifier.height(10.dp))
        PopButton(
            stringResource(R.string.dev_hire), null, { openUrl(context, BuildConfig.COMPANY_SITE) },
            Modifier.fillMaxWidth(), container = Brand.Mint,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StackRow(icon: ImageVector, title: String, lead: String, color: Color, tech: List<String>) {
    InfoRow(icon, title, lead)
    FlowRow(
        Modifier.padding(start = 36.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        tech.forEach {
            Text(
                it, style = MaterialTheme.typography.labelMedium, color = Brand.Ink,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(color)
                    .border(1.5.dp, Brand.Ink, RoundedCornerShape(8.dp)).padding(horizontal = 9.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun AboutCard(title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Box(
        Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)
            .pop(MaterialTheme.colorScheme.surfaceContainerLowest, popInk(), RoundedCornerShape(22.dp)),
    ) {
        Column(Modifier.padding(18.dp)) {
            if (title != null) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
            }
            content()
        }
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
private fun InfoRow(icon: ImageVector, title: String, detail: String?, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        trailing?.invoke()
    }
}

@Composable
private fun LinkRow(icon: ImageVector, title: String, host: String?, onClick: () -> Unit) {
    InfoRow(icon, title, host, Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).heightIn(min = 48.dp)) {
        Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun LicenseLine(title: String, detail: String) {
    Column(Modifier.padding(vertical = 5.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private class Version(val number: String, val date: String, val lines: List<String>)

/** Separa o CHANGELOG.md por versão ("## [1.2.3] - 2026-01-31"). */
private fun parseVersions(markdown: String): List<Version> =
    markdown.replace("\r", "").split(Regex("(?m)^## ")).drop(1).mapNotNull { block ->
        val m = Regex("""^\[([\d.]+)] - (\d{4})-(\d{2})-(\d{2})""").find(block) ?: return@mapNotNull null
        val (number, y, mo, d) = m.destructured
        Version(number, "$d/$mo/$y", block.lines().drop(1).filter { it.isNotBlank() && !it.startsWith("[") && !it.startsWith("<!--") })
    }

@Composable
private fun VersionRow(version: Version, startOpen: Boolean) {
    var open by remember { mutableStateOf(startOpen) }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { open = !open }.heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("v${version.number}", style = MaterialTheme.typography.titleMedium)
        if (version.number == BuildConfig.VERSION_NAME.substringBefore('-')) {
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.about_installed), style = MaterialTheme.typography.labelSmall, color = Brand.Ink,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Brand.Mint)
                    .border(1.5.dp, Brand.Ink, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
        Spacer(Modifier.weight(1f))
        Text(version.date, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(6.dp))
        Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null)
    }
    AnimatedVisibility(open) {
        Column(Modifier.padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            version.lines.forEach { raw ->
                val line = raw.trim().replace("**", "").replace(Regex("""(?<![\w*])\*([^*]+)\*"""), "$1")
                when {
                    line.startsWith("### ") -> Text(line.removePrefix("### "), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    line.startsWith("- ") -> Row {
                        Text("•", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.width(8.dp))
                        Text(line.removePrefix("- "), style = MaterialTheme.typography.bodySmall)
                    }
                    else -> Text(line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
