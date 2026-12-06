package com.example.tracking

import android.view.accessibility.AccessibilityNodeInfo
import com.example.model.ShortFormPlatform

data class DetectionSnapshot(
  val platform: ShortFormPlatform,
  val isInShortFormFeed: Boolean,
  val isTemporaryOverlay: Boolean,
  val contentSignature: String?,
  val reason: String,
)

object ShortFormDetector {

  private val igExcludedTokens = listOf(
    "direct_inbox", "direct_thread", "direct_message", "row_inbox",
    "profile_header", "profile_tab", "user_profile", "story_viewer",
    "reel_viewer_image", "reel_viewer_progress", "camera_fragment",
    "search_edit_text", "row_feed_photo", "feed_carousel",
    "row_feed_profile_header", "explore_grid",
  )

  private val igReelsTokens = listOf(
    "clips_viewer", "clips_video", "clips_tab", "clips_pager",
    "clips_media", "clips_root", "clips_author", "clips_audio",
    "clips_ufi", "clips_right", "clips_like", "clips_caption",
    "clips_swipe", "clips_overlay", "clips_container",
    "clips_comment", "clips_share", "clips_remix", "video_subtitles_view",
  )

  private val igOverlayTokens = listOf(
    "comments_sheet", "comment_composer", "comment_list",
    "share_sheet", "direct_share_sheet", "sharesheet",
    "bottom_sheet_container", "ig_bottom_sheet",
  )

  private val ytExcludedTokens = listOf(
    "search_results", "watch_while", "next_gen_watch",
    "player_fragment", "subscription_manager", "mini_player",
    "related_chip_cloud",
  )

  private val ytShortsTokens = listOf(
    "reel_watch", "reel_player", "shorts_player", "reel_recycler",
    "shorts_video", "reel_progress_bar", "shorts_pivot",
    "reel_multi_format", "shorts_like", "shorts_comment",
    "reel_channel_bar", "reel_like_button", "reel_comment_button",
    "reel_share_button", "reel_subscribe_button", "reel_watch_fragment_root",
    "reel_player_page_container", "shorts_video_title",
  )

  private val ytOverlayTokens = listOf(
    "engagement_panel_content", "comments_entry_point_header",
    "comment_composer", "share_panel", "bottom_sheet",
  )

  private val ttExcludedTokens = listOf(
    "chat_message", "chat_list", "chatactivity", "im_chat", "im_message",
    "inbox_activity", "direct_message", "profile_header",
    "user_profile", "search_bar", "login_container", "settings_page",
  )

  private val ttFeedTokens = listOf(
    "feed_viewpager", "vertical_viewpager", "video_pager", "aweme_main_feed",
    "aweme_video", "feed_aweme", "homepage_hot", "homepage_follow", "detail_feed",
    "player_view", "music_title", "feed_desc", "digg", "video_container",
    "feedfragment", "detailfeedfragment",
  )

  private val ttOverlayTokens = listOf(
    "comment_list", "comment_panel", "comment_input",
    "share_panel", "bottom_sheet",
  )

  private val idTokenRegex = Regex("[^a-z0-9]+")

  fun classifySnapshot(
    packageName: String?,
    className: String?,
    viewIds: List<String>,
    texts: List<String>,
    hasScrollableContainer: Boolean,
  ): DetectionSnapshot? {
    val platform = ShortFormPlatform.fromPackageName(packageName) ?: return null
    val joinedIds = viewIds.joinToString(" ").lowercase()
    val joinedClass = (className ?: "").lowercase()
    val joinedTexts = texts.joinToString(" ").lowercase()
    val combined = "$joinedIds $joinedClass"

    return when (platform) {
      ShortFormPlatform.INSTAGRAM_REELS -> classifyInstagram(combined, joinedTexts, viewIds, texts, hasScrollableContainer)
      ShortFormPlatform.YOUTUBE_SHORTS -> classifyYouTube(combined, joinedTexts, viewIds, texts, hasScrollableContainer)
      ShortFormPlatform.TIKTOK -> classifyTikTok(combined, joinedTexts, viewIds, texts, hasScrollableContainer)
    }
  }

  private fun containsIdToken(combinedLower: String, tokens: List<String>): Boolean {
    val splitParts = idTokenRegex.split(combinedLower).filter { it.isNotEmpty() }
    return tokens.any { token ->
      if (token.contains('_')) {
        combinedLower.contains(token)
      } else {
        splitParts.any { part -> part == token || part.contains(token) }
      }
    }
  }

