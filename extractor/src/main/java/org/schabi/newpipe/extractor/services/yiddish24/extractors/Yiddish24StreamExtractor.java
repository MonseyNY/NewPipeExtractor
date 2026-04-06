package org.schabi.newpipe.extractor.services.yiddish24.extractors;

import static org.schabi.newpipe.extractor.services.yiddish24.extractors.Yiddish24ExtractorHelper.BASE_URL;
import static org.schabi.newpipe.extractor.services.yiddish24.extractors.Yiddish24ExtractorHelper.getImagesFromUrl;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.schabi.newpipe.extractor.Image;
import org.schabi.newpipe.extractor.NewPipe;
import org.schabi.newpipe.extractor.MediaFormat;
import org.schabi.newpipe.extractor.StreamingService;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.linkhandler.LinkHandler;
import org.schabi.newpipe.extractor.stream.AudioStream;
import org.schabi.newpipe.extractor.stream.Description;
import org.schabi.newpipe.extractor.stream.StreamExtractor;
import org.schabi.newpipe.extractor.stream.StreamType;
import org.schabi.newpipe.extractor.stream.VideoStream;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Extracts stream data from Yiddish24 posts.
 *
 * Yiddish24 content items can be audio (MP3 from cloudfront CDN) or
 * video (MP4 from videos CDN). The HTML loaded via AJAX contains
 * data attributes with media URLs.
 *
 * For live music streams from music.y24.app, the stream type is AUDIO_LIVE_STREAM.
 */
public class Yiddish24StreamExtractor extends StreamExtractor {

    private Document document;
    private String streamName;
    private String streamUrl;
    private String thumbnailUrl;
    private String uploaderName;
    private String uploaderUrl;
    private String uploaderAvatarUrl;
    private String descriptionText;
    private String category;
    private String yiddishDate;
    private long durationSeconds = -1;
    private boolean isVideo;
    private boolean isLiveStream;
    /** For video posts that also have an audio URL (data-song-url) */
    private String audioUrl;

    public Yiddish24StreamExtractor(final StreamingService service,
                                     final LinkHandler linkHandler) {
        super(service, linkHandler);
    }

    @Override
    public void onFetchPage(@Nonnull final Downloader downloader)
            throws IOException, ExtractionException {
        final String url = getLinkHandler().getUrl();
        final String lowerUrl = url.toLowerCase();

        // Direct CDN media URL (MP3/MP4) — no fetch needed
        if (lowerUrl.contains("cloudfront.yiddish24.com")
                || lowerUrl.contains("videos.yiddish24.com")
                || lowerUrl.contains("cdn.yiddish24.com")) {
            parseDirectMediaUrl(url);
            document = Jsoup.parse("");
            return;
        }

        // Live music stream URL (music.y24.app or music2.y24.app)
        if (lowerUrl.contains("music.y24.app")
                || lowerUrl.contains("music2.y24.app")) {
            document = Jsoup.parse("");
            parseLiveStreamFromUrl(url);
            return;
        }

        // Live stream by ID
        final String id = getLinkHandler().getId();
        if (id.startsWith("stream-")) {
            document = Jsoup.parse("");
            parseLiveStream(id);
            return;
        }

        // /track/{catId}/{postId} URLs from StreamInfoItemExtractor
        if (url.contains("/track/")) {
            final String[] trackParts = url.split("/track/")[1].split("/");
            if (trackParts.length >= 2) {
                final String catId = trackParts[0];
                final String postId = trackParts[1].replaceAll("[/?#].*", "");

                // Look up podcast info (name, logo) from nav
                if (!"0".equals(catId)) {
                    final String[] podcastInfo =
                            Yiddish24ExtractorHelper.getPodcastInfo(catId);
                    uploaderName = podcastInfo[0];
                    uploaderAvatarUrl = podcastInfo[1];
                    uploaderUrl = BASE_URL + "/cat/" + catId + "/";
                }

                try {
                    if (!"0".equals(catId)) {
                        document = Yiddish24ExtractorHelper
                                .fetchAjaxCategoryPosts(catId, postId);
                        parsePostById(postId);
                        return;
                    }
                } catch (final Exception e) {
                    // fall through to fallback pages
                }

                // catId=0 or AJAX failed: try popular/latestUpdates pages
                for (final String pageType
                        : new String[]{"popular", "latestUpdates"}) {
                    try {
                        document = fetchAjaxPage(pageType);
                        final Element panel = document.selectFirst(
                                ".bulletin-play-time[data-id=" + postId + "]");
                        if (panel != null) {
                            parsePlayingPanel(panel);
                            return;
                        }
                    } catch (final Exception e) {
                        // try next page type
                    }
                }
            }
        }

        // Page URL — try AJAX POST like the site's JS does
        final String[] ids = parseUrlIds(url);
        if (ids != null) {
            try {
                document = Yiddish24ExtractorHelper
                        .fetchAjaxCategoryPosts(ids[0], ids[1]);
                parsePost();
                return;
            } catch (final Exception e) {
                // AJAX failed, fall through to GET
            }
        }

        // Fallback: plain GET
        final String html = downloader.get(url).responseBody();
        document = Jsoup.parse(html);
        parsePost();
    }

