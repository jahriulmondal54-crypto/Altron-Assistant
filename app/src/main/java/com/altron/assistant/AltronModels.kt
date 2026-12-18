package com.altron.assistant

enum class CoreState {
    STANDBY,
    LISTENING,
    EXECUTING,
    SPEAKING
}

enum class Speaker {
    USER,
    ALTRON,
    SYSTEM
}

enum class VoicePreset {
    DEEP,
    FRIENDLY
}

enum class CommandCategory {
    WAKE,
    SYSTEM_SETTINGS,
    OPEN_URL,
    VOICE_PRESET,
    APP_LAUNCH,
    CALL_ACTION,
    FILE_REFUSED,
    SMART_AGENT,
    UNKNOWN
}

enum class SystemSettingType {
    WIFI,
    BLUETOOTH,
    GENERAL
}

data class HudMessage(
    val id: Long = System.nanoTime(),
    val speaker: Speaker,
    val text: String,
    val languageCode: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class VoiceSettings(
    val pitch: Float = 0.65f,
    val speechRate: Float = 0.88f,
    val asrLanguageTag: String = "auto"
)

data class AltronHudState(
    val coreState: CoreState = CoreState.STANDBY,
    val isServiceRunning: Boolean = false,
    val micRmsNormalized: Float = 0f,
    val ttsEnergyNormalized: Float = 0f,
    val livePartialSpeech: String = "",
    val lastHeardText: String = "",
    val lastReplyText: String = "",
    val detectedLanguage: String = "en-US",
    val activeActionBanner: String? = null,
    val activeVoiceLabel: String = "Deep Core Male",
    val aiStatusMessage: String? = null,
    val hasMicPermission: Boolean = false,
    val hasContactsPermission: Boolean = false,
    val hasCallPermission: Boolean = false,
    val messages: List<HudMessage> = emptyList()
)

data class ParsedCommand(
    val rawText: String,
    val normalizedText: String,
    val category: CommandCategory,
    val target: String = ""
)

data class AltronExecutionResult(
    val success: Boolean,
    val message: String,
    val category: CommandCategory = CommandCategory.UNKNOWN
)

sealed interface AltronIntent {
    val spokenReply: String
    val languageCode: String

    data class Call(
        val target: String,
        override val spokenReply: String,
        override val languageCode: String
    ) : AltronIntent

    data class OpenApp(
        val target: String,
        override val spokenReply: String,
        override val languageCode: String
    ) : AltronIntent

    data class SystemSetting(
        val settingType: SystemSettingType,
        override val spokenReply: String,
        override val languageCode: String
    ) : AltronIntent

    data class OpenUrl(
        val url: String,
        override val spokenReply: String,
        override val languageCode: String
    ) : AltronIntent

    data class SetVoicePreset(
        val preset: VoicePreset,
        override val spokenReply: String,
        override val languageCode: String
    ) : AltronIntent

    data class RefuseFiles(
        override val spokenReply: String,
        override val languageCode: String
    ) : AltronIntent

    data class Chat(
        override val spokenReply: String,
        override val languageCode: String
    ) : AltronIntent
}
