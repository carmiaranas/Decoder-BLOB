package com.example.decoder;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.zip.GZIPInputStream;

/**
 * Example PeopleSoft decoder strategy.
 * This implementation attempts common transforms people use:
 * - Base64 decoding (if input appears to be base64)
 * - GZIP decompression (if decoded bytes start with GZIP magic)
 * If nothing applies, it returns the original bytes.
 */
public class PeopleSoftDecoder implements DecoderStrategy {

    @Override
    public byte[] decode(byte[] input) {
        if (input == null) return new byte[0];

        // Try base64 first
        byte[] maybeBase64 = tryBase64Decode(input);
        if (maybeBase64 != null) {
            byte[] maybeGunzip = tryGunzip(maybeBase64);
            if (maybeGunzip != null) return maybeGunzip;
            return maybeBase64;
        }

        // Not base64 — maybe raw gzip
        byte[] maybeGunzip = tryGunzip(input);
        if (maybeGunzip != null) return maybeGunzip;

        // fallback: return original
        return input;
    }

    private byte[] tryBase64Decode(byte[] input) {
        String s = new String(input).trim();
        // quick heuristic: base64 only contains A-Za-z0-9+/= and has length >= 4
        if (s.length() < 4) return null;
        if (!s.matches("^[A-Za-z0-9+/=\\r\\n]+$")) return null;
        try {
            return Base64.getMimeDecoder().decode(s);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private byte[] tryGunzip(byte[] bytes) {
        if (bytes.length < 2) return null;
        // GZIP magic
        if ((bytes[0] & 0xff) != 0x1f || (bytes[1] & 0xff) != 0x8b) return null;
        try (ByteArrayInputStream bais = new ByteArrayInputStream(bytes);
             GZIPInputStream gzis = new GZIPInputStream(bais);
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int r;
            while ((r = gzis.read(buffer)) != -1) {
                baos.write(buffer, 0, r);
            }
            return baos.toByteArray();
        } catch (IOException e) {
            return null;
        }
    }
}