    /**
     * Parse a yiddish24.com page URL into [dataId, postId].
     * Mirrors the Python bot's _parse_url_ids logic.
     * E.g. /news/bulletin/151313 -> ["57", "151313"]
     *      /interviews/184/151299 -> ["184", "151299"]
     */
    private static final Map<String, String> SLUG_TO_DATA_ID;
    static {
        SLUG_TO_DATA_ID = new LinkedHashMap<>();
        SLUG_TO_DATA_ID.put("bulletin", "57");
        SLUG_TO_DATA_ID.put("hakol-bakoil", "260");
        SLUG_TO_DATA_ID.put("algemeine-naies", "59");
        SLUG_TO_DATA_ID.put("idishe-naies", "58");
        SLUG_TO_DATA_ID.put("politishe-naies", "61");
        SLUG_TO_DATA_ID.put("biznes", "97");
        SLUG_TO_DATA_ID.put("naies-interviews", "12");
        SLUG_TO_DATA_ID.put("algemeine-interviews", "38");
        SLUG_TO_DATA_ID.put("interview", "12");
    }

    @Nullable
    private static String[] parseUrlIds(final String pageUrl) {
        final String path = pageUrl.replaceAll("https?://[^/]+", "")
                .replaceAll("[/?#]$", "");
        final String[] parts = path.split("/");

        // Collect numeric segments
        final List<String> nums = new ArrayList<>();
        for (final String p : parts) {
            if (!p.isEmpty() && p.matches("\\d+")) {
                nums.add(p);
            }
        }

        if (nums.size() >= 2) {
            // e.g. /interviews/184/151299
            return new String[]{
                    nums.get(nums.size() - 2),
                    nums.get(nums.size() - 1)};
        } else if (nums.size() == 1) {
            // e.g. /news/bulletin/151313
            final String lowerUrl = pageUrl.toLowerCase();
            for (final Map.Entry<String, String> entry
                    : SLUG_TO_DATA_ID.entrySet()) {
                if (lowerUrl.contains(entry.getKey())) {
                    return new String[]{
                            entry.getValue(), nums.get(0)};
                }
            }
            return new String[]{"57", nums.get(0)};
        }
        return null;
    }

    /**
     * Fetch a page type (popular, latestUpdates) via AJAX POST.
     */
    @Nonnull
    private Document fetchAjaxPage(final String pageType) throws ParsingException {
        try {
            final String body = "page=" + pageType;
            final Map<String, List<String>> headers = new HashMap<>();
            headers.put("X-Requested-With",
                    java.util.Collections.singletonList("XMLHttpRequest"));
            headers.put("Content-Type",
                    java.util.Collections.singletonList(
                            "application/x-www-form-urlencoded"));
            headers.put("Referer",
                    java.util.Collections.singletonList(BASE_URL + "/"));
            final String html = NewPipe.getDownloader()
                    .post(Yiddish24ExtractorHelper.AJAX_URL, headers,
                            body.getBytes(java.nio.charset.StandardCharsets.UTF_8))
                    .responseBody();
            return Jsoup.parse(html);
        } catch (final Exception e) {
            throw new ParsingException(
                    "Could not fetch AJAX page: " + pageType, e);
        }
    }

    private void parseDirectMediaUrl(final String url) {
        streamUrl = url;
        isVideo = url.toLowerCase().endsWith(".mp4");
        isLiveStream = false;

        // Extract a readable name from the filename
        final String fileName = url.substring(url.lastIndexOf('/') + 1);
        final String nameWithoutExt = fileName.contains(".")
                ? fileName.substring(0, fileName.lastIndexOf('.')) : fileName;
        streamName = nameWithoutExt;

        // For video, thumbnail is same URL with .jpg extension
        if (isVideo) {
            thumbnailUrl = url.replace(".mp4", ".jpg");
        } else {
            thumbnailUrl = "";
        }
        uploaderName = "Yiddish24";
        category = "";
    }