  private fun classifyInstagram(
    combined: String,
    joinedTexts: String,
    viewIds: List<String>,
    texts: List<String>,
    hasScrollableContainer: Boolean,
  ): DetectionSnapshot {
    val isOverlay = igOverlayTokens.any { combined.contains(it) } ||
      (joinedTexts.contains("add a comment") && joinedTexts.contains("comments"))
    val hasStrongReelsId = igReelsTokens.any { combined.contains(it) }
    val hasActionCluster = hasScrollableContainer && (
      (joinedTexts.contains("reel") && (joinedTexts.contains("like") || joinedTexts.contains("comment") || joinedTexts.contains("share") || joinedTexts.contains("audio"))) ||
        (joinedTexts.contains("original audio") && !joinedTexts.contains("story")) ||
        (joinedTexts.contains("reels") && joinedTexts.contains("remix"))
      )
    val hasReelsSignal = hasStrongReelsId || hasActionCluster
    val isExcluded = !hasStrongReelsId && (
      igExcludedTokens.any { combined.contains(it) } ||
        (joinedTexts.contains("send message") && !combined.contains("clips"))
      )

    val inFeed = hasReelsSignal && !isExcluded && !isOverlay
    val sig = buildContentSignature(ShortFormPlatform.INSTAGRAM_REELS, texts)
    return DetectionSnapshot(
      platform = ShortFormPlatform.INSTAGRAM_REELS,
      isInShortFormFeed = inFeed,
      isTemporaryOverlay = isOverlay && hasReelsSignal,
      contentSignature = if (inFeed) sig else null,
      reason = when {
        isOverlay -> "IG Reels comments/share overlay"
        isExcluded -> "IG non-Reels surface"
        inFeed -> "IG Reels feed detected"
        else -> "IG general browsing"
      },
    )
  }

  private fun classifyYouTube(
    combined: String,
    joinedTexts: String,
    viewIds: List<String>,
    texts: List<String>,
    hasScrollableContainer: Boolean,
  ): DetectionSnapshot {
    val isOverlay = ytOverlayTokens.any { combined.contains(it) }
    val hasShortsId = ytShortsTokens.any { combined.contains(it) }
    val hasShortsLabelCluster = hasScrollableContainer && (
      (joinedTexts.contains("like this video") && joinedTexts.contains("dislike this video")) ||
        (joinedTexts.contains("shorts") && (joinedTexts.contains("remix") || joinedTexts.contains("view comments") || joinedTexts.contains("subscribe") || joinedTexts.contains("sound")))
      )
    val hasShortsSignal = hasShortsId || hasShortsLabelCluster
    val isExcluded = !hasShortsSignal && ytExcludedTokens.any { combined.contains(it) }

    val inFeed = hasShortsSignal && !isExcluded && !isOverlay
    val sig = buildContentSignature(ShortFormPlatform.YOUTUBE_SHORTS, texts)
    return DetectionSnapshot(
      platform = ShortFormPlatform.YOUTUBE_SHORTS,
      isInShortFormFeed = inFeed,
      isTemporaryOverlay = isOverlay && hasShortsSignal,
      contentSignature = if (inFeed) sig else null,
      reason = when {
        isOverlay -> "YT Shorts comments/share overlay"
        isExcluded -> "YT regular video/search"
        inFeed -> "YT Shorts player detected"
        else -> "YT general browsing"
      },
    )
  }

  private fun classifyTikTok(
    combined: String,
    joinedTexts: String,
    viewIds: List<String>,
    texts: List<String>,
    hasScrollableContainer: Boolean,
  ): DetectionSnapshot {
    val isOverlay = ttOverlayTokens.any { combined.contains(it) } ||
      (joinedTexts.contains("add comment") && joinedTexts.contains("comments"))

    val hasLabelCluster = hasScrollableContainer && (
      ((joinedTexts.contains("for you") || joinedTexts.contains("following") || joinedTexts.contains("friends")) &&
        (joinedTexts.contains("like") || joinedTexts.contains("comment") || joinedTexts.contains("share") || joinedTexts.contains("sound") || joinedTexts.contains("create") || joinedTexts.contains("favorite"))) ||
        joinedTexts.contains("like video") ||
        joinedTexts.contains("add to favorites") ||
        joinedTexts.contains("share video") ||
        joinedTexts.contains("original sound")
      )
    val hasStrongFeedId = ttFeedTokens.any { combined.contains(it) }
    val hasFeedSignal = hasStrongFeedId || hasLabelCluster

    val isExcluded = !hasStrongFeedId && (
      containsIdToken(combined, ttExcludedTokens) ||
        (joinedTexts.contains("edit profile") && !joinedTexts.contains("for you")) ||
        (joinedTexts.contains("send a message") && !joinedTexts.contains("share video"))
      )

    val inFeed = hasFeedSignal && !isExcluded && !isOverlay
    val sig = buildContentSignature(ShortFormPlatform.TIKTOK, texts)
    return DetectionSnapshot(
      platform = ShortFormPlatform.TIKTOK,
      isInShortFormFeed = inFeed,
      isTemporaryOverlay = isOverlay && hasFeedSignal,
      contentSignature = if (inFeed) sig else null,
      reason = when {
        isOverlay -> "TikTok comments/share overlay"
        isExcluded -> "TikTok inbox/profile/chat"
        inFeed -> "TikTok feed detected"
        else -> "TikTok general surface"
      },
    )
  }

