package com.gumlaybeg.op.ui.component

import android.app.LocaleManager as FrameworkLocaleManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.LocaleList
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.stringPreferencesKey
import com.gumlaybeg.op.R
import com.gumlaybeg.op.constants.LanguageCodeToName
import com.gumlaybeg.op.constants.SYSTEM_DEFAULT
import com.gumlaybeg.op.utils.rememberPreference
import java.util.Locale

class LocaleManager private constructor(private val context: Context) {
    fun getCurrentLocaleTag(): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val systemLocaleManager = context.getSystemService(FrameworkLocaleManager::class.java)
            val locales = systemLocaleManager?.applicationLocales
            if (locales != null && !locales.isEmpty) {
                return locales[0].toLanguageTag()
            }
        }
        return SYSTEM_DEFAULT
    }

    fun applyLocale(languageTag: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val systemLocaleManager = context.getSystemService(FrameworkLocaleManager::class.java)
            systemLocaleManager?.applicationLocales = if (languageTag == SYSTEM_DEFAULT) {
                LocaleList.getEmptyLocaleList()
            } else {
                LocaleList.forLanguageTags(languageTag)
            }
        } else {
            val locale = if (languageTag == SYSTEM_DEFAULT) {
                Locale.getDefault()
            } else {
                Locale.forLanguageTag(languageTag)
            }
            Locale.setDefault(locale)
            val config = Configuration(context.resources.configuration)
            config.setLocale(locale)
            @Suppress("DEPRECATION")
            context.resources.updateConfiguration(config, context.resources.displayMetrics)
        }
    }

    companion object {
        @Volatile
        private var instance: LocaleManager? = null

        fun getInstance(context: Context): LocaleManager =
            instance ?: synchronized(this) {
                instance ?: LocaleManager(context.applicationContext).also { instance = it }
            }
    }
}

private val AppLocalePreferenceKey = stringPreferencesKey("app_language")

@Composable
fun LanguagePreference() {
    val context = LocalContext.current
    val localeManager = remember(context) { LocaleManager.getInstance(context) }
    var selectedLanguage by rememberPreference(AppLocalePreferenceKey, defaultValue = SYSTEM_DEFAULT)
    var showDialog by remember { mutableStateOf(false) }

    val languageEntries = remember {
        listOf(SYSTEM_DEFAULT) + LanguageCodeToName.keys.toList()
    }

    val currentDisplay = LanguageCodeToName.getOrElse(selectedLanguage) {
        stringResource(R.string.system_default)
    }

    PreferenceEntry(
        title = { Text(stringResource(R.string.configure_app_language)) },
        description = currentDisplay,
        icon = { Icon(painterResource(R.drawable.language), contentDescription = null) },
        onClick = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                showDialog = true
            } else {
                showDialog = true
            }
        }
    )

    if (showDialog) {
        ListDialog(
            onDismiss = { showDialog = false }
        ) {
            items(languageEntries) { code ->
                val label = LanguageCodeToName.getOrElse(code) {
                    stringResource(R.string.system_default)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedLanguage = code
                            localeManager.applyLocale(code)
                            showDialog = false
                            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                                try {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                                        val intent = Intent(Settings.ACTION_APP_LOCALE_SETTINGS).apply {
                                            data = Uri.fromParts("package", context.packageName, null)
                                        }
                                        context.startActivity(intent)
                                    }
                                } catch (_: Exception) {
                                    Toast.makeText(
                                        context,
                                        R.string.restart_to_take_effect,
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    RadioButton(
                        selected = code == selectedLanguage,
                        onClick = null
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(text = label)
                }
            }
        }
    }
}
