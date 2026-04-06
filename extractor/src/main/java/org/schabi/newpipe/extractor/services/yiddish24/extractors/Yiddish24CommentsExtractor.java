package org.schabi.newpipe.extractor.services.yiddish24.extractors;

import org.schabi.newpipe.extractor.Page;
import org.schabi.newpipe.extractor.StreamingService;
import org.schabi.newpipe.extractor.comments.CommentsExtractor;
import org.schabi.newpipe.extractor.comments.CommentsInfoItem;
import org.schabi.newpipe.extractor.comments.CommentsInfoItemsCollector;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler;

import java.io.IOException;

import javax.annotation.Nonnull;

/**
 * Yiddish24 does not have a comments system.
 * This extractor always returns empty results.
 */
public class Yiddish24CommentsExtractor extends CommentsExtractor {

    public Yiddish24CommentsExtractor(final StreamingService service,
                                       final ListLinkHandler linkHandler) {
        super(service, linkHandler);
    }

    @Override
    public void onFetchPage(@Nonnull final Downloader downloader)
            throws IOException, ExtractionException {
        // No comments to fetch
    }

    @Nonnull
    @Override
    public InfoItemsPage<CommentsInfoItem> getInitialPage() {
        return new InfoItemsPage<>(new CommentsInfoItemsCollector(getServiceId()), null);
    }

    @Override
    public InfoItemsPage<CommentsInfoItem> getPage(final Page page) {
        return new InfoItemsPage<>(new CommentsInfoItemsCollector(getServiceId()), null);
    }

    @Override
    public boolean isCommentsDisabled() {
        return true;
    }
}
