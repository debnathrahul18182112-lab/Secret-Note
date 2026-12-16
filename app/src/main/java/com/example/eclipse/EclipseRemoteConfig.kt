package com.example.eclipse

import org.json.JSONArray
import org.json.JSONObject

data class EclipseBanner(
    val enabled: Boolean = false,
    val title: String = "",
    val message: String = "",
    val type: String = "info",
    val actionLabel: String = "",
    val actionUrl: String = ""
)

data class EclipseLabModule(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val description: String = "",
    val enabled: Boolean = true,
    val mode: String = "url", // "url" or "inline_html"
    val url: String = "",
    val inlineHtml: String = ""
)

data class EclipseAppConfig(
    val maintenance: Boolean = false,
    val maintenanceMessage: String = "",
    val banner: EclipseBanner = EclipseBanner(),
    val featureFlags: Map<String, Boolean> = emptyMap(),
    val remoteVars: Map<String, String> = emptyMap(),
    val labsModules: List<EclipseLabModule> = emptyList(),
    val fetchedAtMs: Long = 0L
) {
    val activeLabsModules: List<EclipseLabModule>
        get() = labsModules.filter { it.enabled && (it.url.isNotBlank() || it.inlineHtml.isNotBlank()) }

    val hasLabsModules: Boolean
        get() = activeLabsModules.isNotEmpty()

    fun remoteDefaultWebReaderUrl(): String? {
        val raw = (remoteVars["default_web_reader_url"] ?: remoteVars["web_reader_url"])?.trim()
            ?: return null
        return if (raw.startsWith("https://")) raw else null
    }

    companion object {
        fun parseFromRootJson(
            rawJson: String,
            appId: String,
            fetchedAtMs: Long = System.currentTimeMillis()
        ): EclipseAppConfig? {
            return try {
                val root = JSONObject(rawJson)
                val appsObj = root.optJSONObject("apps")
                val appObj = appsObj?.optJSONObject(appId)
                    ?: root.optJSONObject(appId)
                    ?: if (
                        root.has("maintenance") ||
                        root.has("maintenanceMode") ||
                        root.has("banner") ||
                        root.has("labsModules") ||
                        root.has("dynamicModules")
                    ) root else null
                if (appObj == null) return EclipseAppConfig(fetchedAtMs = fetchedAtMs)
                parseAppObject(appObj, fetchedAtMs)
            } catch (_: Exception) {
                null
            }
        }

        private fun parseAppObject(obj: JSONObject, fetchedAtMs: Long): EclipseAppConfig {
            val maintenance = when {
                obj.has("maintenance") -> obj.optBoolean("maintenance", false)
                else -> obj.optBoolean("maintenanceMode", false)
            }
            val maintenanceMessage = obj.optString("maintenanceMessage", "").trim()

            val bannerObj = obj.optJSONObject("banner")
            val banner = if (bannerObj != null) {
                EclipseBanner(
                    enabled = bannerObj.optBoolean("enabled", false),
                    title = bannerObj.optString("title", "").trim(),
                    message = bannerObj.optString("message", "").trim(),
                    type = bannerObj.optString("type", "info").trim().lowercase(),
                    actionLabel = bannerObj.optString(
                        "actionLabel",
                        bannerObj.optString("ctaLabel", "")
                    ).trim(),
                    actionUrl = bannerObj.optString(
                        "actionUrl",
                        bannerObj.optString("ctaUrl", "")
                    ).trim()
                )
            } else {
                EclipseBanner()
            }

            val flagsMap = LinkedHashMap<String, Boolean>()
            obj.optJSONObject("featureFlags")?.let { flagsJson ->
                val keys = flagsJson.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    flagsMap[key] = flagsJson.optBoolean(key, false)
                }
            }

            val varsMap = LinkedHashMap<String, String>()
            obj.optJSONObject("remoteVars")?.let { varsJson ->
                val keys = varsJson.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val value = varsJson.opt(key)
                    if (value != null && value !== JSONObject.NULL) {
                        varsMap[key] = value.toString()
                    }
                }
            }

            val modulesArray = obj.optJSONArray("labsModules") ?: obj.optJSONArray("dynamicModules")
            val modulesList = parseLabModules(modulesArray)

            return EclipseAppConfig(
                maintenance = maintenance,
                maintenanceMessage = maintenanceMessage,
                banner = banner,
                featureFlags = flagsMap,
                remoteVars = varsMap,
                labsModules = modulesList,
                fetchedAtMs = fetchedAtMs
            )
        }

        private fun parseLabModules(array: JSONArray?): List<EclipseLabModule> {
            if (array == null) return emptyList()
            val list = ArrayList<EclipseLabModule>(array.length())
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val id = item.optString("id", "lab_$i").trim().ifEmpty { "lab_$i" }
                val title = item.optString("title", item.optString("name", "Lab Module")).trim()
                val subtitle = item.optString("subtitle", "").trim()
                val description = item.optString("description", "").trim()
                val enabled = item.optBoolean("enabled", true)
                val url = item.optString("url", "").trim()
                val inlineHtml = item.optString(
                    "inline_html",
                    item.optString("inlineHtml", item.optString("html", ""))
                ).trim()
                val rawMode = item.optString("mode", item.optString("type", "")).trim().lowercase()
                val mode = when {
                    rawMode == "inline_html" || rawMode == "html" -> "inline_html"
                    rawMode == "url" || rawMode == "web" -> "url"
                    inlineHtml.isNotEmpty() && url.isEmpty() -> "inline_html"
                    else -> "url"
                }
                list.add(
                    EclipseLabModule(
                        id = id,
                        title = title.ifEmpty { "Lab Module" },
                        subtitle = subtitle,
                        description = description,
                        enabled = enabled,
                        mode = mode,
                        url = url,
                        inlineHtml = inlineHtml
                    )
                )
            }
            return list
        }
    }
}