    /**
     * Parse a live stream from its direct URL (e.g. https://music.y24.app/1).
     * Looks up the stream title and thumbnail from the main page's stream elements.
     */
    private void parseLiveStreamFromUrl(final String url) throws ParsingException {
        isLiveStream = true;
        isVideo = false;
        streamUrl = url;
        uploaderName = "Yiddish24";
        category = "Music";

        // Try to find matching stream element on the main page
        try {
            final Document mainPage = Yiddish24ExtractorHelper.getMainPage();
            // Stream elements have data-song-url matching the stream URL
            final Element streamEl = mainPage.selectFirst(
                    ".playing-panel[data-song-url=\"" + url + "\"]");
            if (streamEl != null) {
                final String title = streamEl.attr("data-stream_title");
                if (!title.isEmpty()) {
                    streamName = title;
                }
                final String thumb = streamEl.attr("data-thumb");
                if (!thumb.isEmpty()) {
                    thumbnailUrl = thumb;
                }
            }
        } catch (final Exception e) {
            // Main page lookup is optional
        }

        // Fallback title
        if (streamName == null || streamName.isEmpty()) {
            streamName = "Yiddish24 Live Music";
        }
        if (thumbnailUrl == null) {
            thumbnailUrl = "";
        }

        // Try now-playing info for current track details
        try {
            final com.grack.nanojson.JsonObject nowPlaying =
                    Yiddish24ExtractorHelper.fetchNowPlaying();
            final String base64Key = java.util.Base64.getEncoder()
                    .encodeToString(url.getBytes());
            if (nowPlaying.has(base64Key)) {
                final com.grack.nanojson.JsonObject trackInfo =
                        nowPlaying.getObject(base64Key);
                final String artist = trackInfo.getString("artist", "");
                final String title = trackInfo.getString("title", "");
                if (!artist.isEmpty() || !title.isEmpty()) {
                    streamName = streamName + " - " + artist + " " + title;
                }
                final String artUrl = trackInfo.getString("art", "");
                if (!artUrl.isEmpty()) {
                    thumbnailUrl = artUrl;
                }
            }
        } catch (final Exception e) {
            // Now-playing info is optional
        }
    }

    private void parseLiveStream(final String id) throws ParsingException {
        isLiveStream = true;
        isVideo = false;
        final String streamId = id.replace("stream-", "");
        streamUrl = Yiddish24ExtractorHelper.MUSIC_STREAM_URL + "/" + streamId;
        streamName = "Yiddish24 Live Music - Stream " + streamId;
        thumbnailUrl = "";
        uploaderName = "Yiddish24";
        category = "Music";

        // Try to get now-playing info
        try {
            final com.grack.nanojson.JsonObject nowPlaying =
                    Yiddish24ExtractorHelper.fetchNowPlaying();
            final String base64Key = java.util.Base64.getEncoder()
                    .encodeToString(streamUrl.getBytes());
            if (nowPlaying.has(base64Key)) {
                final com.grack.nanojson.JsonObject trackInfo =
                        nowPlaying.getObject(base64Key);
                final String artist = trackInfo.getString("artist", "");
                final String title = trackInfo.getString("title", "");
                if (!artist.isEmpty() || !title.isEmpty()) {
                    streamName = artist + " - " + title;
                }
                final String artUrl = trackInfo.getString("art", "");
                if (!artUrl.isEmpty()) {
                    thumbnailUrl = artUrl;
                }
            }
        } catch (final Exception e) {
            // Now-playing info is optional
        }
    }

    /**
     * Find and parse a specific post by its data-id within the AJAX response.
     * Falls back to parsePost() if the specific post is not found.
     */
    private void parsePostById(final String postId) throws ParsingException {
        // Try to find the specific playing-panel by data-id
        final Element panel = document.selectFirst(
                ".bulletin-play-time[data-id=" + postId + "]");
        if (panel != null) {
            parsePlayingPanel(panel);
            return;
        }
        // Fallback: parse the first available post
        parsePost();
    }

