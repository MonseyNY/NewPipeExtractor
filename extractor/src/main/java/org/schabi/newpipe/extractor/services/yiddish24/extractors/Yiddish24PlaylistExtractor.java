package org.schabi.newpipe.extractor.services.yiddish24.extractors;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.schabi.newpipe.extractor.Image;
import org.schabi.newpipe.extractor.Page;
import org.schabi.newpipe.extractor.StreamingService;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler;
import org.schabi.newpipe.extractor.playlist.PlaylistExtractor;
import org.schabi.newpipe.extractor.stream.Description;
import org.schabi.newpipe.extractor.stream.StreamInfoItem;
import org.schabi.newpipe.extractor.stream.StreamInfoItemsCollector;

import java.io.IOException;
import java.util.List;

import javax.annotation.Nonnull;

import static org.schabi.newpipe.extractor.services.yiddish24.extractors.Yiddish24ExtractorHelper.BASE_URL;

/**
 * Extracts playlist (subcategory) content from Yiddish24.
 * A "playlist" maps to a /cat/{id}/ subcategory page.
 */
public class Yiddish24PlaylistExtractor extends PlaylistExtractor {

    private Document document;
    private String playlistName;

    public Yiddish24PlaylistExtractor(final StreamingService service,
                                       final ListLinkHandler linkHandler) {
        super(service, linkHandler);
    }

    @Override
    public void onFetchPage(@Nonnull final Downloader downloader)
            throws IOException, ExtractionException {
        document = Yiddish24ExtractorHelper.fetchPage(getLinkHandler().getUrl());
        final Element heading = document.selectFirst("h1, h2, .category-title, .page-title");
        playlistName = heading != null ? heading.text() : "Yiddish24 Category";
    }

    @Nonnull
    @Override
    public String getName() {
        return playlistName;
    }

    @Nonnull
    @Override
    public List<Image> getThumbnails() {
        return List.of();
    }

    @Override
    public String getUploaderUrl() {
        return BASE_URL;
    }

    @Override
    public String getUploaderName() {
        return "Yiddish24";
    }

    @Nonnull
    @Override
    public List<Image> getUploaderAvatars() {
        return List.of();
    }

    @Override
    public boolean isUploaderVerified() {
        return false;
    }

    @Override
    public long getStreamCount() {
        final Elements items = document.select(
                "[data-post_id], .post-item, .item, .request-page");
        return items.size();
    }

    @Nonnull
    @Override
    public Description getDescription() {
        return Description.EMPTY_DESCRIPTION;
    }

    @Nonnull
    @Override
    public InfoItemsPage<StreamInfoItem> getInitialPage() throws ExtractionException {
        final StreamInfoItemsCollector collector = new StreamInfoItemsCollector(getServiceId());

        final Elements items = document.select(
                "[data-post_id], .post-item, .item, .request-page");

        for (final Element item : items) {
            try {
                collector.commit(new Yiddish24StreamInfoItemExtractor(item));
            } catch (final Exception e) {
                // Skip unparseable items
            }
        }

        return new InfoItemsPage<>(collector, null);
    }

    @Override
    public InfoItemsPage<StreamInfoItem> getPage(final Page page) {
        return null;
    }
}
