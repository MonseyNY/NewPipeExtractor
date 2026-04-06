package org.schabi.newpipe.extractor.services.yiddish24.linkHandler;

import org.schabi.newpipe.extractor.channel.tabs.ChannelTabs;
import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.exceptions.UnsupportedTabException;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandlerFactory;

import javax.annotation.Nonnull;
import java.util.List;

/**
 * Yiddish24 channel tabs. Since categories contain mixed audio/video content,
 * we support TRACKS (audio) and VIDEOS tabs.
 */
public final class Yiddish24ChannelTabLinkHandlerFactory extends ListLinkHandlerFactory {

    private static final Yiddish24ChannelTabLinkHandlerFactory INSTANCE
            = new Yiddish24ChannelTabLinkHandlerFactory();

    private Yiddish24ChannelTabLinkHandlerFactory() {
    }

    public static Yiddish24ChannelTabLinkHandlerFactory getInstance() {
        return INSTANCE;
    }

    @Nonnull
    public static String getUrlSuffix(@Nonnull final String tab) throws UnsupportedTabException {
        switch (tab) {
            case ChannelTabs.TRACKS:
                return "?type=audio";
            case ChannelTabs.VIDEOS:
                return "?type=video";
        }
        throw new UnsupportedTabException(tab);
    }

    @Override
    public String getId(final String url) throws ParsingException, UnsupportedOperationException {
        return Yiddish24ChannelLinkHandlerFactory.getInstance().getId(url);
    }

    @Override
    public String getUrl(final String id, final List<String> contentFilter, final String sortFilter)
            throws ParsingException, UnsupportedOperationException {
        final String baseUrl = Yiddish24ChannelLinkHandlerFactory
                .getInstance().getUrl(id, contentFilter, sortFilter);
        return baseUrl + getUrlSuffix(contentFilter.get(0));
    }

    @Override
    public boolean onAcceptUrl(final String url) throws ParsingException {
        return Yiddish24ChannelLinkHandlerFactory.getInstance().onAcceptUrl(url);
    }

    @Override
    public String[] getAvailableContentFilter() {
        return new String[]{
                ChannelTabs.TRACKS,
                ChannelTabs.VIDEOS,
        };
    }
}
