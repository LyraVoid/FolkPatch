package me.bmax.apatch.ui.screen.settings

enum class SelinuxMode(val configValue: String) {
    MAGISKPOLICY("magiskpolicy"),
    SELINUX_HIDE("selinux_hide"),
    AVC_MODE("avc_mode");

    companion object {
        fun fromConfigValue(value: String?): SelinuxMode = when (value?.trim()) {
            SELINUX_HIDE.configValue -> SELINUX_HIDE
            AVC_MODE.configValue -> AVC_MODE
            else -> MAGISKPOLICY
        }
    }
}
