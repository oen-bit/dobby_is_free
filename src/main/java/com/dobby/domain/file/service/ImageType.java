package com.dobby.domain.file.service;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Optional;
import java.util.Set;

/**
 * 파일 앞부분 바이트(매직 넘버)로 실제 이미지 형식을 판별.
 * 확장자·Content-Type 은 조작할 수 있으므로 믿지 않는다.
 */
enum ImageType {
    JPEG("image/jpeg", "jpg"),
    PNG("image/png", "png"),
    GIF("image/gif", "gif"),
    WEBP("image/webp", "webp"),
    HEIC("image/heic", "heic");

    private static final Set<String> HEIC_BRANDS = Set.of("heic", "heix", "hevc", "hevx", "mif1", "msf1", "heim", "heis");

    final String contentType;
    final String extension;

    ImageType(String contentType, String extension) {
        this.contentType = contentType;
        this.extension = extension;
    }

    static Optional<ImageType> detect(byte[] b) {
        if (b.length < 12) return Optional.empty();
        if ((b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) return Optional.of(JPEG);
        if (Arrays.equals(Arrays.copyOf(b, 8),
                new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A})) return Optional.of(PNG);
        if (ascii(b, 0, 4).equals("GIF8")) return Optional.of(GIF);
        if (ascii(b, 0, 4).equals("RIFF") && ascii(b, 8, 4).equals("WEBP")) return Optional.of(WEBP);
        if (ascii(b, 4, 4).equals("ftyp") && HEIC_BRANDS.contains(ascii(b, 8, 4))) return Optional.of(HEIC);
        return Optional.empty();
    }

    private static String ascii(byte[] b, int offset, int len) {
        return new String(b, offset, len, StandardCharsets.US_ASCII);
    }
}
