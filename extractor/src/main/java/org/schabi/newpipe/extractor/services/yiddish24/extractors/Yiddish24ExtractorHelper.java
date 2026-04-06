package org.schabi.newpipe.extractor.services.yiddish24.extractors;

import com.grack.nanojson.JsonObject;
import com.grack.nanojson.JsonParser;
import com.grack.nanojson.JsonParserException;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.schabi.newpipe.extractor.Image;
import org.schabi.newpipe.extractor.NewPipe;
import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nonnull;

import static org.schabi.newpipe.extractor.Image.HEIGHT_UNKNOWN;
import static org.schabi.newpipe.extractor.Image.WIDTH_UNKNOWN;

public final class Yiddish24ExtractorHelper {

    public static final String BASE_URL = "https://www.yiddish24.com";
    public static final String AUDIO_CDN_URL = "https://cloudfront.yiddish24.com";
    public static final String VIDEO_CDN_URL = "https://videos.yiddish24.com";
    public static final String MUSIC_STREAM_URL = "https://music.y24.app";
    public static final String MUSIC_STREAM_URL_2 = "https://music2.y24.app";
    public static final String NOW_PLAYING_URL = MUSIC_STREAM_URL + "/playing.v2.txt";

    private Yiddish24ExtractorHelper() {
    }

    /**
     * Fetch category posts via AJAX POST, matching the site's JS behavior.
     * POST to /ajax/page.php with form data:
     *   page=category&amp;dataID={dataId}&amp;catType=sub&amp;postID={postId}
     *
     * @param dataId  the subcategory/channel ID (e.g. "57" for bulletin)
     * @param postId  specific post ID, or null for all posts in category
     * @return parsed HTML document from the AJAX response
     */
    @Nonnull
    public static Document fetchAjaxCategoryPosts(final String dataId,
                                                   final String postId)
            throws ParsingException {
        try {
            String body = "page=category&dataID=" + dataId
                    + "&catType=sub";
            if (postId != null && !postId.isEmpty()) {
                body += "&postID=" + postId;
            }

            final Map<String, List<String>> headers = new HashMap<>();
            headers.put("X-Requested-With",
                    Collections.singletonList("XMLHttpRequest"));
            headers.put("Content-Type",
                    Collections.singletonList(
                            "application/x-www-form-urlencoded"));
            headers.put("Referer",
                    Collections.singletonList(BASE_URL + "/"));

            final String html = NewPipe.getDownloader()
                    .post(AJAX_URL, headers,
                            body.getBytes(StandardCharsets.UTF_8))
                    .responseBody();
            return Jsoup.parse(html);
        } catch (final IOException | ReCaptchaException e) {
            throw new ParsingException(
                    "Could not fetch AJAX category posts: " + dataId, e);
        }
    }

    public static final String AJAX_URL =
            BASE_URL + "/ajax/page.php";
    public static final String PAGINATION_URL =
            BASE_URL + "/ajax/cat_pagination.php";

    /**
     * Fetch paginated category posts via the cat_pagination.php endpoint.
     * Returns a JSON object with keys: result (HTML), next_page, prev_page, curr_page.
     *
     * @param dataId     the subcategory/channel ID (e.g. "57" for bulletin)
     * @param pageNo     1-indexed page number
     * @param totalPages total pages from initial page load (hidden input #totalPages)
     * @param pageLimit  items per page (default 10, can be higher)
     * @return parsed JSON response
     */
    @Nonnull
    public static JsonObject fetchPaginatedPosts(final String dataId,
                                                  final int pageNo,
                                                  final String totalPages,
                                                  final int pageLimit)
            throws ParsingException {
        try {
            final String body = "page_no=" + pageNo
                    + "&data_id=" + dataId
                    + "&total_pages=" + totalPages
                    + "&page_limit=" + pageLimit;

            final Map<String, List<String>> headers = new HashMap<>();
            headers.put("X-Requested-With",
                    Collections.singletonList("XMLHttpRequest"));
            headers.put("Content-Type",
                    Collections.singletonList(
                            "application/x-www-form-urlencoded"));
            headers.put("Referer",
                    Collections.singletonList(BASE_URL + "/"));

            final String json = NewPipe.getDownloader()
                    .post(PAGINATION_URL, headers,
                            body.getBytes(StandardCharsets.UTF_8))
                    .responseBody();
            return JsonParser.object().from(json);
        } catch (final IOException | ReCaptchaException
                       | JsonParserException e) {
            throw new ParsingException(
                    "Could not fetch paginated posts page " + pageNo
                            + " for category " + dataId, e);
        }
    }

