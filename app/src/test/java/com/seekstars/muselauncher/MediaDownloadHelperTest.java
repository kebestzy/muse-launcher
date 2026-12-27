package com.seekstars.muselauncher;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.net.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class MediaDownloadHelperTest {

    @Test
    public void imageDownload_routesToPicturesMuse() {
        MediaDownloadHelper.Destination d = MediaDownloadHelper.resolveDestination(
                "blob:https://muse.ai/12345",
                "attachment; filename=\"poster.png\"",
                "image/png",
                "Muse_test");
        assertEquals(MediaDownloadHelper.Category.IMAGE, d.category);
        assertEquals("Pictures/Muse", d.relativePath);
        assertEquals("image/png", d.mimeType);
        assertEquals("poster.png", d.fileName);
    }

    @Test
    public void videoDownload_routesToMoviesMuse() {
        MediaDownloadHelper.Destination d = MediaDownloadHelper.resolveDestination(
                "https://cdn.example.com/media/clip.mp4?token=abc",
                null,
                "application/octet-stream",
                "Muse_test");
        assertEquals(MediaDownloadHelper.Category.VIDEO, d.category);
        assertEquals("Movies/Muse", d.relativePath);
        assertEquals("video/mp4", d.mimeType);
        assertEquals("clip.mp4", d.fileName);
    }

    @Test
    public void documentAndSvg_routeToDownloadMuse() {
        MediaDownloadHelper.Destination pdf = MediaDownloadHelper.resolveDestination(
                "https://muse.ai/export",
                "attachment; filename*=UTF-8''%E6%8A%A5%E5%91%8A.pdf",
                "application/pdf",
                "Muse_test");
        assertEquals(MediaDownloadHelper.Category.DOWNLOAD, pdf.category);
        assertEquals("Download/Muse", pdf.relativePath);
        assertEquals("报告.pdf", pdf.fileName);

        MediaDownloadHelper.Destination svg = MediaDownloadHelper.resolveDestination(
                "blob:https://muse.ai/svg1",
                "attachment; filename=\"chart.svg\"",
                "image/svg+xml",
                "Muse_test");
        assertEquals(MediaDownloadHelper.Category.DOWNLOAD, svg.category);
        assertEquals("Download/Muse", svg.relativePath);
        assertEquals("chart.svg", svg.fileName);
    }

    @Test
    public void blobWithoutFilename_usesExplicitFallbackStemAndMimeExtension() {
        MediaDownloadHelper.Destination d = MediaDownloadHelper.resolveDestination(
                "blob:https://muse.ai/abcdef-1234",
                null,
                "video/mp4; codecs=avc1",
                "Muse_20261122_190000");
        assertEquals(MediaDownloadHelper.Category.VIDEO, d.category);
        assertEquals("Movies/Muse", d.relativePath);
        assertEquals("Muse_20261122_190000.mp4", d.fileName);
    }

    @Test
    public void blobWithoutNameHint_usesGenericFallbackInsteadOfTimestamp() {
        MediaDownloadHelper.Destination d = MediaDownloadHelper.resolveDestination(
                "blob:https://muse.ai/abcdef-1234",
                null,
                "video/mp4; codecs=avc1",
                null);
        assertEquals("video/mp4", d.mimeType);
        assertEquals("Download.mp4", d.fileName);
    }

    @Test
    public void pageDownloadAttributeHint_preservesUnicodeSpacesApostropheAndExtension() {
        String hint = "attachment; filename*=UTF-8''Laporan%20Budi%27s%20v2.xlsx";
        String preferred = MediaDownloadHelper.preferNamedDisposition(hint, null);
        MediaDownloadHelper.Destination d = MediaDownloadHelper.resolveDestination(
                "blob:https://muse.ai/123", preferred, "application/octet-stream", null);
        assertEquals("Laporan Budi's v2.xlsx", d.fileName);
        assertEquals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", d.mimeType);
        assertEquals("Download/Muse", d.relativePath);

        MediaDownloadHelper.Destination noExt = MediaDownloadHelper.resolveDestination(
                "blob:https://muse.ai/456",
                "attachment; filename*=UTF-8''Laporan%20Final",
                "application/pdf", null);
        assertEquals("Laporan Final.pdf", noExt.fileName);
    }

    @Test
    public void responseFilename_winsOnlyWhenItActuallyNamesAFile() {
        assertEquals("attachment; filename=server.mp4",
                MediaDownloadHelper.preferNamedDisposition(
                        "attachment; filename=server.mp4", "attachment; filename=page.mp4"));
        assertEquals("attachment; filename=page.mp4",
                MediaDownloadHelper.preferNamedDisposition(
                        "inline", "attachment; filename=page.mp4"));
        assertEquals("attachment; filename=page.mp4",
                MediaDownloadHelper.preferNamedDisposition(null, "attachment; filename=page.mp4"));
        assertEquals("attachment; filename=page.mp4",
                MediaDownloadHelper.preferNamedDisposition(
                        "attachment; filename=download", "attachment; filename=page.mp4"));
        MediaDownloadHelper.Destination d = MediaDownloadHelper.resolveDestination(
                "blob:https://muse.ai/789",
                "attachment; filename*=UTF-8''Final%20Report.csv",
                "application/octet-stream", null);
        assertEquals("Final Report.csv", d.fileName);
        assertEquals("text/csv", d.mimeType);
    }

    @Test
    public void extractsFilenameFromSignedQueryDataUrlAndEncodedPath() {
        MediaDownloadHelper.Destination signed = MediaDownloadHelper.resolveDestination(
                "https://cdn.example/file?response-content-disposition=attachment%3B%20filename%3D%22Laporan%20Akhir.pdf%22&X-Amz-Signature=abc",
                null, "application/pdf", null);
        assertEquals("Laporan Akhir.pdf", signed.fileName);

        MediaDownloadHelper.Destination query = MediaDownloadHelper.resolveDestination(
                "https://cdn.example/export?token=abc&filename=Laporan%20Q2.xlsx",
                null, "application/octet-stream", null);
        assertEquals("Laporan Q2.xlsx", query.fileName);

        MediaDownloadHelper.Destination ambiguous = MediaDownloadHelper.resolveDestination(
                "https://cdn.example/get?name=generated-image&mime=image%2Fpng",
                null, "image/png", null);
        assertEquals("Download.png", ambiguous.fileName);

        MediaDownloadHelper.Destination plus = MediaDownloadHelper.resolveDestination(
                "https://cdn.example/files/Laporan%20Budi+2026.pdf?token=abc",
                null, "application/pdf", null);
        assertEquals("Laporan Budi+2026.pdf", plus.fileName);

        MediaDownloadHelper.Destination traversal = MediaDownloadHelper.resolveDestination(
                "https://cdn.example/files/..%2F..%2Fevil.pdf",
                null, "application/pdf", null);
        assertEquals("evil.pdf", traversal.fileName);

        MediaDownloadHelper.Destination data = MediaDownloadHelper.resolveDestination(
                "data:text/plain;name=Laporan%20Final.txt;base64,aGVsbG8%3D",
                null, "text/plain", null);
        assertEquals("Laporan Final.txt", data.fileName);
    }

    @Test
    public void longFilename_isCappedByUtf8BytesAndKeepsExtension() {
        StringBuilder stem = new StringBuilder();
        for (int i = 0; i < 100; i++) stem.append("\u6587");
        String hint = "attachment; filename*=UTF-8''" + stem + ".pdf";
        MediaDownloadHelper.Destination d = MediaDownloadHelper.resolveDestination(
                "https://muse.ai/export", hint, "application/pdf", null);
        assertTrue(d.fileName.endsWith(".pdf"));
        assertTrue(d.fileName.getBytes(StandardCharsets.UTF_8).length <= 255);
    }

    @Test
    public void downloadNameLookupScript_quotesUrlAndHandlesMissingBridge() {
        String script = MediaDownloadHelper.buildDownloadNameLookupScript(
                "blob:https://muse.ai/a'b\n");
        assertTrue(script.contains("__museTakeDownloadName"));
        assertTrue(script.contains("a\\'b\\n"));
        assertTrue(MediaDownloadHelper.buildRevokeObjectUrlGuardScript()
                .contains("HTMLAnchorElement.prototype.click"));
        assertTrue(MediaDownloadHelper.buildRevokeObjectUrlGuardScript()
                .contains("Response.prototype.blob"));
    }

    @Test
    public void sanitizeFilename_stripsTraversalAndFixesBinExtension() {
        MediaDownloadHelper.Destination d = MediaDownloadHelper.resolveDestination(
                "https://muse.ai/dl",
                "attachment; filename=\"../../evil/photo.bin\"",
                "image/jpeg",
                "Muse_test");
        assertEquals("photo.jpg", d.fileName);
        assertEquals(MediaDownloadHelper.Category.IMAGE, d.category);
    }

    @Test
    public void parseDataUrl_decodesBase64AndPlain() {
        byte[] raw = new byte[]{1, 2, 3, 4, 5};
        String b64 = Base64.getEncoder().encodeToString(raw);
        MediaDownloadHelper.DataUrlPayload p1 = MediaDownloadHelper.parseDataUrl("data:image/png;base64," + b64);
        assertNotNull(p1);
        assertEquals("image/png", p1.mimeType);
        assertArrayEquals(raw, p1.bytes);

        MediaDownloadHelper.DataUrlPayload p2 = MediaDownloadHelper.parseDataUrl("data:text/plain,hello%20world");
        assertNotNull(p2);
        assertEquals("text/plain", p2.mimeType);
        assertEquals("hello world", new String(p2.bytes, StandardCharsets.UTF_8));

        assertNull(MediaDownloadHelper.parseDataUrl("https://muse.ai/"));
    }

    @Test
    public void parseProxy_handlesHttpAndSocksWithAuth() {
        MediaDownloadHelper.ProxySpec http = MediaDownloadHelper.parseProxy("http://u1:p%401@1.2.3.4:3129");
        assertNotNull(http);
        assertEquals(Proxy.Type.HTTP, http.type);
        assertEquals("1.2.3.4", http.host);
        assertEquals(3129, http.port);
        assertEquals("u1", http.user);
        assertEquals("p@1", http.pass);

        MediaDownloadHelper.ProxySpec socks = MediaDownloadHelper.parseProxy("socks5://127.0.0.1:1080");
        assertNotNull(socks);
        assertEquals(Proxy.Type.SOCKS, socks.type);
        assertEquals("127.0.0.1", socks.host);
        assertEquals(1080, socks.port);
        assertNull(socks.user);

        MediaDownloadHelper.ProxySpec bare = MediaDownloadHelper.parseProxy("127.0.0.1:7890");
        assertNotNull(bare);
        assertEquals(Proxy.Type.HTTP, bare.type);
        assertEquals(7890, bare.port);

        assertNull(MediaDownloadHelper.parseProxy(""));
        assertNull(MediaDownloadHelper.parseProxy(null));
        assertTrue(MediaDownloadHelper.buildRevokeObjectUrlGuardScript().contains("revokeObjectURL"));
    }

    @Test
    public void formatTreeUriDisplay_andPrimaryRelativePath() {
        String dl = "content://com.android.externalstorage.documents/tree/primary%3ADownload%2FMyMuse";
        assertEquals("Download/MyMuse", MediaDownloadHelper.formatTreeUriDisplay(dl));
        assertEquals("Download/MyMuse", MediaDownloadHelper.formatTreeUriDisplay(dl, LocaleHelper.LANG_ID));
        assertEquals("Download/MyMuse", MediaDownloadHelper.extractPrimaryRelativePath(dl));

        String root = "content://com.android.externalstorage.documents/tree/primary%3A";
        assertEquals("Internal storage root", MediaDownloadHelper.formatTreeUriDisplay(root));
        assertEquals("内部存储根目录", MediaDownloadHelper.formatTreeUriDisplay(root, LocaleHelper.LANG_ZH));
        assertEquals("Akar penyimpanan internal", MediaDownloadHelper.formatTreeUriDisplay(root, LocaleHelper.LANG_ID));
        assertEquals("", MediaDownloadHelper.extractPrimaryRelativePath(root));

        String sd = "content://com.android.externalstorage.documents/tree/1234-ABCD%3AMuseFiles";
        assertEquals("External storage/MuseFiles", MediaDownloadHelper.formatTreeUriDisplay(sd));
        assertEquals("外置存储/MuseFiles", MediaDownloadHelper.formatTreeUriDisplay(sd, LocaleHelper.LANG_ZH));
        assertEquals("Penyimpanan eksternal/MuseFiles", MediaDownloadHelper.formatTreeUriDisplay(sd, LocaleHelper.LANG_ID));
        assertNull(MediaDownloadHelper.extractPrimaryRelativePath(sd));

        String sdRoot = "content://com.android.externalstorage.documents/tree/1234-ABCD%3A";
        assertEquals("External storage (1234-ABCD)", MediaDownloadHelper.formatTreeUriDisplay(sdRoot));
        assertEquals("Penyimpanan eksternal (1234-ABCD)", MediaDownloadHelper.formatTreeUriDisplay(sdRoot, LocaleHelper.LANG_ID));

        assertEquals("", MediaDownloadHelper.formatTreeUriDisplay(""));
        assertEquals("", MediaDownloadHelper.formatTreeUriDisplay(null));
    }

    @Test
    public void formatBytes_andProgressPercent() {
        assertEquals("0 B", MediaDownloadHelper.formatBytes(-5));
        assertEquals("512 B", MediaDownloadHelper.formatBytes(512));
        assertEquals("240 KB", MediaDownloadHelper.formatBytes(240L * 1024L));
        assertEquals("12.5 MB", MediaDownloadHelper.formatBytes((long) (12.5 * 1024 * 1024)));
        assertEquals("1.50 GB", MediaDownloadHelper.formatBytes((long) (1.5 * 1024 * 1024 * 1024)));

        assertEquals(-1, MediaDownloadHelper.computeProgressPercent(100, 0));
        assertEquals(0, MediaDownloadHelper.computeProgressPercent(0, 1000));
        assertEquals(50, MediaDownloadHelper.computeProgressPercent(500, 1000));
        assertEquals(100, MediaDownloadHelper.computeProgressPercent(1200, 1000));

        String script = MediaDownloadHelper.buildWebFetchDownloadScript("tok1", "blob:https://muse.ai/1");
        assertTrue(script.contains("isCancelled"));
        assertTrue(script.contains("getReader"));
    }
}
