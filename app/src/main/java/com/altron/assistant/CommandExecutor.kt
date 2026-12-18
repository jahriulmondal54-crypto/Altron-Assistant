package com.altron.assistant

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.core.content.ContextCompat

class CommandExecutor(
    private val context: Context
) {

    fun execute(intent: AltronIntent): AltronExecutionResult {
        return when (intent) {
            is AltronIntent.Call -> launchCall(intent.target)
            is AltronIntent.OpenApp -> launchApp(intent.target)
            is AltronIntent.SystemSetting -> openSystemSetting(intent.settingType)
            is AltronIntent.OpenUrl -> openUrl(intent.url)
            is AltronIntent.SetVoicePreset -> AltronExecutionResult(
                success = true,
                message = "Voice preset updated to ${intent.preset.name}",
                category = CommandCategory.VOICE_PRESET
            )
            is AltronIntent.RefuseFiles -> AltronExecutionResult(
                success = false,
                message = intent.spokenReply,
                category = CommandCategory.FILE_REFUSED
            )
            is AltronIntent.Chat -> AltronExecutionResult(
                success = true,
                message = intent.spokenReply,
                category = CommandCategory.SMART_AGENT
            )
        }
    }

    private fun launchCall(rawTarget: String): AltronExecutionResult {
        val cleanedNumber = rawTarget.filter { it.isDigit() || it == '+' }
        if (cleanedNumber.isBlank()) {
            return AltronExecutionResult(
                success = false,
                message = "No valid phone number found to call.",
                category = CommandCategory.CALL_ACTION
            )
        }

        val hasCallPermission = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

        return try {
            val action = if (hasCallPermission) Intent.ACTION_CALL else Intent.ACTION_DIAL
            val callIntent = Intent(action, Uri.parse("tel:$cleanedNumber")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(callIntent)
            AltronExecutionResult(
                success = true,
                message = "Calling $cleanedNumber",
                category = CommandCategory.CALL_ACTION
            )
        } catch (e: Exception) {
            AltronExecutionResult(
                success = false,
                message = "Could not start call: ${e.message}",
                category = CommandCategory.CALL_ACTION
            )
        }
    }

    private fun launchApp(appNameOrPackage: String): AltronExecutionResult {
        val query = appNameOrPackage.trim().lowercase()
        if (query.isEmpty()) {
            return AltronExecutionResult(
                success = false,
                message = "No app specified.",
                category = CommandCategory.APP_LAUNCH
            )
        }

        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(mainIntent, 0)

        val matched = resolveInfos.firstOrNull { info ->
            val label = info.loadLabel(pm)?.toString()?.lowercase().orEmpty()
            val pkg = info.activityInfo?.packageName?.lowercase().orEmpty()
            label.contains(query) || pkg.contains(query)
        }

        val targetIntent = matched?.activityInfo?.packageName?.let { pkg ->
            pm.getLaunchIntentForPackage(pkg)
        } ?: pm.getLaunchIntentForPackage(appNameOrPackage.trim())

        return if (targetIntent != null) {
            try {
                targetIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(targetIntent)
                AltronExecutionResult(
                    success = true,
                    message = "Opened $appNameOrPackage",
                    category = CommandCategory.APP_LAUNCH
                )
            } catch (e: Exception) {
                AltronExecutionResult(
                    success = false,
                    message = "Failed to open $appNameOrPackage: ${e.message}",
                    category = CommandCategory.APP_LAUNCH
                )
            }
        } else {
            AltronExecutionResult(
                success = false,
                message = "App not found: $appNameOrPackage",
                category = CommandCategory.APP_LAUNCH
            )
        }
    }

    private fun openSystemSetting(settingType: SystemSettingType): AltronExecutionResult {
        val action = when (settingType) {
            SystemSettingType.WIFI -> Settings.ACTION_WIFI_SETTINGS
            SystemSettingType.BLUETOOTH -> Settings.ACTION_BLUETOOTH_SETTINGS
            SystemSettingType.GENERAL -> Settings.ACTION_SETTINGS
        }

        return try {
            val intent = Intent(action).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            AltronExecutionResult(
                success = true,
                message = "Opened ${settingType.name} settings",
                category = CommandCategory.SYSTEM_SETTINGS
            )
        } catch (e: Exception) {
            AltronExecutionResult(
                success = false,
                message = "Could not open settings: ${e.message}",
                category = CommandCategory.SYSTEM_SETTINGS
            )
        }
    }

    private fun openUrl(rawUrl: String): AltronExecutionResult {
        val normalizedUrl = when {
            rawUrl.startsWith("http://") || rawUrl.startsWith("https://") -> rawUrl
            else -> "https://$rawUrl"
        }

        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalizedUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            AltronExecutionResult(
                success = true,
                message = "Opened $normalizedUrl",
                category = CommandCategory.OPEN_URL
            )
        } catch (e: Exception) {
            AltronExecutionResult(
                success = false,
                message = "Could not open URL: ${e.message}",
                category = CommandCategory.OPEN_URL
            )
        }
    }
}
