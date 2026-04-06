package org.schabi.newpipe.extractor.services.yiddish24.extractors;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.schabi.newpipe.extractor.InfoItem;
import org.schabi.newpipe.extractor.MultiInfoItemsCollector;
import org.schabi.newpipe.extractor.Page;
import org.schabi.newpipe.extractor.StreamingService;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.kiosk.KioskExtractor;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler;
import org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24KioskLinkHandlerFactory;

import java.io.IOException;

import javax.annotation.Nonnull;

/**
 * Extracts content from Yiddish24 kiosk pages.
 * For category kiosks (mainCategory), returns subcategories as ChannelInfoItems.
 * For original kiosks (Latest, Popular, Streams, Video), returns posts as StreamInfoItems.
 */
public class Yiddish24KioskExtractor extends KioskExtractor<InfoItem> {

    private Document document;

    public Yiddish24KioskExtractor(final StreamingService service,
                                    final ListLinkHandler linkHandler,
                                    final String kioskId) {
        super(service, linkHandler, kioskId);
    }

    @Override
    public void onFetchPage(@Nonnull final Downloader downloader)
            throws IOException, ExtractionException {
        document = Yiddish24ExtractorHelper.fetchPage(getLinkHandler().getUrl());
    }

    @Nonnull
    @Override
    public String getName() throws ParsingException {
        return getId();
    }

    @Nonnull
    @Override
    public InfoItemsPage<InfoItem> getInitialPage() throws IOException, ExtractionException {
        final MultiInfoItemsCollector collector = new MultiInfoItemsCollector(getServiceId());

        if (isCategoryKiosk()) {
            parseCategorySubcategories(collector);
        } else if (getId().equals(Yiddish24KioskLinkHandlerFactory.KIOSK_STREAMS)) {
            parseStreams(collector);
        } else {
            parsePostItems(collector);
        }

        return new InfoItemsPage<>(collector, null);
    }

    private boolean isCategoryKiosk() {
        final String url = getLinkHandler().getUrl();
        return url.contains("/mainCategory/");
    }

    private void parseCategorySubcategories(final MultiInfoItemsCollector collector) {
        // Extract the category ID from the URL
        final String url = getLinkHandler().getUrl();
        final String categoryId = url.substring(url.lastIndexOf('/') + 1);

        // Find the nav link for this category, then get its submenu_list
        final Element categoryLink = document.selectFirst(
                "a.request-page[data-page=mainCategory][data-id=" + categoryId + "]");

        if (categoryLink != null) {
            final Element parentLi = categoryLink.parent();
            if (parentLi != null) {
                final Elements subItems = parentLi.select("li.sub-item");
                for (final Element subItem : subItems) {
                    try {
                        collector.commit(new Yiddish24ChannelInfoItemExtractor(subItem));
                    } catch (final Exception e) {
                        // Skip unparseable subcategories
                    }
                }
            }
        }
    }

    private void parsePostItems(final MultiInfoItemsCollector collector) {
        // Primary: find playing-panel elements with data-song-url (audio posts)
        final Elements playingPanels = document.select(
                "div.playing-panel.bulletin-play-time[data-song-url]");

        for (final Element panel : playingPanels) {
            try {
                collector.commit(new Yiddish24StreamInfoItemExtractor(panel));
            } catch (final Exception e) {
                // Skip unparseable items
            }
        }

        // If no playing panels found, fall back to generic post items
        if (playingPanels.isEmpty()) {
            final Elements items = document.select(
                    "[data-post_id], .post-item, .item");
            for (final Element item : items) {
                try {
                    collector.commit(new Yiddish24StreamInfoItemExtractor(item));
                } catch (final Exception e) {
                    // Skip unparseable items
                }
            }
        }
    }

    private void parseStreams(final MultiInfoItemsCollector collector) {
        // Live streams have data-stream attributes with base64-encoded URLs
        final Elements streamElements = document.select("[data-stream]");

        for (final Element streamEl : streamElements) {
            try {
                collector.commit(new Yiddish24LiveStreamInfoItemExtractor(streamEl));
            } catch (final Exception e) {
                // Skip unparseable streams
            }
        }

        // If no data-stream elements found, try generic post items
        if (streamElements.isEmpty()) {
            parsePostItems(collector);
        }
    }

    @Override
    public InfoItemsPage<InfoItem> getPage(final Page page) {
        return null;
    }
}
