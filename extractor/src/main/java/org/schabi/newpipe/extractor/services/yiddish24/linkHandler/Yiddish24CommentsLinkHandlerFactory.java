package org.schabi.newpipe.extractor.services.yiddish24.linkHandler;

import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandlerFactory;

import java.util.List;

/**
 * Yiddish24 does not have a comments system, but this factory is required
 * by the StreamingService interface. It will never accept any URL.
 */
public final class Yiddish24CommentsLinkHandlerFactory extends ListLinkHandlerFactory {

    private static final Yiddish24CommentsLinkHandlerFactory INSTANCE
            = new Yiddish24CommentsLinkHandlerFactory();

    private Yiddish24CommentsLinkHandlerFactory() {
    }

    public static Yiddish24CommentsLinkHandlerFactory getInstance() {
        return INSTANCE;
    }

    @Override
    public String getId(final String url) throws ParsingException, UnsupportedOperationException {
        return url;
    }

    @Override
    public boolean onAcceptUrl(final String url) {
        // Yiddish24 does not support comments
        return false;
    }

    @Override
    public String getUrl(final String id,
                         final List<String> contentFilter,
                         final String sortFilter)
            throws ParsingException, UnsupportedOperationException {
        return id;
    }
}
