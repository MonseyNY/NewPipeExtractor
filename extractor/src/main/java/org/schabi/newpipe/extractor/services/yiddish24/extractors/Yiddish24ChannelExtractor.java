package org.schabi.newpipe.extractor.services.yiddish24.extractors;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.schabi.newpipe.extractor.Image;
import org.schabi.newpipe.extractor.StreamingService;
import org.schabi.newpipe.extractor.channel.ChannelExtractor;
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabs;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler;
import org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24ChannelTabLinkHandlerFactory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.annotation.Nonnull;


/**
 * Extracts channel (category) information from Yiddish24.
 * A "channel" in Yiddish24 is a subcategory/podcast (/cat/{id}/).
 * Extracts the podcast name and logo from the navigation menu.
 */
public class Yiddish24ChannelExtractor extends ChannelExtractor {

    private Document document;
    private String channelName;
    private String avatarUrl;

    public Yiddish24ChannelExtractor(final StreamingService service,
                                      final ListLinkHandler linkHandler) {
        super(service, linkHandler);
    }

    @Override
    public void onFetchPage(@Nonnull final Downloader downloader)
            throws IOException, ExtractionException {
        final String url = getLinkHandler().getUrl();
        document = Yiddish24ExtractorHelper.fetchPage(url);

        channelName = null;
        avatarUrl = null;

        // For /cat/{id}/ URLs, extract from nav menu
        final String catId = extractCatId(url);
        if (catId != null) {
            // Try from current page's nav first
            final Element subItem = document.selectFirst(
                    "a.request-page[data-id=" + catId + "]");
            if (subItem != null) {
                // Podcast name from item_subtitle
                final Element subtitle = subItem.selectFirst(".item_subtitle");
                if (subtitle != null && !subtitle.text().trim().isEmpty()) {
                    channelName = subtitle.text().trim();
                }
                // Podcast logo from item_img
                final Element logo = subItem.selectFirst("img.item_img");
                if (logo != null) {
                    final String src = logo.attr("src");
                    if (!src.isEmpty()) {
                        avatarUrl = src;
                    }
                }
            }
            // Fallback: use cached main page lookup
            if ((channelName == null || channelName.isEmpty())
                    || (avatarUrl == null || avatarUrl.isEmpty())) {
                final String[] podcastInfo =
                        Yiddish24ExtractorHelper.getPodcastInfo(catId);
                if (channelName == null || channelName.isEmpty()) {
                    channelName = podcastInfo[0];
                }
                if (avatarUrl == null || avatarUrl.isEmpty()) {
                    avatarUrl = podcastInfo[1];
                }
            }
        }

        // Fallback: page_title JS variable
        if (channelName == null || channelName.isEmpty()) {
            for (final Element script : document.select("script")) {
                final String text = script.data();
                final int idx = text.indexOf("page_title");
                if (idx >= 0) {
                    final int qStart = text.indexOf("\"", idx) + 1;
                    final int qEnd = text.indexOf("\"", qStart);
                    if (qStart > 0 && qEnd > qStart) {
                        channelName = text.substring(qStart, qEnd);
                    }
                }
            }
        }

        // Fallback: heading tag
        if (channelName == null || channelName.isEmpty()) {
            final Element heading = document.selectFirst(
                    "h1, h2, .category-title, .page-title");
            channelName = heading != null ? heading.text()
                    : "Yiddish24 Category";
        }

        // Fallback avatar: data-image from first playing-panel
        if (avatarUrl == null || avatarUrl.isEmpty()) {
            final Element panel = document.selectFirst(
                    ".bulletin-play-time[data-image]");
            if (panel != null) {
                final String img = panel.attr("data-image");
                if (!img.isEmpty()) {
                    avatarUrl = img;
                }
            }
        }
    }

    private String extractCatId(final String url) {
        if (url.toLowerCase().contains("/cat/")) {
            final String[] parts = url.split("/cat/");
            if (parts.length > 1) {
                return parts[1].replaceAll("[/?#].*", "");
            }
        }
        return null;
    }

    @Nonnull
    @Override
    public String getName() {
        return channelName != null ? channelName : "Yiddish24 Category";
    }

    @Nonnull
    @Override
    public List<Image> getAvatars() {
        return Yiddish24ExtractorHelper.getImagesFromUrl(avatarUrl);
    }

    @Nonnull
    @Override
    public List<Image> getBanners() {
        return List.of();
    }

    @Override
    public String getFeedUrl() {
        return null;
    }

    @Override
    public long getSubscriberCount() {
        return -1;
    }

    @Override
    public String getDescription() {
        // Try the main <p> content on the page (channel about text)
        final Element mainP = document.selectFirst("p");
        if (mainP != null) {
            final String pText = mainP.text().trim();
            if (!pText.isEmpty() && pText.length() > 10) {
                return pText;
            }
        }
        final Element desc = document.selectFirst(
                "meta[property=og:description]");
        if (desc != null) {
            final String content = desc.attr("content");
            if (!content.isEmpty()) {
                return content;
            }
        }
        final Element descEl = document.selectFirst(
                ".category-description, .description");
        return descEl != null ? descEl.text() : "";
    }

    @Override
    public String getParentChannelName() {
        return null;
    }

    @Override
    public String getParentChannelUrl() {
        return null;
    }

    @Nonnull
    @Override
    public List<Image> getParentChannelAvatars() {
        return List.of();
    }

    @Override
    public boolean isVerified() {
        return false;
    }

    @Nonnull
    @Override
    public List<ListLinkHandler> getTabs() throws ParsingException {
        final List<ListLinkHandler> tabs = new ArrayList<>();

        try {
            final String tabUrl = getLinkHandler().getUrl()
                    + Yiddish24ChannelTabLinkHandlerFactory
                            .getUrlSuffix(ChannelTabs.TRACKS);
            tabs.add(new ListLinkHandler(
                    tabUrl, tabUrl, getId(),
                    List.of(ChannelTabs.TRACKS), ""));
        } catch (final Exception e) {
            // Tab not available
        }

        return Collections.unmodifiableList(tabs);
    }
}
