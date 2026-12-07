package com.novafloat.youtube

import android.net.Uri

object YouTubeIds {
    fun extract(raw: String): String? {
        if (raw.matches(Regex("^[A-Za-z0-9_-]{11}$"))) return raw
        return try {
            val u = Uri.parse(if (raw.startsWith("http")) raw else "https://$raw")
            val h = (u.host ?: "").lowercase()
            val id = when {
                h == "youtu.be" || h.endsWith(".youtu.be") -> u.lastPathSegment
                h.contains("youtube.com") && u.path == "/watch" -> u.getQueryParameter("v")
                h.contains("youtube.com") && listOf("/shorts/", "/embed/", "/live/").any { u.path?.startsWith(it) == true } -> u.pathSegments.getOrNull(1)
                else -> null
            }
            id?.takeIf { it.matches(Regex("^[A-Za-z0-9_-]{11}$")) }
        } catch (_: Exception) { null }
    }
}