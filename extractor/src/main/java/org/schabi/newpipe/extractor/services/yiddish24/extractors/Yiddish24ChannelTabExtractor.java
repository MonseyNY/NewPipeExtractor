package org.schabi.newpipe.extractor.services.yiddish24.extractors;

import com.grack.nanojson.JsonObject;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.schabi.newpipe.extractor.InfoItem;
import org.schabi.newpipe.extractor.MultiInfoItemsCollector;
import org.schabi.newpipe.extractor.Page;
import org.schabi.newpipe.extractor.StreamingService;
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabExtractor;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler;

import javax.annotation.Nonnull;
import java.io.IOException;

/**
 * Extracts items from a Yiddish24 channel tab (audio/video).
 * Uses AJAX POST for initial load, then cat_pagination.php for subsequent pages.
 * Loads 50 items per page to reduce number of requests.
 */
public class Yiddish24ChannelTabExtractor extends ChannelTabExtractor {

    private static final int PAGE_LIMIT = 50;
    private Document document;

    public Yiddish24ChannelTabExtractor(final StreamingService service,
                                         final ListLinkHandler linkHandler) {
        super(service, linkHandler);
    }

    @Override
    public void onFetchPage(@Nonnull final Downloader downloader)
            throws IOException, ExtractionException {
        if (document == null) {
            document = Yiddish24ExtractorHelper.fetchPage(getLinkHandler().getUrl());
        }
    }

    @Nonnull
    @Override
    public InfoItemsPage<InfoItem> getInitialPage()
            throws IOException, ExtractionException {
        final MultiInfoItemsCollector collector =
                new MultiInfoItemsCollector(getServiceId());

        final String catId = extractCategoryId();
        if (catId != null) {
            try {
                final Document ajaxDoc =
                        Yiddish24ExtractorHelper.fetchAjaxCategoryPosts(
                                catId, null);

                // Extract total pages for pagination
                final Element totalPagesEl = ajaxDoc.selectFirst(
                        "input#totalPages, [id=totalPages]");
                String totalPages = "1";
                if (totalPagesEl != null) {
                    final String val = totalPagesEl.attr("value");
                    if (!val.isEmpty()) {
                        totalPages = val;
                    }
                }

                // Select bulletin-play-time audio posts
                final Elements panels = ajaxDoc.select(
                        ".bulletin-play-time[data-song-url]");
                for (final Element panel : panels) {
                    if (!hasEpisodeContent(panel)) {
                        continue;
                    }
                    try {
                        collector.commit(
                                new Yiddish24StreamInfoItemExtractor(
                                        panel, catId));
                    } catch (final Exception e) {
                        // Skip unparseable items
                    }
                }

                // Also select live stream items (e.g. מוזיק 24 שעה)
                if (panels.isEmpty()) {
                    final Elements streamItems = ajaxDoc.select(
                            ".playing-panel[data-stream][data-song-url]");
                    for (final Element streamEl : streamItems) {
                        try {
                            collector.commit(
                                    new Yiddish24LiveStreamInfoItemExtractor(
                                            streamEl));
                        } catch (final Exception e) {
                            // Skip unparseable streams
                        }
                    }
                }

                if (!panels.isEmpty()) {
                    // Build next page if there are more pages
                    Page nextPage = null;
                    final int totalPagesNum = safeParseInt(totalPages, 1);
                    if (totalPagesNum > 1) {
                        // Page 2, encode catId and totalPages in the URL
                        nextPage = new Page(
                                Yiddish24ExtractorHelper.PAGINATION_URL
                                        + "?catId=" + catId
                                        + "&page=2"
                                        + "&totalPages=" + totalPages);
                    }
                    return new InfoItemsPage<>(collector, nextPage);
                }
            } catch (final Exception e) {
                // AJAX POST failed, fall through to HTML parsing
            }
        }

        // Fallback: parse the GET-fetched HTML document
        final Elements playingPanels = document.select(
                "div.playing-panel.bulletin-play-time[data-song-url]");
        for (final Element panel : playingPanels) {
            try {
                collector.commit(
                        new Yiddish24StreamInfoItemExtractor(panel));
            } catch (final Exception e) {
                // Skip unparseable items
            }
        }

        if (playingPanels.isEmpty()) {
            final Elements items = document.select(
                    "[data-post_id], .post-item, .item");
            for (final Element item : items) {
                try {
                    collector.commit(
                            new Yiddish24StreamInfoItemExtractor(item));
                } catch (final Exception e) {
                    // Skip unparseable items
                }
            }
        }

        return new InfoItemsPage<>(collector, null);
    }

