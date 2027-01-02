package app.beansontoast.pastille.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import app.beansontoast.design.OpensChevron
import app.beansontoast.design.SettingsGroup
import app.beansontoast.design.SettingsRow
import app.beansontoast.pastille.clipboard.copyOwnText
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.beansontoast.pastille.BuildConfig
import app.beansontoast.pastille.crash.CrashLog

private const val SOURCE_URL = "https://github.com/kud/pastille"
internal const val STUDIO = "Beans on Toast"

/** "0.1.5 (16)", plus "debug" for the debug build, which installs beside the release one. */
internal fun versionLabel(versionName: String, versionCode: Int, debug: Boolean): String =
    "$versionName ($versionCode)" + if (debug) " · debug" else ""

@Composable
internal fun AboutGroup() {
    val context = LocalContext.current
    val version = versionLabel(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE, BuildConfig.DEBUG)
    // Read again on resume: a crash leaves the app, so the report appears on the next visit.
    var hasCrashReport by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        hasCrashReport = CrashLog.forContext(context).entries().isNotEmpty()
        onPauseOrDispose { }
    }
    var showCrash by remember { mutableStateOf(false) }
    var showNotices by remember { mutableStateOf(false) }

    SettingsGroup(title = "About") {
        SettingsRow(
            title = "Pastille",
            detail = "Version $version",
            icon = rememberVectorPainter(Icons.Rounded.Info),
            onClickLabel = "Copy version",
            onClick = {
                copyOwnText(context, "Pastille $version")
                // Android 13 and later confirm a copy themselves.
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                    Toast.makeText(context, "Version copied", Toast.LENGTH_SHORT).show()
                }
            },
        )
        // The github build's updater; nothing in the fdroid build.
        UpdateAboutRow()
        SettingsRow(
            title = "Made by",
            detail = STUDIO,
            icon = rememberVectorPainter(Icons.Rounded.Groups),
        )
        SettingsRow(
            title = "Source code",
            detail = "github.com/kud/pastille",
            icon = rememberVectorPainter(Icons.Rounded.Code),
            onClickLabel = "Open in browser",
            onClick = {
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SOURCE_URL)))
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(context, "No app here can open links", Toast.LENGTH_SHORT).show()
                }
            },
            trailing = {
                Icon(
                    Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            },
        )
        SettingsRow(
            title = "Licence",
            detail = "GPL-3.0-or-later",
            icon = rememberVectorPainter(Icons.Rounded.Gavel),
        )
        SettingsRow(
            title = "Third-party notices",
            detail = "Code from others that Pastille includes",
            icon = rememberVectorPainter(Icons.Rounded.Description),
            onClickLabel = "Open notices",
                onClick = { showNotices = true },
            trailing = { OpensChevron() },
        )
        if (hasCrashReport) {
            SettingsRow(
                title = "Last crash report",
                detail = "To copy into a bug report",
                icon = rememberVectorPainter(Icons.Rounded.BugReport),
                onClickLabel = "Open report",
                onClick = { showCrash = true },
                trailing = { OpensChevron() },
            )
        }
    }

    if (showCrash) CrashReportDialog(onDismiss = { showCrash = false })
    if (showNotices) ThirdPartyNoticesDialog(onDismiss = { showNotices = false })
}
