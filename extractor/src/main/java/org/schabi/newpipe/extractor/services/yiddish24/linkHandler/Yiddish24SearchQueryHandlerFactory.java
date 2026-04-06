package org.schabi.newpipe.extractor.services.yiddish24.linkHandler;

import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.linkhandler.SearchQueryHandlerFactory;
import org.schabi.newpipe.extractor.utils.Utils;

import java.util.List;

import static org.schabi.newpipe.extractor.services.yiddish24.extractors.Yiddish24ExtractorHelper.BASE_URL;

public final class Yiddish24SearchQueryHandlerFactory extends SearchQueryHandlerFactory {

    private static final Yiddish24SearchQueryHandlerFactory INSTANCE
            = new Yiddish24SearchQueryHandlerFactory();

    private Yiddish24SearchQueryHandlerFactory() {
    }

    public static Yiddish24SearchQueryHandlerFactory getInstance() {
        return INSTANCE;
    }

    @Override
    public String getUrl(final String query,
                         final List<String> contentFilter,
                         final String sortFilter)
            throws ParsingException, UnsupportedOperationException {
        return BASE_URL + "/search.php?q=" + Utils.encodeUrlUtf8(query);
    }
}
