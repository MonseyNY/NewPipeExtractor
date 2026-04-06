package org.schabi.newpipe.extractor.services.yiddish24.extractors;

import org.jsoup.nodes.Element;
import org.schabi.newpipe.extractor.Image;
import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.localization.DateWrapper;
import org.schabi.newpipe.extractor.stream.StreamInfoItemExtractor;
import org.schabi.newpipe.extractor.stream.StreamType;

import java.util.List;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import static org.schabi.newpipe.extractor.services.yiddish24.extractors.Yiddish24ExtractorHelper.BASE_URL;
import static org.schabi.newpipe.extractor.services.yiddish24.extractors.Yiddish24ExtractorHelper.getImagesFromUrl;

/**
 * Extracts stream info from an HTML element representing a Yiddish24 post.
 * Handles two patterns:
 * 1. div.playing-panel[data-song-url] — audio posts with direct MP3 URLs
 * 2. Elements with data-post_id — fallback for other post types
 */
public class Yiddish24StreamInfoItemExtractor implements StreamInfoItemExtractor {

    private final Element element;
    private final String categoryId;

    public Yiddish24StreamInfoItemExtractor(final Element element) {
        this(element, null);
    }

    /**
     * @param element    the HTML element for this stream item
     * @param categoryId the subcategory/channel ID (e.g. "57"),
     *                   used to build resolvable URLs for the StreamExtractor
     */
    public Yiddish24StreamInfoItemExtractor(final Element element,
                                             final String categoryId) {
        this.element = element;
        this.categoryId = categoryId;
    }

    @Override
    public String getName() throws ParsingException {
        // Use the same title resolution as Yiddish24StreamExtractor.parsePlayingPanel
        // to ensure channel list titles match player titles.
        final String dataId = element.attr("data-id");
        final Element parent = element.parent();

        // First: check if parent has a short <p> that's the real episode title.
        // Some podcasts use h1 for the show name; the episode title is in <p>.
        // The <p> can be inside .content_block (cat 271) or a direct child of
        // the parent container (cat 112/260/184).
        if (parent != null) {
            final String pTitle = findEpisodeTitleFromP(parent);
            if (pTitle != null) {
                return trimTitle(pTitle);
            }
        }

        // 1. Try h1#song-title{id} in parent container (exact match)
        if (!dataId.isEmpty() && parent != null) {
            final Element h1 = parent.selectFirst("h1#song-title" + dataId);
            if (h1 != null && !h1.text().trim().isEmpty()) {
                return trimTitle(h1.text().trim());
            }
        }

        // 2. Try any h1 in post-bullet-title within parent
        if (parent != null) {
            final Element h1 = parent.selectFirst(".post-bullet-title h1");
            if (h1 != null && !h1.text().trim().isEmpty()) {
                return trimTitle(h1.text().trim());
            }
        }

        // 3. Try h1 with song-title prefix in previous sibling
        if (!dataId.isEmpty()) {
            final Element prevSibling = element.previousElementSibling();
            if (prevSibling != null) {
                final Element h1 = prevSibling.selectFirst("h1[id^=song-title]");
                if (h1 != null && !h1.text().trim().isEmpty()) {
                    return trimTitle(h1.text().trim());
                }
            }
        }

        // 4. Check data-song-title attribute
        final String songTitle = element.attr("data-song-title");
        if (!songTitle.isEmpty()) {
            return songTitle;
        }

        // 5. Look within the element for title elements
        final Element title = element.selectFirst(".post-title, .title, h3, h4, h1");
        if (title != null && !title.text().isEmpty()) {
            return trimTitle(title.text());
        }

        // 6. data-title / data-stream_title
        final String dataTitle = element.attr("data-title");
        if (!dataTitle.isEmpty()) {
            return dataTitle;
        }
        final String streamTitle = element.attr("data-stream_title");
        if (!streamTitle.isEmpty()) {
            return streamTitle;
        }

        // 7. Date from parent as fallback
        if (parent != null) {
            final Element dateEl = parent.selectFirst("span.date");
            if (dateEl != null && !dateEl.text().trim().isEmpty()) {
                return dateEl.text().trim();
            }
        }

        if (!dataId.isEmpty()) {
            return "Post " + dataId;
        }
        return "Yiddish24 Post";
    }

