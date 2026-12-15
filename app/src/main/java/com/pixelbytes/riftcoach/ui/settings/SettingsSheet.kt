package com.pixelbytes.riftcoach.ui.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import com.pixelbytes.riftcoach.BuildConfig
import com.pixelbytes.riftcoach.R
import com.pixelbytes.riftcoach.data.remote.WildRiftFireParser
import com.pixelbytes.riftcoach.data.settings.ThemeMode
import com.pixelbytes.riftcoach.ui.components.SourceNote
import com.pixelbytes.riftcoach.ui.theme.ThemeState

/** Appearance, language, data source and credits. */
@Composable
fun SettingsSheet(theme: ThemeState, onTheme: (ThemeState) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val uri = LocalUriHandler.current
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 32.dp).navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            stringResource(R.string.settings),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = cs.onSurface,
            modifier = Modifier.padding(start = 4.dp, top = 2.dp, bottom = 4.dp),
        )

        Section(stringResource(R.string.appearance)) {
            Segmented(
                options = listOf(R.string.theme_system, R.string.theme_light, R.string.theme_dark).map { stringResource(it) },
                selected = theme.mode.ordinal,
                onSelect = { onTheme(theme.copy(mode = ThemeMode.entries[it])) },
            )
            Spacer(Modifier.height(14.dp))
            PalettePicker(theme, onTheme)
            Spacer(Modifier.height(10.dp))
            SwitchRow(stringResource(R.string.amoled_black), stringResource(R.string.amoled_black_sub), theme.amoled) {
                onTheme(theme.copy(amoled = it))
            }
        }

        Section(stringResource(R.string.language)) { LanguagePicker() }

        Section(stringResource(R.string.data_source)) {
            SourceNote()
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.riot_note), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            Spacer(Modifier.height(2.dp))
            TextButton({ uri.openUri(WildRiftFireParser.SITE) }, contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp)) {
                Text(stringResource(R.string.visit_wildriftfire), style = MaterialTheme.typography.labelLarge)
            }
        }

        Text(
            stringResource(R.string.about_line, BuildConfig.VERSION_NAME),
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
        )
    }
}

/** System / English / Arabic. AppCompat stores the choice and recreates the activity. */
@Composable
private fun LanguagePicker() {
    val tags = listOf("", "en", "ar")
    var current by remember { mutableStateOf(AppCompatDelegate.getApplicationLocales().toLanguageTags().substringBefore('-')) }
    Segmented(
        options = listOf(stringResource(R.string.theme_system), stringResource(R.string.lang_english), stringResource(R.string.lang_arabic)),
        selected = tags.indexOf(current).coerceAtLeast(0),
        onSelect = {
            current = tags[it]
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tags[it]))
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { i, label ->
            SegmentedButton(i == selected, { onSelect(i) }, SegmentedButtonDefaults.itemShape(i, options.size), icon = {}) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = cs.primary,
            modifier = Modifier.padding(start = 4.dp),
        )
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = cs.surfaceContainer,
            contentColor = cs.onSurface,
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.fillMaxWidth().padding(14.dp), content = content)
        }
    }
}

@Composable
private fun SwitchRow(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) = Row(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(role = Role.Switch) { onChange(!checked) }
        .heightIn(min = 56.dp).padding(vertical = 4.dp),
) {
    Column(Modifier.weight(1f).padding(top = 3.dp, end = 8.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
        Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Switch(checked, null)
}