    /**
     * Parse a single playing-panel element to extract all stream metadata.
     *
     * HTML structure (playing-panel is inside bulletin-news-col):
     * <pre>
     * div.bulletin-news-col (PARENT)
     *   div.post-bullet-wrap
     *     div.post-bullet-title
     *       h1#song-title{ID}       ← title
     *       span.date                ← Yiddish date
     *   div.cont_block
     *     div.content_block (images)
     *     p                          ← description
     *   div.playing-panel            ← THIS element
     * </pre>
     */
    private void parsePlayingPanel(final Element playingPanel)
            throws ParsingException {
        // Use the parent container (bulletin-news-col) to find all metadata
        final Element parentContainer = playingPanel.parent();

        // Check if this is a VIDEO post — video always takes priority over audio
        String videoUrl = null;
        String videoThumbFromSrc = null;
        if (parentContainer != null) {
            final Element videoImg = parentContainer.selectFirst(
                    "img[data-type=video][data-link]");
            if (videoImg != null) {
                videoUrl = videoImg.attr("data-link");
                // The src attribute contains the thumbnail image directly
                final String imgSrc = videoImg.attr("src");
                if (!imgSrc.isEmpty() && imgSrc.contains("yiddish24")) {
                    videoThumbFromSrc = imgSrc;
                }
            }
        }

        // Always capture the audio URL from data-song-url
        final String panelAudioUrl = playingPanel.attr("data-song-url");

        if (videoUrl != null && !videoUrl.isEmpty()) {
            streamUrl = videoUrl;
            isVideo = true;
            // Keep the audio URL for separate audio download
            if (!panelAudioUrl.isEmpty()
                    && !panelAudioUrl.toLowerCase().endsWith(".mp4")) {
                audioUrl = panelAudioUrl;
            }
            // Prefer src attribute thumbnail, fallback to .mp4 -> .jpg
            thumbnailUrl = videoThumbFromSrc != null
                    ? videoThumbFromSrc : videoUrl.replace(".mp4", ".jpg");
        } else {
            streamUrl = panelAudioUrl;
            isVideo = streamUrl.toLowerCase().endsWith(".mp4");

            // Thumbnail: news image from content_block in parent
            thumbnailUrl = "";
            if (parentContainer != null) {
                final Element newsImg = parentContainer.selectFirst(
                        ".content_block img:not([data-type=video])");
                if (newsImg != null) {
                    final String src = newsImg.attr("src");
                    if (!src.isEmpty()) {
                        thumbnailUrl = src;
                    }
                }
            }
        }

        // Fallback thumbnail to data-image (skip generic placeholder)
        if (thumbnailUrl == null || thumbnailUrl.isEmpty()) {
            final String dataImage = playingPanel.attr("data-image");
            if (!dataImage.isEmpty()
                    && !dataImage.contains("how-built-img")) {
                thumbnailUrl = dataImage;
            }
        }
        // Fallback thumbnail to podcast logo
        if (thumbnailUrl == null || thumbnailUrl.isEmpty()) {
            if (uploaderAvatarUrl != null && !uploaderAvatarUrl.isEmpty()) {
                thumbnailUrl = uploaderAvatarUrl;
            }
        }
        if (thumbnailUrl == null || thumbnailUrl.isEmpty()) {
            thumbnailUrl = extractThumbnail();
        }

        // Title from h1 in post-bullet-title within parent container
        streamName = "";
        final String postId = playingPanel.attr("data-id");
        if (parentContainer != null) {
            // Try exact match first
            if (!postId.isEmpty()) {
                final Element h1 = parentContainer.selectFirst(
                        "h1#song-title" + postId);
                if (h1 != null && !h1.text().trim().isEmpty()) {
                    streamName = h1.text().trim();
                }
            }
            // Try any h1 in post-bullet-title
            if (streamName.isEmpty()) {
                final Element h1 = parentContainer.selectFirst(
                        ".post-bullet-title h1");
                if (h1 != null && !h1.text().trim().isEmpty()) {
                    streamName = h1.text().trim();
                }
            }
        }
        if (streamName.isEmpty()) {
            // Last resort: try any h1 with song-title prefix in document
            if (!postId.isEmpty()) {
                final Element h1 = document.selectFirst(
                        "h1#song-title" + postId);
                if (h1 != null && !h1.text().trim().isEmpty()) {
                    streamName = h1.text().trim();
                }
            }
        }

        // Episode title / description from <p> tags in parent container.
        // Check both content_block (cat 271) and direct <p> children (cat 112/260/184).
        if (parentContainer != null) {
            final String pTitle = findEpisodeTitleFromP(parentContainer);
            if (pTitle != null) {
                descriptionText = streamName;
                streamName = pTitle;
            } else {
                // No short <p> title — look for longer description text
                final Element contentBlock = parentContainer.selectFirst(
                        ".content_block");
                if (contentBlock != null) {
                    final Element descP = contentBlock.selectFirst(
                            "p:not(.photo-credit)");
                    if (descP != null && !descP.text().trim().isEmpty()) {
                        descriptionText = descP.text().trim();
                    }
                }
            }
        }

        // Duration
        final Element dur = playingPanel.selectFirst(".song-duration i");
        if (dur != null) {
            durationSeconds = parseDuration(dur.text().trim());
        }

        // Yiddish date from post-bullet-title within parent
        if (parentContainer != null) {
            final Element dateEl = parentContainer.selectFirst(
                    ".post-bullet-title span.date");
            if (dateEl != null && !dateEl.text().trim().isEmpty()) {
                yiddishDate = dateEl.text().trim();
            }
        }

        // Only override uploader if not already set from /track/ lookup
        if (uploaderName == null || uploaderName.isEmpty()
                || "Yiddish24".equals(uploaderName)) {
            uploaderName = extractUploader();
        }
        category = extractCategory();
    }

