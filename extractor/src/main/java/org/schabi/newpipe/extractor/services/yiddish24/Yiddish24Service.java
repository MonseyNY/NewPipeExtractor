package org.schabi.newpipe.extractor.services.yiddish24;

import static org.schabi.newpipe.extractor.StreamingService.ServiceInfo.MediaCapability.AUDIO;
import static org.schabi.newpipe.extractor.StreamingService.ServiceInfo.MediaCapability.VIDEO;
import static org.schabi.newpipe.extractor.StreamingService.ServiceInfo.MediaCapability.LIVE;
import static org.schabi.newpipe.extractor.services.yiddish24.extractors.Yiddish24ExtractorHelper.BASE_URL;
import static org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24KioskLinkHandlerFactory.KIOSK_LATEST;
import static org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24KioskLinkHandlerFactory.KIOSK_POPULAR;
import static org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24KioskLinkHandlerFactory.KIOSK_STREAMS;
import static org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24KioskLinkHandlerFactory.KIOSK_VIDEO;
import static org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24KioskLinkHandlerFactory.LATEST_URL;
import static org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24KioskLinkHandlerFactory.POPULAR_URL;
import static org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24KioskLinkHandlerFactory.STREAMS_URL;
import static org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24KioskLinkHandlerFactory.VIDEO_URL;
import static org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24KioskLinkHandlerFactory.KIOSK_NEWS;
import static org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24KioskLinkHandlerFactory.KIOSK_INTERVIEWS;
import static org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24KioskLinkHandlerFactory.KIOSK_ANALYSIS;
import static org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24KioskLinkHandlerFactory.KIOSK_VARIOUS;
import static org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24KioskLinkHandlerFactory.KIOSK_HEALTH;
import static org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24KioskLinkHandlerFactory.KIOSK_BUSINESS;
import static org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24KioskLinkHandlerFactory.KIOSK_VIDEO_CAT;
import static org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24KioskLinkHandlerFactory.KIOSK_MUSIC;
import static org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24KioskLinkHandlerFactory.KIOSK_TORAH;
import static org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24KioskLinkHandlerFactory.NEWS_URL;
import static org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24KioskLinkHandlerFactory.INTERVIEWS_URL;
import static org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24KioskLinkHandlerFactory.ANALYSIS_URL;
import static org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24KioskLinkHandlerFactory.VARIOUS_URL;
import static org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24KioskLinkHandlerFactory.HEALTH_URL;
import static org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24KioskLinkHandlerFactory.BUSINESS_URL;
import static org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24KioskLinkHandlerFactory.VIDEO_CAT_URL;
import static org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24KioskLinkHandlerFactory.MUSIC_URL;
import static org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24KioskLinkHandlerFactory.TORAH_URL;

import org.schabi.newpipe.extractor.StreamingService;
import org.schabi.newpipe.extractor.channel.ChannelExtractor;
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabExtractor;
import org.schabi.newpipe.extractor.comments.CommentsExtractor;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.kiosk.KioskList;
import org.schabi.newpipe.extractor.linkhandler.LinkHandler;
import org.schabi.newpipe.extractor.linkhandler.LinkHandlerFactory;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandlerFactory;
import org.schabi.newpipe.extractor.linkhandler.ReadyChannelTabListLinkHandler;
import org.schabi.newpipe.extractor.linkhandler.SearchQueryHandler;
import org.schabi.newpipe.extractor.linkhandler.SearchQueryHandlerFactory;
import org.schabi.newpipe.extractor.playlist.PlaylistExtractor;
import org.schabi.newpipe.extractor.search.SearchExtractor;
import org.schabi.newpipe.extractor.services.yiddish24.extractors.Yiddish24ChannelExtractor;
import org.schabi.newpipe.extractor.services.yiddish24.extractors.Yiddish24ChannelTabExtractor;
import org.schabi.newpipe.extractor.services.yiddish24.extractors.Yiddish24CommentsExtractor;
import org.schabi.newpipe.extractor.services.yiddish24.extractors.Yiddish24KioskExtractor;
import org.schabi.newpipe.extractor.services.yiddish24.extractors.Yiddish24PlaylistExtractor;
import org.schabi.newpipe.extractor.services.yiddish24.extractors.Yiddish24SearchExtractor;
import org.schabi.newpipe.extractor.services.yiddish24.extractors.Yiddish24StreamExtractor;
import org.schabi.newpipe.extractor.services.yiddish24.extractors.Yiddish24SuggestionExtractor;
import org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24ChannelLinkHandlerFactory;
import org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24ChannelTabLinkHandlerFactory;
import org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24CommentsLinkHandlerFactory;
import org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24KioskLinkHandlerFactory;
import org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24PlaylistLinkHandlerFactory;
import org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24SearchQueryHandlerFactory;
import org.schabi.newpipe.extractor.services.yiddish24.linkHandler.Yiddish24StreamLinkHandlerFactory;
import org.schabi.newpipe.extractor.stream.StreamExtractor;
import org.schabi.newpipe.extractor.subscription.SubscriptionExtractor;
import org.schabi.newpipe.extractor.suggestion.SuggestionExtractor;

