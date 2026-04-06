package org.schabi.newpipe.extractor.services.yiddish24.linkHandler;

import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandlerFactory;

import java.util.List;

import static org.schabi.newpipe.extractor.services.yiddish24.extractors.Yiddish24ExtractorHelper.BASE_URL;

/**
 * Handles kiosk URLs for Yiddish24.
 * 9 main category kiosks (shown on main page) + 4 original kiosks (side menu).
 */
public final class Yiddish24KioskLinkHandlerFactory extends ListLinkHandlerFactory {

    // 4 original kiosks (side menu)
    public static final String KIOSK_LATEST = "Latest Updates";
    public static final String KIOSK_POPULAR = "Popular";
    public static final String KIOSK_STREAMS = "Live Music";
    public static final String KIOSK_VIDEO = "Video Podcast";

    public static final String LATEST_URL = BASE_URL + "/latestUpdates";
    public static final String POPULAR_URL = BASE_URL + "/popular";
    public static final String STREAMS_URL = BASE_URL + "/streams";
    public static final String VIDEO_URL = BASE_URL + "/video-podcast";

    // 9 main category kiosks
    public static final String KIOSK_NEWS = "נייעס";
    public static final String KIOSK_INTERVIEWS = "אינטערוויוס";
    public static final String KIOSK_ANALYSIS = "אנאליזן";
    public static final String KIOSK_VARIOUS = "פארשידענס";
    public static final String KIOSK_HEALTH = "געזונטהייט";
    public static final String KIOSK_BUSINESS = "ביזנעס";
    public static final String KIOSK_VIDEO_CAT = "ווידעא";
    public static final String KIOSK_MUSIC = "נגינה";
    public static final String KIOSK_TORAH = "תורה רובריק";

    public static final String NEWS_URL = BASE_URL + "/mainCategory/1";
    public static final String INTERVIEWS_URL = BASE_URL + "/mainCategory/4";
    public static final String ANALYSIS_URL = BASE_URL + "/mainCategory/19";
    public static final String VARIOUS_URL = BASE_URL + "/mainCategory/2";
    public static final String HEALTH_URL = BASE_URL + "/mainCategory/3";
    public static final String BUSINESS_URL = BASE_URL + "/mainCategory/5";
    public static final String VIDEO_CAT_URL = BASE_URL + "/mainCategory/8";
    public static final String MUSIC_URL = BASE_URL + "/mainCategory/7";
    public static final String TORAH_URL = BASE_URL + "/mainCategory/6";

    private static final Yiddish24KioskLinkHandlerFactory INSTANCE
            = new Yiddish24KioskLinkHandlerFactory();

    private Yiddish24KioskLinkHandlerFactory() {
    }

    public static Yiddish24KioskLinkHandlerFactory getInstance() {
        return INSTANCE;
    }

    @Override
    public String getId(final String url) throws ParsingException, UnsupportedOperationException {
        final String lowerUrl = url.toLowerCase();
        if (lowerUrl.contains("/latestupdates")) {
            return KIOSK_LATEST;
        } else if (lowerUrl.contains("/popular")) {
            return KIOSK_POPULAR;
        } else if (lowerUrl.contains("/streams")) {
            return KIOSK_STREAMS;
        } else if (lowerUrl.contains("/video-podcast")) {
            return KIOSK_VIDEO;
        } else if (lowerUrl.contains("/maincategory/")) {
            // Extract the numeric category ID properly to avoid
            // substring collisions (e.g. /maincategory/1 matching /maincategory/19)
            final int idx = lowerUrl.indexOf("/maincategory/") + 14;
            String numStr = lowerUrl.substring(idx);
            // Strip trailing non-digit chars (slash, query, fragment)
            final int end = numStr.length();
            int i = 0;
            while (i < end && Character.isDigit(numStr.charAt(i))) {
                i++;
            }
            numStr = numStr.substring(0, i);

            switch (numStr) {
                case "1":  return KIOSK_NEWS;
                case "4":  return KIOSK_INTERVIEWS;
                case "19": return KIOSK_ANALYSIS;
                case "2":  return KIOSK_VARIOUS;
                case "3":  return KIOSK_HEALTH;
                case "5":  return KIOSK_BUSINESS;
                case "8":  return KIOSK_VIDEO_CAT;
                case "7":  return KIOSK_MUSIC;
                case "6":  return KIOSK_TORAH;
                default:   break;
            }
        }
        throw new ParsingException("Could not identify kiosk from URL: " + url);
    }

    @Override
    public String getUrl(final String id, final List<String> contentFilter, final String sortFilter)
            throws ParsingException, UnsupportedOperationException {
        switch (id) {
            case KIOSK_LATEST:
                return LATEST_URL;
            case KIOSK_POPULAR:
                return POPULAR_URL;
            case KIOSK_STREAMS:
                return STREAMS_URL;
            case KIOSK_VIDEO:
                return VIDEO_URL;
            case KIOSK_NEWS:
                return NEWS_URL;
            case KIOSK_INTERVIEWS:
                return INTERVIEWS_URL;
            case KIOSK_ANALYSIS:
                return ANALYSIS_URL;
            case KIOSK_VARIOUS:
                return VARIOUS_URL;
            case KIOSK_HEALTH:
                return HEALTH_URL;
            case KIOSK_BUSINESS:
                return BUSINESS_URL;
            case KIOSK_VIDEO_CAT:
                return VIDEO_CAT_URL;
            case KIOSK_MUSIC:
                return MUSIC_URL;
            case KIOSK_TORAH:
                return TORAH_URL;
            default:
                throw new ParsingException("Unknown kiosk: " + id);
        }
    }

    @Override
    public boolean onAcceptUrl(final String url) {
        final String lowerUrl = url.toLowerCase();
        return lowerUrl.contains("yiddish24.com")
                && (lowerUrl.contains("/latestupdates")
                    || lowerUrl.contains("/popular")
                    || lowerUrl.contains("/streams")
                    || lowerUrl.contains("/video-podcast")
                    || lowerUrl.contains("/maincategory/"));
    }
}