    @Override
    public InfoItemsPage<InfoItem> getPage(final Page page)
            throws IOException, ExtractionException {
        if (page == null || page.getUrl() == null || page.getUrl().isEmpty()) {
            return null;
        }

        final MultiInfoItemsCollector collector =
                new MultiInfoItemsCollector(getServiceId());

        // Parse page params from URL query string
        final String pageUrl = page.getUrl();
        final String catId = extractParam(pageUrl, "catId");
        final int pageNo = safeParseInt(extractParam(pageUrl, "page"), 1);
        final String totalPages = extractParam(pageUrl, "totalPages");

        if (catId == null || catId.isEmpty()) {
            return new InfoItemsPage<>(collector, null);
        }

        try {
            final JsonObject json =
                    Yiddish24ExtractorHelper.fetchPaginatedPosts(
                            catId, pageNo, totalPages, PAGE_LIMIT);

            final String resultHtml = json.getString("result", "");
            if (!resultHtml.isEmpty()) {
                final Document pageDoc = Jsoup.parse(resultHtml);
                final Elements panels = pageDoc.select(
                        ".bulletin-play-time[data-song-url]");
                for (final Element panel : panels) {
                    if (!hasEpisodeContent(panel)) {
                        continue;
                    }
                    try {
                        collector.commit(
                                new Yiddish24StreamInfoItemExtractor(
                                        panel, catId));
                    } catch (final Exception e) {
                        // Skip unparseable items
                    }
                }
            }

            // Check if there's a next page
            Page nextPage = null;
            final int nextPageNo = json.getInt("next_page", -1);
            final int totalPagesNum = safeParseInt(totalPages, 1);
            // next_page from the server; also cap at totalPages
            if (nextPageNo > pageNo && nextPageNo <= totalPagesNum) {
                nextPage = new Page(
                        Yiddish24ExtractorHelper.PAGINATION_URL
                                + "?catId=" + catId
                                + "&page=" + nextPageNo
                                + "&totalPages=" + totalPages);
            }

            return new InfoItemsPage<>(collector, nextPage);
        } catch (final Exception e) {
            return new InfoItemsPage<>(collector, null);
        }
    }

    /**
     * Extract the numeric category ID from the channel URL.
     * URL pattern: /cat/{id}/
     */
    private String extractCategoryId() {
        final String url = getLinkHandler().getUrl();
        final String lowerUrl = url.toLowerCase();
        if (lowerUrl.contains("/cat/")) {
            final String[] parts = url.split("/cat/");
            if (parts.length > 1) {
                return parts[1].replaceAll("[/?#].*", "");
            }
        }
        return null;
    }

    private static String extractParam(final String url, final String key) {
        final int queryStart = url.indexOf('?');
        if (queryStart < 0) {
            return null;
        }
        final String query = url.substring(queryStart + 1);
        final String[] pairs = query.split("&");
        for (final String pair : pairs) {
            final String[] kv = pair.split("=", 2);
            if (kv.length == 2 && kv[0].equals(key)) {
                return kv[1];
            }
        }
        return null;
    }

    /**
     * Check if a playing-panel has actual episode content (title or date),
     * not just a generic podcast-name-only entry.
     * Items without a date or a content_block image are considered generic.
     */
    private static boolean hasEpisodeContent(final Element panel) {
        final Element parent = panel.parent();
        if (parent == null) {
            return true; // can't check, keep it
        }
        // Check for a date (span.date) — real episodes have dates
        final Element date = parent.selectFirst("span.date");
        if (date != null && !date.text().trim().isEmpty()) {
            return true;
        }
        // Check for an episode-specific image in content_block
        final Element contentImg = parent.selectFirst(
                ".content_block img");
        if (contentImg != null) {
            return true;
        }
        // Check for a <p> description
        final Element desc = parent.selectFirst(".content_block p");
        if (desc != null && !desc.text().trim().isEmpty()) {
            return true;
        }
        // No date, no image, no description — skip this item
        return false;
    }

    private static int safeParseInt(final String s, final int defaultVal) {
        if (s == null || s.isEmpty()) {
            return defaultVal;
        }
        try {
            return Integer.parseInt(s);
        } catch (final NumberFormatException e) {
            return defaultVal;
        }
    }
}
