package org.schabi.newpipe.extractor.services.yiddish24.linkHandler;

import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandlerFactory;

import java.util.List;

import static org.schabi.newpipe.extractor.services.yiddish24.extractors.Yiddish24ExtractorHelper.BASE_URL;

/**
 * Handles URLs for Yiddish24 categories (main categories and subcategories).
 * Categories serve as "channels" in the NewPipe sense.
 *
 * URL patterns:
 * - /mainCategory/{id} — main categories (News, Health, Interviews, etc.)
 * - /cat/{id}/ — subcategories
 */
public final class Yiddish24ChannelLinkHandlerFactory extends ListLinkHandlerFactory {

    private static final Yiddish24ChannelLinkHandlerFactory INSTANCE
            = new Yiddish24ChannelLinkHandlerFactory();

    private Yiddish24ChannelLinkHandlerFactory() {
    }

    public static Yiddish24ChannelLinkHandlerFactory getInstance() {
        return INSTANCE;
    }

    @Override
    public String getId(final String url) throws ParsingException, UnsupportedOperationException {
        final String lowerUrl = url.toLowerCase();

        // /mainCategory/{id}
        if (lowerUrl.contains("/maincategory/")) {
            final String[] parts = url.split("/mainCategory/");
            if (parts.length > 1) {
                return "main-" + parts[1].replaceAll("[/?#].*", "");
            }
        }

        // /cat/{id}/
        if (lowerUrl.contains("/cat/")) {
            final String[] parts = url.split("/cat/");
            if (parts.length > 1) {
                return "cat-" + parts[1].replaceAll("[/?#].*", "");
            }
        }

        throw new ParsingException("Could not extract channel ID from: " + url);
    }

    @Override
    public String getUrl(final String id, final List<String> contentFilter, final String sortFilter)
            throws ParsingException, UnsupportedOperationException {
        if (id.startsWith("main-")) {
            return BASE_URL + "/mainCategory/" + id.replace("main-", "");
        }
        if (id.startsWith("cat-")) {
            return BASE_URL + "/cat/" + id.replace("cat-", "") + "/";
        }
        return BASE_URL + "/mainCategory/" + id;
    }

    @Override
    public boolean onAcceptUrl(final String url) {
        final String lowerUrl = url.toLowerCase();
        return lowerUrl.contains("yiddish24.com")
                && (lowerUrl.contains("/maincategory/") || lowerUrl.contains("/cat/"));
    }
}