    private void parsePost() throws ParsingException {
        // Primary: look for playing-panel elements with data-song-url
        final Element playingPanel = document.selectFirst(
                ".bulletin-play-time[data-song-url]");
        if (playingPanel != null) {
            // Use parent container (bulletin-news-col) for metadata
            final Element parentContainer = playingPanel.parent();

            // Check if this is a VIDEO post — video always takes priority
            String videoUrl = null;
            String videoThumbFromSrc = null;
            if (parentContainer != null) {
                final Element videoImg = parentContainer.selectFirst(
                        "img[data-type=video][data-link]");
                if (videoImg != null) {
                    videoUrl = videoImg.attr("data-link");
                    final String imgSrc = videoImg.attr("src");
                    if (!imgSrc.isEmpty() && imgSrc.contains("yiddish24")) {
                        videoThumbFromSrc = imgSrc;
                    }
                }
            }

            // Always capture audio URL from data-song-url
            final String panelAudioUrl = playingPanel.attr("data-song-url");

            if (videoUrl != null && !videoUrl.isEmpty()) {
                streamUrl = videoUrl;
                isVideo = true;
                if (!panelAudioUrl.isEmpty()
                        && !panelAudioUrl.toLowerCase().endsWith(".mp4")) {
                    audioUrl = panelAudioUrl;
                }
                thumbnailUrl = videoThumbFromSrc != null
                        ? videoThumbFromSrc
                        : videoUrl.replace(".mp4", ".jpg");
            } else {
                streamUrl = panelAudioUrl;
                isVideo = streamUrl.toLowerCase().endsWith(".mp4");

                // Thumbnail: news image from content_block in parent
                thumbnailUrl = "";
                if (parentContainer != null) {
                    final Element newsImg = parentContainer.selectFirst(
                            ".content_block img:not([data-type=video])");
                    if (newsImg != null) {
                        final String src = newsImg.attr("src");
                        if (!src.isEmpty()) {
                            thumbnailUrl = src;
                        }
                    }
                }
            }

            // Fallback thumbnail to data-image on the panel itself
            if (thumbnailUrl == null || thumbnailUrl.isEmpty()) {
                final String dataImage = playingPanel.attr("data-image");
                if (!dataImage.isEmpty()
                        && !dataImage.contains("how-built-img")) {
                    thumbnailUrl = dataImage;
                }
            }
            // Fallback thumbnail to podcast logo
            if (thumbnailUrl == null || thumbnailUrl.isEmpty()) {
                if (uploaderAvatarUrl != null && !uploaderAvatarUrl.isEmpty()) {
                    thumbnailUrl = uploaderAvatarUrl;
                }
            }
            // Fallback to page-level logo
            if (thumbnailUrl == null || thumbnailUrl.isEmpty()) {
                thumbnailUrl = extractThumbnail();
            }

            // Title from h1 in post-bullet-title within parent
            streamName = "";
            final String pId = playingPanel.attr("data-id");
            if (parentContainer != null) {
                if (!pId.isEmpty()) {
                    final Element h1 = parentContainer.selectFirst(
                            "h1#song-title" + pId);
                    if (h1 != null && !h1.text().trim().isEmpty()) {
                        streamName = h1.text().trim();
                    }
                }
                if (streamName.isEmpty()) {
                    final Element h1 = parentContainer.selectFirst(
                            ".post-bullet-title h1");
                    if (h1 != null && !h1.text().trim().isEmpty()) {
                        streamName = h1.text().trim();
                    }
                }
            }
            if (streamName.isEmpty()) {
                if (!pId.isEmpty()) {
                    final Element h1 = document.selectFirst(
                            "h1#song-title" + pId);
                    if (h1 != null && !h1.text().trim().isEmpty()) {
                        streamName = h1.text().trim();
                    }
                }
            }

            // Episode title / description from <p> tags
            if (parentContainer != null) {
                final String pTitle = findEpisodeTitleFromP(parentContainer);
                if (pTitle != null) {
                    descriptionText = streamName;
                    streamName = pTitle;
                } else {
                    final Element contentBlock = parentContainer.selectFirst(
                            ".content_block");
                    if (contentBlock != null) {
                        final Element descP = contentBlock.selectFirst(
                                "p:not(.photo-credit)");
                        if (descP != null && !descP.text().trim().isEmpty()) {
                            descriptionText = descP.text().trim();
                        }
                    }
                }
            }

            // Duration from .song-duration i
            final Element dur = playingPanel.selectFirst(".song-duration i");
            if (dur != null) {
                durationSeconds = parseDuration(dur.text().trim());
            }

            // Yiddish date from post-bullet-title in parent
            if (parentContainer != null) {
                final Element dateEl = parentContainer.selectFirst(
                        ".post-bullet-title span.date");
                if (dateEl != null && !dateEl.text().trim().isEmpty()) {
                    yiddishDate = dateEl.text().trim();
                }
            }

            // Only override uploader if not already set from /track/ lookup
            if (uploaderName == null || uploaderName.isEmpty()
                    || "Yiddish24".equals(uploaderName)) {
                uploaderName = extractUploader();
            }
            category = extractCategory();
            return;
        }

        // Try video element — img[data-type=video][data-link] for MP4
        final Element videoImg = document.selectFirst(
                "img[data-type=video][data-link]");
        if (videoImg != null) {
            isVideo = true;
            streamUrl = videoImg.attr("data-link");
            streamName = extractTitle();
            thumbnailUrl = streamUrl.replace(".mp4", ".jpg");
            uploaderName = extractUploader();
            category = extractCategory();
            return;
        }

        // Try generic playing-panel (without bulletin-play-time class)
        final Element genericPanel = document.selectFirst(
                ".playing-panel[data-song-url]");
        if (genericPanel != null) {
            streamUrl = genericPanel.attr("data-song-url");
            isVideo = streamUrl.toLowerCase().endsWith(".mp4");
            final String dataImage = genericPanel.attr("data-image");
            thumbnailUrl = !dataImage.isEmpty() ? dataImage : extractThumbnail();
            streamName = extractTitle();
            uploaderName = extractUploader();
            category = extractCategory();
            return;
        }

        // Check for audio content
        final Elements audioElements = document.select(
                "audio source, [data-type=audio]");
        if (!audioElements.isEmpty()) {
            isVideo = false;
            final Element audio = audioElements.first();
            streamUrl = audio.attr("src");
            if (streamUrl.isEmpty()) {
                streamUrl = audio.attr("data-link");
            }
            streamName = extractTitle();
            thumbnailUrl = extractThumbnail();
            uploaderName = extractUploader();
            category = extractCategory();
            return;
        }

        // Fallback: look for EnronPlayer queue data or any media link
        final Elements scripts = document.select("script");
        for (final Element script : scripts) {
            final String scriptText = script.data();
            if (scriptText.contains("songURL")) {
                final int urlStart = scriptText.indexOf("songURL");
                if (urlStart >= 0) {
                    final int valueStart =
                            scriptText.indexOf("\"", urlStart + 8) + 1;
                    final int valueEnd =
                            scriptText.indexOf("\"", valueStart);
                    if (valueStart > 0 && valueEnd > valueStart) {
                        streamUrl = scriptText.substring(
                                valueStart, valueEnd);
                        isVideo = streamUrl.endsWith(".mp4");
                    }
                }
            }
        }

        streamName = extractTitle();
        thumbnailUrl = extractThumbnail();
        uploaderName = extractUploader();
        category = extractCategory();

        if (streamUrl == null || streamUrl.isEmpty()) {
            throw new ParsingException(
                    "Could not find any media URL on page");
        }
    }

