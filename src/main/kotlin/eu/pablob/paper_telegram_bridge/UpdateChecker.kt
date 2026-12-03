package eu.pablob.paper_telegram_bridge

import net.kyori.adventure.text.Component
import okhttp3.OkHttpClient
import okhttp3.Request
import org.bukkit.entity.Player
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.util.logging.Logger

class UpdateChecker(private val logger: Logger) {
    private val client = OkHttpClient()

    @Volatile
    var outdatedMessage: String? = null
        private set

    fun logMessagePluginOutdated(currentVersion: String) {
        val request = Request.Builder()
            .url(Constants.UpdateChecker.UPDATE_CHECK_URL)
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    logger.fine("Update check failed with HTTP ${response.code}.")
                    return
                }

                val latestReleaseJsonString = response.body?.string()
                if (latestReleaseJsonString == null) {
                    logger.fine("Update check returned an empty response.")
                    return
                }

                val latestReleaseJson = JSONObject(latestReleaseJsonString)
                if (isPluginOutdated(currentVersion, latestReleaseJson)) {
                    val latestVersion = latestReleaseJson.getString("tag_name")
                    val message =
                        "A new version of §b§lPaperTelegramBridge§f§r is available: §l$latestVersion.§r " +
                            "Currently using version §l$currentVersion§r, please update to the latest version."
                    outdatedMessage = message
                    logger.warning(message.escapeColorCodes())
                }
            }
        } catch (e: IOException) {
            logger.fine("Update check failed: ${e.message}")
        } catch (e: JSONException) {
            logger.fine("Could not read the latest plugin release: ${e.message})")
        }
    }

    fun isPluginOutdated(currentVersion: String, latestReleaseJson: JSONObject): Boolean {
        val latestVersion = latestReleaseJson.getString("tag_name")
        return currentVersion != latestVersion
    }

    internal fun notifyOperatorAboutOutdatedPlugin(player: Player) {
        val message = outdatedMessage ?: return
        if (!player.isOp ) return
        player.sendMessage(Component.text(message))
    }
}