import java.util.EnumSet;

public class Yiddish24Service extends StreamingService {

    public Yiddish24Service(final int id) {
        super(id, "Yiddish24", EnumSet.of(AUDIO, VIDEO, LIVE));
    }

    @Override
    public String getBaseUrl() {
        return BASE_URL;
    }

    @Override
    public LinkHandlerFactory getStreamLHFactory() {
        return Yiddish24StreamLinkHandlerFactory.getInstance();
    }

    @Override
    public ListLinkHandlerFactory getChannelLHFactory() {
        return Yiddish24ChannelLinkHandlerFactory.getInstance();
    }

    @Override
    public ListLinkHandlerFactory getChannelTabLHFactory() {
        return Yiddish24ChannelTabLinkHandlerFactory.getInstance();
    }

    @Override
    public ListLinkHandlerFactory getPlaylistLHFactory() {
        return Yiddish24PlaylistLinkHandlerFactory.getInstance();
    }

    @Override
    public SearchQueryHandlerFactory getSearchQHFactory() {
        return Yiddish24SearchQueryHandlerFactory.getInstance();
    }

    @Override
    public ListLinkHandlerFactory getCommentsLHFactory() {
        return Yiddish24CommentsLinkHandlerFactory.getInstance();
    }

    @Override
    public SearchExtractor getSearchExtractor(final SearchQueryHandler queryHandler) {
        return new Yiddish24SearchExtractor(this, queryHandler);
    }

    @Override
    public SuggestionExtractor getSuggestionExtractor() {
        return new Yiddish24SuggestionExtractor(this);
    }

    @Override
    public SubscriptionExtractor getSubscriptionExtractor() {
        return null;
    }