    /**
     * Look for episode-specific title in {@code <p>} tags within a container.
     * Checks both {@code .content_block p} and direct {@code <p>} children.
     */
    private static String findEpisodeTitleFromP(final Element container) {
        // 1. Check content_block (cat 271 style)
        final Element contentBlock = container.selectFirst(".content_block");
        if (contentBlock != null) {
            final Element descP = contentBlock.selectFirst(
                    "p:not(.photo-credit)");
            if (descP != null && !descP.text().trim().isEmpty()) {
                final String descText = descP.text().trim();
                if (descText.length() < 150
                        && !descText.startsWith("\u25B6")) {
                    return descText;
                }
            }
        }

        // 2. Check direct <p> children (cat 112/260/184 style)
        final StringBuilder pText = new StringBuilder();
        for (final Element child : container.children()) {
            if ("p".equals(child.tagName())
                    && !child.hasClass("photo-credit")
                    && !child.text().trim().isEmpty()) {
                if (pText.length() > 0) {
                    pText.append(" ");
                }
                pText.append(child.text().trim());
            }
        }
        if (pText.length() > 0 && pText.length() < 200
                && !pText.toString().startsWith("\u25B6")) {
            return pText.toString();
        }

        return null;
    }

    private String extractTitle() {
        // Prefer episode-specific title selectors over generic h1
        // (generic h1 can be the podcast/category name)
        final Element songTitle = document.selectFirst("h1[id^=song-title]");
        if (songTitle != null && !songTitle.text().trim().isEmpty()) {
            return songTitle.text().trim();
        }
        final Element bulletTitle = document.selectFirst(".post-bullet-title h1");
        if (bulletTitle != null && !bulletTitle.text().trim().isEmpty()) {
            return bulletTitle.text().trim();
        }
        // Check data-song-title on playing panels
        final Element panel = document.selectFirst(".playing-panel[data-song-title]");
        if (panel != null && !panel.attr("data-song-title").isEmpty()) {
            return panel.attr("data-song-title");
        }
        // Try post-title or title class
        final Element postTitle = document.selectFirst(".post-title, .title");
        if (postTitle != null && !postTitle.text().trim().isEmpty()) {
            return postTitle.text().trim();
        }
        // Fallback: page title (strip " - Yiddish24" suffix if present)
        String pageTitle = document.title();
        if (pageTitle.contains(" - ")) {
            pageTitle = pageTitle.substring(0, pageTitle.lastIndexOf(" - ")).trim();
        }
        return pageTitle.isEmpty() ? "Yiddish24 Post" : pageTitle;
    }