    /**
     * Fetch the main page and parse it as a Document.
     */
    @Nonnull
    public static Document fetchPage(final String url) throws ParsingException {
        try {
            final String html = NewPipe.getDownloader().get(url).responseBody();
            return Jsoup.parse(html);
        } catch (final IOException | ReCaptchaException e) {
            throw new ParsingException("Could not fetch page: " + url, e);
        }
    }

    /**
     * Fetch the now-playing JSON for live music streams.
     */
    @Nonnull
    public static JsonObject fetchNowPlaying() throws ParsingException {
        try {
            final String json = NewPipe.getDownloader().get(NOW_PLAYING_URL).responseBody();
            return JsonParser.object().from(json);
        } catch (final IOException | ReCaptchaException | JsonParserException e) {
            throw new ParsingException("Could not fetch now-playing info", e);
        }
    }

    /**
     * Decode a base64-encoded stream URL from an HTML data-stream attribute.
     */
    @Nonnull
    public static String decodeStreamUrl(final String base64Url) {
        return new String(Base64.getDecoder().decode(base64Url));
    }

    /**
     * Build image list from a single thumbnail URL.
     */
    @Nonnull
    public static List<Image> getImagesFromUrl(final String imageUrl) {
        if (imageUrl == null || imageUrl.isEmpty()) {
            return List.of();
        }
        return List.of(new Image(imageUrl, HEIGHT_UNKNOWN, WIDTH_UNKNOWN,
                Image.ResolutionLevel.UNKNOWN));
    }

    // Cached main page document for nav lookups
    private static Document cachedMainPage;

    /**
     * Get the main page document, caching it for reuse.
     */
    @Nonnull
    public static synchronized Document getMainPage() throws ParsingException {
        if (cachedMainPage == null) {
            cachedMainPage = fetchPage(BASE_URL);
        }
        return cachedMainPage;
    }

    /**
     * Look up podcast info (name, logo URL) by subcategory ID from the nav menu.
     * Returns a String array: [name, logoUrl].
     */
    @Nonnull
    public static String[] getPodcastInfo(final String catId) {
        try {
            final Document mainPage = getMainPage();
            final Element link = mainPage.selectFirst(
                    "a.item_inner.request-page[data-id=" + catId + "]");
            if (link != null) {
                String name = "";
                String logoUrl = "";
                final Element subtitle = link.selectFirst(".item_subtitle");
                if (subtitle != null && !subtitle.text().trim().isEmpty()) {
                    name = subtitle.text().trim();
                }
                final Element img = link.selectFirst("img.item_img");
                if (img != null) {
                    final String src = img.attr("src");
                    if (!src.isEmpty()) {
                        logoUrl = src;
                    }
                }
                return new String[]{name, logoUrl};
            }
        } catch (final Exception e) {
            // Ignore - will return defaults
        }
        return new String[]{"Yiddish24", ""};
    }

    /**
     * Check if a URL belongs to yiddish24.com.
     */
    public static boolean isYiddish24Url(final String url) {
        return url.toLowerCase().contains("yiddish24.com")
                || url.toLowerCase().contains("y24.app");
    }

    /**
     * Extract the post ID from a Yiddish24 content URL.
     * Pattern: {timestamp}-{post_id}.mp3/mp4
     */
    @Nonnull
    public static String extractPostIdFromMediaUrl(final String mediaUrl) throws ParsingException {
        // Pattern: .../{timestamp}-{post_id}.ext
        final String fileName = mediaUrl.substring(mediaUrl.lastIndexOf('/') + 1);
        final String withoutExt = fileName.substring(0, fileName.lastIndexOf('.'));
        final int dashIndex = withoutExt.indexOf('-');
        if (dashIndex < 0) {
            throw new ParsingException("Could not extract post ID from: " + mediaUrl);
        }
        return withoutExt.substring(dashIndex + 1);
    }

    /**
     * Extract a data attribute from an element, returning empty string if not found.
     */
    @Nonnull
    public static String getDataAttr(@Nonnull final Element element, final String attr) {
        final String value = element.attr(attr);
        return value != null ? value : "";
    }
}