    @Override
    public KioskList getKioskList() throws ExtractionException {
        final KioskList kioskList = new KioskList(this);
        final ListLinkHandlerFactory h = Yiddish24KioskLinkHandlerFactory.getInstance();

        try {
            // 9 main category kiosks (registered for URL resolution)
            kioskList.addKioskEntry(
                    (streamingService, url, kioskId) -> new Yiddish24KioskExtractor(
                            Yiddish24Service.this,
                            h.fromUrl(NEWS_URL),
                            kioskId
                    ),
                    h,
                    KIOSK_NEWS
            );

            kioskList.addKioskEntry(
                    (streamingService, url, kioskId) -> new Yiddish24KioskExtractor(
                            Yiddish24Service.this,
                            h.fromUrl(INTERVIEWS_URL),
                            kioskId
                    ),
                    h,
                    KIOSK_INTERVIEWS
            );

            kioskList.addKioskEntry(
                    (streamingService, url, kioskId) -> new Yiddish24KioskExtractor(
                            Yiddish24Service.this,
                            h.fromUrl(ANALYSIS_URL),
                            kioskId
                    ),
                    h,
                    KIOSK_ANALYSIS
            );

            kioskList.addKioskEntry(
                    (streamingService, url, kioskId) -> new Yiddish24KioskExtractor(
                            Yiddish24Service.this,
                            h.fromUrl(VARIOUS_URL),
                            kioskId
                    ),
                    h,
                    KIOSK_VARIOUS
            );

            kioskList.addKioskEntry(
                    (streamingService, url, kioskId) -> new Yiddish24KioskExtractor(
                            Yiddish24Service.this,
                            h.fromUrl(HEALTH_URL),
                            kioskId
                    ),
                    h,
                    KIOSK_HEALTH
            );

            kioskList.addKioskEntry(
                    (streamingService, url, kioskId) -> new Yiddish24KioskExtractor(
                            Yiddish24Service.this,
                            h.fromUrl(BUSINESS_URL),
                            kioskId
                    ),
                    h,
                    KIOSK_BUSINESS
            );

            kioskList.addKioskEntry(
                    (streamingService, url, kioskId) -> new Yiddish24KioskExtractor(
                            Yiddish24Service.this,
                            h.fromUrl(VIDEO_CAT_URL),
                            kioskId
                    ),
                    h,
                    KIOSK_VIDEO_CAT
            );

            kioskList.addKioskEntry(
                    (streamingService, url, kioskId) -> new Yiddish24KioskExtractor(
                            Yiddish24Service.this,
                            h.fromUrl(MUSIC_URL),
                            kioskId
                    ),
                    h,
                    KIOSK_MUSIC
            );

            kioskList.addKioskEntry(
                    (streamingService, url, kioskId) -> new Yiddish24KioskExtractor(
                            Yiddish24Service.this,
                            h.fromUrl(TORAH_URL),
                            kioskId
                    ),
                    h,
                    KIOSK_TORAH
            );

            // 4 original kiosks (side menu)
            kioskList.addKioskEntry(
                    (streamingService, url, kioskId) -> new Yiddish24KioskExtractor(
                            Yiddish24Service.this,
                            h.fromUrl(LATEST_URL),
                            kioskId
                    ),
                    h,
                    KIOSK_LATEST
            );

            kioskList.addKioskEntry(
                    (streamingService, url, kioskId) -> new Yiddish24KioskExtractor(
                            Yiddish24Service.this,
                            h.fromUrl(POPULAR_URL),
                            kioskId
                    ),
                    h,
                    KIOSK_POPULAR
            );

            kioskList.addKioskEntry(
                    (streamingService, url, kioskId) -> new Yiddish24KioskExtractor(
                            Yiddish24Service.this,
                            h.fromUrl(STREAMS_URL),
                            kioskId
                    ),
                    h,
                    KIOSK_STREAMS
            );

            kioskList.addKioskEntry(
                    (streamingService, url, kioskId) -> new Yiddish24KioskExtractor(
                            Yiddish24Service.this,
                            h.fromUrl(VIDEO_URL),
                            kioskId
                    ),
                    h,
                    KIOSK_VIDEO
            );

            kioskList.setDefaultKiosk(KIOSK_NEWS);

        } catch (final Exception e) {
            throw new ExtractionException(e);
        }

        return kioskList;
    }

    @Override
    public ChannelExtractor getChannelExtractor(final ListLinkHandler linkHandler) {
        return new Yiddish24ChannelExtractor(this, linkHandler);
    }

    @Override
    public ChannelTabExtractor getChannelTabExtractor(final ListLinkHandler linkHandler) {
        if (linkHandler instanceof ReadyChannelTabListLinkHandler) {
            return ((ReadyChannelTabListLinkHandler) linkHandler).getChannelTabExtractor(this);
        }
        return new Yiddish24ChannelTabExtractor(this, linkHandler);
    }

    @Override
    public PlaylistExtractor getPlaylistExtractor(final ListLinkHandler linkHandler) {
        return new Yiddish24PlaylistExtractor(this, linkHandler);
    }

    @Override
    public StreamExtractor getStreamExtractor(final LinkHandler linkHandler) {
        return new Yiddish24StreamExtractor(this, linkHandler);
    }

    @Override
    public CommentsExtractor getCommentsExtractor(final ListLinkHandler linkHandler) {
        return new Yiddish24CommentsExtractor(this, linkHandler);
    }
}