  private val metricOrTimeRegex = Regex("^([0-9]+([.,][0-9]+)?[kmbt]?|[0-9]{1,2}:[0-9]{2}(:[0-9]{2})?)$")

  private fun buildContentSignature(
    platform: ShortFormPlatform,
    texts: List<String>,
  ): String? {
    // Only use structural author/audio/caption tokens hashed in-memory; never persist raw screen text
    val ignoredGeneric = setOf(
      "like", "dislike", "comment", "comments", "share", "remix", "follow", "following", "for you",
      "reels", "shorts", "subscribe", "subscribed", "home", "friends", "inbox", "shop",
      "profile", "create", "search", "more", "more options", "audio", "sound", "mute", "unmute",
      "pause", "play", "original audio", "original sound", "audio is muted", "tap to unmute",
      "sound on", "sound off", "double tap to like", "double tap to pause or play",
      "double tap to play or pause", "view insights", "boost reel", "bookmark", "save", "saved",
      "favorite", "add to favorites", "repost", "view comments", "like this video",
      "dislike this video", "add a comment", "see more", "camera", "live", "sponsored",
      "suggested for you", "skip",
    )
    val meaningful = texts
      .asSequence()
      .map { it.trim() }
      .filter { it.length in 2..100 }
      .filter { !it.all(Char::isDigit) }
      .filter { !metricOrTimeRegex.matches(it.lowercase()) }
      .filter { it.lowercase() !in ignoredGeneric }
      .distinct()
      .take(4)
      .toList()
    if (meaningful.isEmpty()) return null
    val raw = "${platform.id}:${meaningful.joinToString("|")}"
    return raw.hashCode().toString(16)
  }

  fun collectNodeSignals(root: AccessibilityNodeInfo?): Triple<List<String>, List<String>, Boolean> {
    if (root == null) return Triple(emptyList(), emptyList(), false)
    val viewIds = ArrayList<String>(64)
    val texts = ArrayList<String>(32)
    var hasScrollable = false
    var visitedNodes = 0

    fun traverse(node: AccessibilityNodeInfo, depth: Int) {
      if (depth > 18 || visitedNodes >= 240) return
      visitedNodes++
      val isVisible = node.isVisibleToUser
      node.viewIdResourceName?.let { id ->
        if (viewIds.size < 96) viewIds.add(id)
      }
      if (node.isScrollable) {
        hasScrollable = true
      } else {
        val cls = node.className?.toString()?.lowercase() ?: ""
        if (cls.contains("viewpager") || cls.contains("recyclerview")) {
          hasScrollable = true
        } else {
          val actions = node.actionList
          if (actions.any {
              it.id == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD ||
                it.id == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
            }
          ) {
            hasScrollable = true
          }
        }
      }
      if (isVisible) {
        val text = node.text?.toString()
        if (!text.isNullOrBlank() && texts.size < 32) {
          texts.add(text)
        }
        val desc = node.contentDescription?.toString()
        if (!desc.isNullOrBlank() && texts.size < 32) {
          texts.add(desc)
        }
      }
      val childCount = node.childCount.coerceAtMost(24)
      for (i in 0 until childCount) {
        val child = node.getChild(i) ?: continue
        try {
          traverse(child, depth + 1)
        } finally {
          @Suppress("DEPRECATION")
          child.recycle()
        }
      }
    }

    traverse(root, 0)
    return Triple(viewIds, texts, hasScrollable)
  }
}
