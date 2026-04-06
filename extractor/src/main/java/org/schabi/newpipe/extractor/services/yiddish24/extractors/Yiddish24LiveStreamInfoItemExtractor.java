package org.schabi.newpipe.extractor.services.yiddish24.extractors;

import org.jsoup.nodes.Element;
import org.schabi.newpipe.extractor.Image;
import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.localization.DateWrapper;
import org.schabi.newpipe.extractor.stream.StreamInfoItemExtractor;
import org.schabi.newpipe.extractor.stream.StreamType;

import java.util.List;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import static org.schabi.newpipe.extractor.services.yiddish24.extractors.Yiddish24ExtractorHelper.getImagesFromUrl;

/**
 * Extracts live music stream info from the Yiddish24 streams page.
 * Each stream element has a base64-encoded URL in data-stream attribute.
 */
public class Yiddish24LiveStreamInfoItemExtractor implements StreamInfoItemExtractor {

    private final Element element;
    private final String streamUrl;

    public Yiddish24LiveStreamInfoItemExtractor(final Element element) {
        this.element = element;
        // Decode the base64 stream URL
        final String base64Url = element.attr("data-stream");
        this.streamUrl = Yiddish24ExtractorHelper.decodeStreamUrl(base64Url);
    }

    @Override
    public String getName() throws ParsingException {
        // Use data-stream_title attribute (e.g. "אלגעמיינע קאלעקשאן")
        final String streamTitle = element.attr("data-stream_title");
        if (!streamTitle.isEmpty()) {
            return streamTitle;
        }
        // Try data-stream-name (base64 URL-encoded)
        final String streamName = element.attr("data-stream-name");
        if (!streamName.isEmpty()) {
            try {
                return java.net.URLDecoder.decode(
                        new String(java.util.Base64.getDecoder().decode(streamName)),
                        "UTF-8");
            } catch (final Exception e) {
                // ignore
            }
        }
        // Fallback: stream ID
        final String streamId = streamUrl.replaceAll("https?://music2?\\.y24\\.app/?", "")
                .split("[/?]")[0];
        return "Yiddish24 Music Stream " + streamId;
    }

    @Override
    public String getUrl() throws ParsingException {
        return streamUrl;
    }

    @Nonnull
    @Override
    public List<Image> getThumbnails() throws ParsingException {
        // Use data-thumb attribute
        final String thumb = element.attr("data-thumb");
        if (!thumb.isEmpty()) {
            return getImagesFromUrl(thumb);
        }
        // Try to find a thumbnail image element
        final Element img = element.selectFirst("img");
        if (img != null) {
            final String src = img.attr("src");
            if (!src.isEmpty()) {
                return getImagesFromUrl(src);
            }
        }
        return List.of();
    }

    @Override
    public StreamType getStreamType() {
        return StreamType.AUDIO_LIVE_STREAM;
    }

    @Override
    public boolean isAd() {
        return false;
    }

    @Override
    public long getDuration() {
        return -1;
    }

    @Override
    public long getViewCount() {
        return -1;
    }

    @Override
    public String getUploaderName() {
        return "Yiddish24";
    }

    @Override
    public String getUploaderUrl() {
        return Yiddish24ExtractorHelper.BASE_URL;
    }

    @Nonnull
    @Override
    public List<Image> getUploaderAvatars() {
        return List.of();
    }

    @Override
    public boolean isUploaderVerified() {
        return false;
    }

    @Nullable
    @Override
    public String getTextualUploadDate() {
        return null;
    }

    @Nullable
    @Override
    public DateWrapper getUploadDate() {
        return null;
    }
}
