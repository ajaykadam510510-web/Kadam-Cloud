package com.example.data.remote

import com.example.BuildConfig

object SupabaseConfig {
    const val STORAGE_BUCKET = "kadam-cloud-files"

    val url: String
        get() = normalizeSupabaseUrl(BuildConfig.SUPABASE_URL)

    val anonKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY.trim()

    val isConfigured: Boolean
        get() = url.startsWith("https://") &&
            !url.contains("your-project-id", ignoreCase = true) &&
            anonKey.isNotEmpty() &&
            !anonKey.contains("your-supabase-anon-key", ignoreCase = true)

    internal fun normalizeSupabaseUrl(rawValue: String): String {
        val raw = rawValue.trim().trimEnd('/')
        if (raw.isEmpty() || raw.contains("your-project-id", ignoreCase = true)) {
            return ""
        }
        return when {
            raw.startsWith("https://") || raw.startsWith("http://") -> raw
            raw.contains(".") -> "https://$raw"
            else -> "https://$raw.supabase.co"
        }
    }
}
