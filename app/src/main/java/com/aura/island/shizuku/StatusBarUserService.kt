package com.aura.island.shizuku

class StatusBarUserService : IStatusBarService.Stub() {
    private var originalIconBlacklist: String? = null

    override fun setExpanded(expanded: Boolean) {
        if (expanded) {
            if (originalIconBlacklist == null) {
                originalIconBlacklist = execute("settings", "get", "secure", "icon_blacklist").trim()
            }
            execute("cmd", "statusbar", "send-disable-flag", "0x00000002")
            execute("settings", "put", "secure", "icon_blacklist", "clock,alarm_clock")
        } else {
            restore()
        }
    }

    override fun restore() {
        execute("cmd", "statusbar", "send-disable-flag", "0")
        val original = originalIconBlacklist ?: return
        if (original == "null" || original.isBlank()) {
            execute("settings", "delete", "secure", "icon_blacklist")
        } else {
            execute("settings", "put", "secure", "icon_blacklist", original)
        }
        originalIconBlacklist = null
    }

    private fun execute(vararg arguments: String): String {
        val process = ProcessBuilder(*arguments).redirectErrorStream(true).start()
        val output = process.inputStream.bufferedReader().use { it.readText() }
        val exitCode = process.waitFor()
        check(exitCode == 0) {
            "System status-bar command failed ($exitCode): ${output.take(240)}"
        }
        return output
    }
}
