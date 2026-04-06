package org.schabi.newpipe.extractor.services.yiddish24.extractors;

import org.schabi.newpipe.extractor.StreamingService;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.suggestion.SuggestionExtractor;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

/**
 * Yiddish24 does not have a search suggestion/autocomplete API,
 * so this returns an empty list.
 */
public class Yiddish24SuggestionExtractor extends SuggestionExtractor {

    public Yiddish24SuggestionExtractor(final StreamingService service) {
        super(service);
    }

    @Override
    public List<String> suggestionList(final String query) throws IOException, ExtractionException {
        return Collections.emptyList();
    }
}
