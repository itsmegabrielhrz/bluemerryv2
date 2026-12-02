package id.my.bluemerry.nativeapp.data.network

import android.content.Context
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import org.json.JSONArray
import org.json.JSONObject

class PersistentCookieJar(context: Context) : CookieJar {

    private val prefs = context.getSharedPreferences("bm_native_cookies", Context.MODE_PRIVATE)
    private val lock = Any()
    private val store = mutableMapOf<String, Cookie>()

    init {
        loadFromDisk()
    }

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        synchronized(lock) {
            val now = System.currentTimeMillis()
            for (c in cookies) {
                val key = "${c.domain}|${c.path}|${c.name}"
                if (c.expiresAt <= now) {
                    store.remove(key)
                } else {
                    store[key] = c
                }
            }
            persistToDisk()
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val expiredKeys = mutableListOf<String>()
            val matched = mutableListOf<Cookie>()
            for ((k, c) in store) {
                if (c.expiresAt <= now) {
                    expiredKeys.add(k)
                } else if (c.matches(url)) {
                    matched.add(c)
                }
            }
            if (expiredKeys.isNotEmpty()) {
                expiredKeys.forEach { store.remove(it) }
                persistToDisk()
            }
            return matched
        }
    }

    fun clearAll() {
        synchronized(lock) {
            store.clear()
            prefs.edit().remove("cookies_json").apply()
        }
    }

    private fun persistToDisk() {
        val arr = JSONArray()
        for (c in store.values) {
            val obj = JSONObject().apply {
                put("name", c.name)
                put("value", c.value)
                put("expiresAt", c.expiresAt)
                put("domain", c.domain)
                put("path", c.path)
                put("secure", c.secure)
                put("httpOnly", c.httpOnly)
                put("hostOnly", c.hostOnly)
            }
            arr.put(obj)
        }
        prefs.edit().putString("cookies_json", arr.toString()).apply()
    }

    private fun loadFromDisk() {
        val raw = prefs.getString("cookies_json", null) ?: return
        try {
            val arr = JSONArray(raw)
            val now = System.currentTimeMillis()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val expires = obj.optLong("expiresAt", 0L)
                if (expires <= now) continue
                val builder = Cookie.Builder()
                    .name(obj.getString("name"))
                    .value(obj.getString("value"))
                    .expiresAt(expires)
                    .path(obj.optString("path", "/"))
                val domain = obj.getString("domain")
                if (obj.optBoolean("hostOnly", false)) {
                    builder.hostOnlyDomain(domain)
                } else {
                    builder.domain(domain)
                }
                if (obj.optBoolean("secure", false)) builder.secure()
                if (obj.optBoolean("httpOnly", false)) builder.httpOnly()
                val cookie = builder.build()
                store["${cookie.domain}|${cookie.path}|${cookie.name}"] = cookie
            }
        } catch (_: Throwable) {
        }
    }
}