    /**
     * Look for episode-specific title in {@code <p>} tags within the parent container.
     * Checks both {@code .content_block p} (cat 271 style) and direct {@code <p>}
     * children of the parent (cat 112/260/184 style).
     *
     * @return combined title text, or null if no suitable {@code <p>} found
     */
    private static String findEpisodeTitleFromP(final Element parent) {
        // 1. Check content_block (cat 271 style)
        final Element contentBlock = parent.selectFirst(".content_block");
        if (contentBlock != null) {
            final Element descP = contentBlock.selectFirst("p:not(.photo-credit)");
            if (descP != null && !descP.text().trim().isEmpty()) {
                final String descText = descP.text().trim();
                if (descText.length() < 150
                        && !descText.startsWith("\u25B6")) {
                    return descText;
                }
            }
        }

        // 2. Check direct <p> children of parent (cat 112/260/184 style)
        final StringBuilder pText = new StringBuilder();
        for (final Element child : parent.children()) {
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

    private static String trimTitle(final String text) {
        if (text.length() > 120) {
            return text.substring(0, 120) + "...";
        }
        return text;
    }

    @Override
    public String getUrl() throws ParsingException {
        // Build a resolvable /track/{catId}/{postId} URL so that
        // StreamExtractor can fetch full metadata (thumbnail, title, date)
        // via AJAX POST. This replaces returning raw CDN URLs which gave
        // StreamExtractor no context for metadata extraction.
        final String dataId = element.attr("data-id");
        if (categoryId != null && !categoryId.isEmpty()
                && !dataId.isEmpty()) {
            return BASE_URL + "/track/" + categoryId + "/" + dataId;
        }

        // Fallback: build URL from post_id or data-id
        if (!dataId.isEmpty()) {
            return BASE_URL + "/track/0/" + dataId;
        }
        final String postId = element.attr("data-post_id");
        if (!postId.isEmpty()) {
            return BASE_URL + "/track/0/" + postId;
        }

        // Last resort: CDN URL directly (video or audio)
        final String videoUrl = findVideoUrl();
        if (videoUrl != null && !videoUrl.isEmpty()) {
            return videoUrl;
        }
        final String songUrl = element.attr("data-song-url");
        if (!songUrl.isEmpty()) {
            return songUrl;
        }

        // Look for a link inside
        final Element link = element.selectFirst("a[href]");
        if (link != null) {
            final String href = link.attr("href");
            if (href.startsWith("http")) {
                return href;
            }
            return BASE_URL + href;
        }

        throw new ParsingException("Could not extract URL from element");
    }

    /**
     * Check if there's a video URL in the parent container or previous sibling.
     * Video posts have: img[data-type=video][data-link].
     */
    private String findVideoUrl() {
        final Element videoImg = findVideoImgElement();
        if (videoImg != null) {
            final String dataLink = videoImg.attr("data-link");
            if (!dataLink.isEmpty()) {
                return dataLink;
            }
        }
        return null;
    }

    /**
     * Find the video thumbnail URL. The img[data-type=video] element has
     * the thumbnail in its src attribute, or we derive it from data-link.
     */
    private String findVideoThumbnail() {
        final Element videoImg = findVideoImgElement();
        if (videoImg != null) {
            // First try the src attribute (direct thumbnail URL)
            final String src = videoImg.attr("src");
            if (!src.isEmpty() && src.contains("yiddish24")) {
                return src;
            }
            // Fallback: derive from data-link (.mp4 -> .jpg)
            final String dataLink = videoImg.attr("data-link");
            if (!dataLink.isEmpty()) {
                return dataLink.replace(".mp4", ".jpg");
            }
        }
        return null;
    }

    /**
     * Find the video img element in parent container or previous sibling.
     */
    private Element findVideoImgElement() {
        // Check parent container first
        final Element parent = element.parent();
        if (parent != null) {
            final Element videoImg = parent.selectFirst(
                    "img[data-type=video][data-link]");
            if (videoImg != null) {
                return videoImg;
            }
        }
        // Fallback: previous sibling
        final Element prevSibling = element.previousElementSibling();
        if (prevSibling != null) {
            final Element videoImg = prevSibling.selectFirst(
                    "img[data-type=video][data-link]");
            if (videoImg != null) {
                return videoImg;
            }
        }
        return null;
    }

    @Nonnull
    @Override
    public List<Image> getThumbnails() throws ParsingException {
        // 1. For video posts: use the video thumbnail from src or derive from data-link
        final String videoThumb = findVideoThumbnail();
        if (videoThumb != null && !videoThumb.isEmpty()) {
            return getImagesFromUrl(videoThumb);
        }

        // 2. Check parent container for news image
        final Element parent = element.parent();
        if (parent != null) {
            final Element newsImg = parent.selectFirst(
                    ".content_block img:not([data-type=video])");
            if (newsImg != null) {
                final String src = newsImg.attr("src");
                if (!src.isEmpty() && src.contains("yiddish24")) {
                    return getImagesFromUrl(src);
                }
            }
        }

        // 3. Check previous sibling for news image
        final Element prevSibling = element.previousElementSibling();
        if (prevSibling != null) {
            final Element newsImg = prevSibling.selectFirst(
                    "img:not([data-type=video])");
            if (newsImg != null) {
                final String src = newsImg.attr("src");
                if (!src.isEmpty() && src.contains("yiddish24")) {
                    return getImagesFromUrl(src);
                }
            }
        }

        // 4. Try data-image attribute (skip generic placeholder)
        final String dataImage = element.attr("data-image");
        if (!dataImage.isEmpty()
                && !dataImage.contains("how-built-img")) {
            return getImagesFromUrl(dataImage);
        }

        // 5. Try data-thumb
        final String dataThumb = element.attr("data-thumb");
        if (!dataThumb.isEmpty()) {
            return getImagesFromUrl(dataThumb);
        }

        // 6. Use podcast logo from nav menu if we have a categoryId
        if (categoryId != null && !categoryId.isEmpty()) {
            final String[] podcastInfo =
                    Yiddish24ExtractorHelper.getPodcastInfo(categoryId);
            if (!podcastInfo[1].isEmpty()) {
                return getImagesFromUrl(podcastInfo[1]);
            }
        }

        // 7. Try to find an image within the element itself
        final Element img = element.selectFirst("img");
        if (img != null) {
            final String src = img.attr("src");
            if (!src.isEmpty()) {
                return getImagesFromUrl(src);
            }
        }

        return List.of();
    }

    @Override
    public StreamType getStreamType() throws ParsingException {
        // Check if previous sibling has a video element
        final String videoUrl = findVideoUrl();
        if (videoUrl != null && !videoUrl.isEmpty()) {
            return StreamType.VIDEO_STREAM;
        }
        final String songUrl = element.attr("data-song-url");
        if (!songUrl.isEmpty()) {
            if (songUrl.toLowerCase().endsWith(".mp4")) {
                return StreamType.VIDEO_STREAM;
            }
            return StreamType.AUDIO_STREAM;
        }
        final String dataType = element.attr("data-type");
        if ("video".equals(dataType)) {
            return StreamType.VIDEO_STREAM;
        }
        return StreamType.AUDIO_STREAM;
    }

    @Override
    public boolean isAd() {
        return false;
    }

    @Override
    public long getDuration() throws ParsingException {
        // Duration is inside .song-duration > i (e.g. "0:33" or "1:23:45")
        final Element dur = element.selectFirst(".song-duration i");
        if (dur != null) {
            return parseDuration(dur.text().trim());
        }
        return -1;
    }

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

    @Override
    public long getViewCount() throws ParsingException {
        return -1;
    }

    @Override
    public String getUploaderName() throws ParsingException {
        final Element uploader = element.selectFirst(
                ".author, .uploader, .subtitle, .songSubTitle");
        if (uploader != null && !uploader.text().trim().isEmpty()) {
            return uploader.text().trim();
        }
        // Use podcast name from nav if we have a categoryId
        if (categoryId != null && !categoryId.isEmpty()) {
            final String[] podcastInfo =
                    Yiddish24ExtractorHelper.getPodcastInfo(categoryId);
            if (!podcastInfo[0].isEmpty()
                    && !"Yiddish24".equals(podcastInfo[0])) {
                return podcastInfo[0];
            }
        }
        return "Yiddish24";
    }

    @Override
    public String getUploaderUrl() throws ParsingException {
        if (categoryId != null && !categoryId.isEmpty()) {
            return BASE_URL + "/cat/" + categoryId + "/";
        }
        return BASE_URL;
    }

    @Nonnull
    @Override
    public List<Image> getUploaderAvatars() throws ParsingException {
        if (categoryId != null && !categoryId.isEmpty()) {
            final String[] podcastInfo =
                    Yiddish24ExtractorHelper.getPodcastInfo(categoryId);
            if (!podcastInfo[1].isEmpty()) {
                return getImagesFromUrl(podcastInfo[1]);
            }
        }
        return List.of();
    }

    @Override
    public boolean isUploaderVerified() throws ParsingException {
        return false;
    }

    @Nullable
    @Override
    public String getTextualUploadDate() throws ParsingException {
        // Check element itself
        final Element date = element.selectFirst(".date, .post-date, time");
        if (date != null) {
            return extractDateText(date);
        }
        // Check parent container (date is in .post-bullet-title within parent)
        final Element parent = element.parent();
        if (parent != null) {
            final Element parentDate = parent.selectFirst(
                    ".post-bullet-title span.date, span.date, .post-date, time");
            if (parentDate != null) {
                return extractDateText(parentDate);
            }
        }
        // Date is often in previous sibling (bulletin-news-des-row)
        final Element prevSibling = element.previousElementSibling();
        if (prevSibling != null) {
            final Element sibDate = prevSibling.selectFirst(
                    "span.date, .post-date, time");
            if (sibDate != null) {
                return extractDateText(sibDate);
            }
        }
        return null;
    }

    private static String extractDateText(final Element date) {
        final String datetime = date.attr("datetime");
        if (!datetime.isEmpty()) {
            return datetime;
        }
        return date.text();
    }

    @Nullable
    @Override
    public DateWrapper getUploadDate() throws ParsingException {
        return null;
    }
}