    private String extractThumbnail() {
        // Look for content_block images (news images)
        final Element contentImg = document.selectFirst(
                ".content_block img, .images_block img");
        if (contentImg != null) {
            final String src = contentImg.attr("src");
            if (!src.isEmpty() && src.contains("yiddish24")) {
                return src;
            }
        }
        // Look for post thumbnail image
        final Element img = document.selectFirst(".post-image img, .thumbnail img, "
                + ".featured-image img, img.post-thumb");
        if (img != null) {
            final String src = img.attr("src");
            if (!src.isEmpty()) {
                return src;
            }
        }
        // Try data-image from any playing-panel (podcast logo)
        final Element panel = document.selectFirst(
                ".bulletin-play-time[data-image]");
        if (panel != null) {
            final String dataImg = panel.attr("data-image");
            if (!dataImg.isEmpty()) {
                return dataImg;
            }
        }
        // For video posts, construct thumbnail URL from video URL
        if (streamUrl != null && streamUrl.endsWith(".mp4")) {
            return streamUrl.replace(".mp4", ".jpg");
        }
        return "";
    }

    private String extractUploader() {
        final Element uploader = document.selectFirst(".author, .uploader, .post-author");
        if (uploader != null) {
            return uploader.text();
        }
        return "Yiddish24";
    }

    private String extractCategory() {
        final Element cat = document.selectFirst(".category, .post-category, .cat-name");
        if (cat != null) {
            return cat.text();
        }
        return "";
    }

    @Nonnull
    @Override
    public String getName() throws ParsingException {
        return streamName != null ? streamName : "Yiddish24 Post";
    }

    @Nonnull
    @Override
    public String getUrl() throws ParsingException {
        return getLinkHandler().getUrl();
    }

    @Nonnull
    @Override
    public String getUploaderUrl() {
        return uploaderUrl != null ? uploaderUrl : BASE_URL;
    }

    @Nonnull
    @Override
    public String getUploaderName() {
        return uploaderName != null ? uploaderName : "Yiddish24";
    }

