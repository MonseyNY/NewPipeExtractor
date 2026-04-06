package org.schabi.newpipe.extractor.services.yiddish24.extractors;

import org.jsoup.nodes.Element;
import org.schabi.newpipe.extractor.Image;
import org.schabi.newpipe.extractor.channel.ChannelInfoItemExtractor;
import org.schabi.newpipe.extractor.exceptions.ParsingException;

import javax.annotation.Nonnull;
import java.util.List;

import static org.schabi.newpipe.extractor.services.yiddish24.extractors.Yiddish24ExtractorHelper.BASE_URL;
import static org.schabi.newpipe.extractor.services.yiddish24.extractors.Yiddish24ExtractorHelper.getImagesFromUrl;

/**
 * Extracts channel (subcategory) info from a Yiddish24 sub-item HTML element.
 * These appear in the navigation as li.sub-item elements.
 */
public class Yiddish24ChannelInfoItemExtractor implements ChannelInfoItemExtractor {

    private final Element element;

    public Yiddish24ChannelInfoItemExtractor(final Element element) {
        this.element = element;
    }

    @Override
    public String getName() throws ParsingException {
        final Element subtitle = element.selectFirst(".item_subtitle");
        if (subtitle != null && !subtitle.text().isEmpty()) {
            return subtitle.text();
        }
        final Element title = element.selectFirst(".item_title");
        if (title != null && !title.text().isEmpty()) {
            return title.text();
        }
        throw new ParsingException("Could not extract subcategory name");
    }

    @Override
    public String getUrl() throws ParsingException {
        final Element link = element.selectFirst("a[href]");
        if (link != null) {
            final String href = link.attr("href");
            if (href.startsWith("http")) {
                return href;
            }
            return BASE_URL + href;
        }
        throw new ParsingException("Could not extract subcategory URL");
    }

    @Nonnull
    @Override
    public List<Image> getThumbnails() throws ParsingException {
        final Element img = element.selectFirst("img.item_img");
        if (img != null) {
            final String src = img.attr("src");
            if (!src.isEmpty()) {
                return getImagesFromUrl(src);
            }
        }
        return List.of();
    }

    @Override
    public String getDescription() throws ParsingException {
        return "";
    }

    @Override
    public long getSubscriberCount() throws ParsingException {
        return -1;
    }

    @Override
    public long getStreamCount() throws ParsingException {
        return -1;
    }

    @Override
    public boolean isVerified() throws ParsingException {
        return false;
    }
}
