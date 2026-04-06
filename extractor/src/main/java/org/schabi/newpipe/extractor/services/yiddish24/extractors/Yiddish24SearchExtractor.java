package org.schabi.newpipe.extractor.services.yiddish24.extractors;

import com.grack.nanojson.JsonArray;
import com.grack.nanojson.JsonObject;
import com.grack.nanojson.JsonParser;

import org.schabi.newpipe.extractor.Image;
import org.schabi.newpipe.extractor.InfoItem;
import org.schabi.newpipe.extractor.MetaInfo;
import org.schabi.newpipe.extractor.MultiInfoItemsCollector;
import org.schabi.newpipe.extractor.Page;
import org.schabi.newpipe.extractor.StreamingService;
import org.schabi.newpipe.extractor.channel.ChannelInfoItemExtractor;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.linkhandler.SearchQueryHandler;
import org.schabi.newpipe.extractor.localization.DateWrapper;
import org.schabi.newpipe.extractor.search.SearchExtractor;
import org.schabi.newpipe.extractor.stream.StreamInfoItemExtractor;
import org.schabi.newpipe.extractor.stream.StreamType;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import static org.schabi.newpipe.extractor.services.yiddish24.extractors.Yiddish24ExtractorHelper.BASE_URL;
import static org.schabi.newpipe.extractor.services.yiddish24.extractors.Yiddish24ExtractorHelper.getImagesFromUrl;

/**
 * Extracts search results from Yiddish24's /search.php endpoint.
 * The endpoint returns JSON with "post" and "category" arrays.
 */
public class Yiddish24SearchExtractor extends SearchExtractor {

    public Yiddish24SearchExtractor(final StreamingService service,
                                     final SearchQueryHandler linkHandler) {
        super(service, linkHandler);
    }

    @Nonnull
    @Override
    public String getSearchSuggestion() {
        return "";
    }

    @Override
    public boolean isCorrectedSearch() {
        return false;
    }

    @Nonnull
    @Override
    public List<MetaInfo> getMetaInfo() {
        return Collections.emptyList();
    }

    @Nonnull
    @Override
    public InfoItemsPage<InfoItem> getInitialPage() throws IOException, ExtractionException {
        return getPage(new Page(getUrl()));
    }

    @Override
    public InfoItemsPage<InfoItem> getPage(final Page page)
            throws IOException, ExtractionException {
        final MultiInfoItemsCollector collector = new MultiInfoItemsCollector(getServiceId());

        try {
            final String json = getDownloader().get(page.getUrl()).responseBody();
            final JsonObject root = JsonParser.object().from(json);

            // Parse post results (audio/video tracks)
            final JsonArray posts = root.getArray("post");
            if (posts != null) {
                for (final Object obj : posts) {
                    if (obj instanceof JsonObject) {
                        final JsonObject post = (JsonObject) obj;
                        try {
                            collector.commit(new SearchPostExtractor(post));
                        } catch (final Exception e) {
                            // Skip unparseable items
                        }
                    }
                }
            }

            // Parse category results (channels/podcasts)
            final JsonArray categories = root.getArray("category");
            if (categories != null) {
                for (final Object obj : categories) {
                    if (obj instanceof JsonObject) {
                        final JsonObject cat = (JsonObject) obj;
                        try {
                            collector.commit(new SearchCategoryExtractor(cat));
                        } catch (final Exception e) {
                            // Skip unparseable items
                        }
                    }
                }
            }
        } catch (final Exception e) {
            throw new ExtractionException("Failed to parse search results", e);
        }

        return new InfoItemsPage<>(collector, null);
    }

    @Override
    public void onFetchPage(@Nonnull final Downloader downloader)
            throws IOException, ExtractionException {
        // Nothing to do here; search is done in getPage
    }

    /**
     * Extracts a post (track) from a JSON search result object.
     * JSON format: {"id":"146540","categoryid":"260","title":"...","type":"post","cat_image":"..."}
     */
    private static class SearchPostExtractor implements StreamInfoItemExtractor {
        private final JsonObject post;

        SearchPostExtractor(final JsonObject post) {
            this.post = post;
        }

        @Override
        public String getName() throws ParsingException {
            return post.getString("title", "Yiddish24 Post");
        }

        @Override
        public String getUrl() throws ParsingException {
            final String id = post.getString("id", "");
            final String catId = post.getString("categoryid", "0");
            if (!id.isEmpty()) {
                return BASE_URL + "/track/" + catId + "/" + id;
            }
            throw new ParsingException("No post ID");
        }

        @Nonnull
        @Override
        public List<Image> getThumbnails() throws ParsingException {
            final String img = post.getString("cat_image", "");
            return getImagesFromUrl(img);
        }

        @Override
        public StreamType getStreamType() {
            return StreamType.AUDIO_STREAM;
        }

        @Override
        public boolean isAd() { return false; }
        @Override
        public long getDuration() { return -1; }
        @Override
        public long getViewCount() { return -1; }
        @Override
        public String getUploaderName() { return ""; }
        @Override
        public String getUploaderUrl() { return null; }
        @Override
        public boolean isUploaderVerified() { return false; }
        @Nullable
        @Override
        public String getTextualUploadDate() { return null; }
        @Nullable
        @Override
        public DateWrapper getUploadDate() { return null; }
        @Override
        public boolean isShortFormContent() { return false; }
        @Nonnull
        @Override
        public List<Image> getUploaderAvatars() { return List.of(); }
    }

    /**
     * Extracts a category (channel/podcast) from a JSON search result object.
     * JSON: {"id":"1","categoryid":"0","title":"...","type":"category","cat_image":"..."}
     */
    private static class SearchCategoryExtractor implements ChannelInfoItemExtractor {
        private final JsonObject cat;

        SearchCategoryExtractor(final JsonObject cat) {
            this.cat = cat;
        }

        @Override
        public String getName() throws ParsingException {
            return cat.getString("title", "Yiddish24 Category");
        }

        @Override
        public String getUrl() throws ParsingException {
            final String id = cat.getString("id", "");
            if (!id.isEmpty()) {
                return BASE_URL + "/cat/" + id;
            }
            throw new ParsingException("No category ID");
        }

        @Nonnull
        @Override
        public List<Image> getThumbnails() throws ParsingException {
            final String img = cat.getString("cat_image", "");
            return getImagesFromUrl(img);
        }

        @Override
        public String getDescription() { return ""; }
        @Override
        public long getSubscriberCount() { return -1; }
        @Override
        public long getStreamCount() { return -1; }
        @Override
        public boolean isVerified() { return false; }
    }
}