    @Nonnull
    @Override
    public List<Image> getThumbnails() {
        return getImagesFromUrl(thumbnailUrl);
    }

    @Nonnull
    @Override
    public List<Image> getUploaderAvatars() {
        return getImagesFromUrl(uploaderAvatarUrl);
    }

    @Nonnull
    @Override
    public Description getDescription() {
        // Use description extracted during parsing (from <p> in content_block)
        if (descriptionText != null && !descriptionText.isEmpty()) {
            return new Description(descriptionText, Description.PLAIN_TEXT);
        }
        // Fallback: search document for description elements
        final Element desc = document.selectFirst(
                ".content_block > p:not(.photo-credit)");
        if (desc != null && !desc.text().trim().isEmpty()) {
            return new Description(desc.text().trim(), Description.PLAIN_TEXT);
        }
        final Element descAlt = document.selectFirst(
                ".post-content, .description, .post-body");
        if (descAlt != null) {
            return new Description(descAlt.text(), Description.PLAIN_TEXT);
        }
        return Description.EMPTY_DESCRIPTION;
    }

    @Override
    public List<AudioStream> getAudioStreams() {
        // For video posts with a separate audio URL, offer audio download
        if (isVideo && audioUrl != null && !audioUrl.isEmpty()) {
            return Collections.singletonList(new AudioStream.Builder()
                    .setId("mp3")
                    .setContent(audioUrl, true)
                    .setMediaFormat(MediaFormat.MP3)
                    .setAverageBitrate(128)
                    .build());
        }
        if (isVideo || streamUrl == null || streamUrl.isEmpty()) {
            return Collections.emptyList();
        }

        if (isLiveStream) {
            return Collections.singletonList(new AudioStream.Builder()
                    .setId("live-stream")
                    .setContent(streamUrl, true)
                    .setMediaFormat(MediaFormat.MP3)
                    .setAverageBitrate(128)
                    .build());
        }

        return Collections.singletonList(new AudioStream.Builder()
                .setId("mp3")
                .setContent(streamUrl, true)
                .setMediaFormat(MediaFormat.MP3)
                .setAverageBitrate(128)
                .build());
    }

    @Override
    public List<VideoStream> getVideoStreams() {
        if (!isVideo || streamUrl == null || streamUrl.isEmpty()) {
            return Collections.emptyList();
        }
        return Collections.singletonList(new VideoStream.Builder()
                .setId("mp4")
                .setContent(streamUrl, true)
                .setMediaFormat(MediaFormat.MPEG_4)
                .setResolution("720p")
                .setIsVideoOnly(false)
                .build());
    }

    @Override
    public List<VideoStream> getVideoOnlyStreams() {
        return Collections.emptyList();
    }

    @Override
    public StreamType getStreamType() {
        if (isLiveStream) {
            return StreamType.AUDIO_LIVE_STREAM;
        }
        return isVideo ? StreamType.VIDEO_STREAM : StreamType.AUDIO_STREAM;
    }

    @Nonnull
    @Override
    public String getCategory() {
        return category != null ? category : "";
    }

    @Override
    public long getLength() {
        return durationSeconds;
    }

    @Nullable
    @Override
    public String getTextualUploadDate() {
        // Return the Yiddish date if we extracted it during parsing
        if (yiddishDate != null && !yiddishDate.isEmpty()) {
            return yiddishDate;
        }
        // Fallback: look in document
        final Element dateEl = document.selectFirst(
                ".post-bullet-title span.date, span.date");
        if (dateEl != null && !dateEl.text().trim().isEmpty()) {
            return dateEl.text().trim();
        }
        final Element date = document.selectFirst(".post-date, time");
        if (date != null) {
            final String datetime = date.attr("datetime");
            if (!datetime.isEmpty()) {
                return datetime;
            }
            return date.text();
        }
        return null;
    }

    /**
     * Parse duration string like "0:33", "5:45", "1:23:45" into seconds.
     */
    private static long parseDuration(final String text) {
        if (text == null || text.isEmpty()) {
            return -1;
        }
        final String[] parts = text.split(":");
        try {
            if (parts.length == 2) {
                return Long.parseLong(parts[0]) * 60
                        + Long.parseLong(parts[1]);
            } else if (parts.length == 3) {
                return Long.parseLong(parts[0]) * 3600
                        + Long.parseLong(parts[1]) * 60
                        + Long.parseLong(parts[2]);
            }
        } catch (final NumberFormatException e) {
            return -1;
        }
        return -1;
    }
}
