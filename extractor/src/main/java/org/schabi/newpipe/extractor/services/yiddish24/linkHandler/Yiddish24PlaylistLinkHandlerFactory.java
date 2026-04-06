package org.schabi.newpipe.extractor.services.yiddish24.linkHandler;

import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandlerFactory;

import java.util.List;

import static org.schabi.newpipe.extractor.services.yiddish24.extractors.Yiddish24ExtractorHelper.BASE_URL;

/**
 * Yiddish24 doesn't have explicit playlists, but subcategories (/cat/{id}/)
 * can serve as playlist-like collections of items.
 */
public final class Yiddish24PlaylistLinkHandlerFactory extends ListLinkHandlerFactory {

    private static final Yiddish24PlaylistLinkHandlerFactory INSTANCE
            = new Yiddish24PlaylistLinkHandlerFactory();

    private Yiddish24PlaylistLinkHandlerFactory() {
    }

    public static Yiddish24PlaylistLinkHandlerFactory getInstance() {
        return INSTANCE;
    }

    @Override
    public String getId(final String url) throws ParsingException, UnsupportedOperationException {
        // /cat/{id}/
        if (url.toLowerCase().contains("/cat/")) {
            final String[] parts = url.split("/cat/");
            if (parts.length > 1) {
                return parts[1].replaceAll("[/?#].*", "");
            }
        }
        return url;
    }

    @Override
    public String getUrl(final String id, final List<String> contentFilter, final String sortFilter)
            throws ParsingException, UnsupportedOperationException {
        return BASE_URL + "/cat/" + id + "/";
    }

    @Override
    public boolean onAcceptUrl(final String url) {
        final String lowerUrl = url.toLowerCase();
        return lowerUrl.contains("yiddish24.com") && lowerUrl.contains("/cat/");
    }
}
