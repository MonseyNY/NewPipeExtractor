package org.schabi.newpipe.extractor.services.yiddish24.linkHandler;

import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.linkhandler.LinkHandlerFactory;
import org.schabi.newpipe.extractor.services.yiddish24.extractors.Yiddish24ExtractorHelper;

import static org.schabi.newpipe.extractor.services.yiddish24.extractors.Yiddish24ExtractorHelper.BASE_URL;

/**
 * Handles URLs for individual Yiddish24 posts (audio/video items).
 * Since Yiddish24 loads content via AJAX with post IDs, the ID is the post_id
 * and the URL is constructed from the base URL + post ID.
 */
public final class Yiddish24StreamLinkHandlerFactory extends LinkHandlerFactory {

    private static final Yiddish24StreamLinkHandlerFactory INSTANCE
            = new Yiddish24StreamLinkHandlerFactory();

    private Yiddish24StreamLinkHandlerFactory() {
    }

    public static Yiddish24StreamLinkHandlerFactory getInstance() {
        return INSTANCE;
    }

    @Override
    public String getId(final String url) throws ParsingException,
            UnsupportedOperationException {
        final String lowerUrl = url.toLowerCase();

        // Direct CDN media URLs — use full URL as ID to preserve it
        if (lowerUrl.contains("cloudfront.yiddish24.com")
                || lowerUrl.contains("videos.yiddish24.com")
                || lowerUrl.contains("cdn.yiddish24.com")) {
            return url;
        }

        // Live stream URLs
        if (lowerUrl.contains("music.y24.app")
                || lowerUrl.contains("music2.y24.app")) {
            final String path = url.replaceAll(
                    "https?://music2?\\.y24\\.app/?", "");
            if (!path.isEmpty()) {
                return "stream-" + path.split("[/?]")[0];
            }
        }

        // /track/{catId}/{postId} URLs — use as-is for stable IDs
        if (lowerUrl.contains("/track/")) {
            return url;
        }

        // Page URLs with slug patterns (e.g. /news/bulletin/12345)
        return url;
    }

    @Override
    public String getUrl(final String id) throws ParsingException,
            UnsupportedOperationException {
        if (id.startsWith("stream-")) {
            return Yiddish24ExtractorHelper.MUSIC_STREAM_URL
                    + "/" + id.replace("stream-", "");
        }
        // Full URLs (CDN or page) are returned as-is
        if (id.startsWith("http")) {
            return id;
        }
        // Numeric post ID — construct a page URL
        if (id.matches("\\d+")) {
            return BASE_URL + "/ajax/page.php?id=" + id;
        }
        return id;
    }

    @Override
    public boolean onAcceptUrl(final String url) {
        final String lowerUrl = url.toLowerCase();
        // CDN media URLs
        if (lowerUrl.contains("cloudfront.yiddish24.com")
                || lowerUrl.contains("videos.yiddish24.com")
                || lowerUrl.contains("cdn.yiddish24.com")) {
            return true;
        }
        // Live music streams
        if (lowerUrl.matches("https?://music2?\\.y24\\.app/\\d+.*")) {
            return true;
        }
        // Yiddish24 page URLs with content paths
        return lowerUrl.contains("yiddish24.com")
                && !lowerUrl.contains("/search")
                && !lowerUrl.contains("/maincategory/")
                && !lowerUrl.contains("/cat/");
    }
}
