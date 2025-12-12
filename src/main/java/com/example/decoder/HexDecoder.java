package com.example.decoder;

/**
 * Simple hex decoder strategy. Expects input to be ASCII hex (optionally with spaces/newlines).
 * Converts pairs of hex characters into bytes. If input is not valid hex, returns original bytes.
 */
public class HexDecoder implements DecoderStrategy {

    @Override
    public byte[] decode(byte[] input) {
        if (input == null) return new byte[0];
        String s = new String(input).trim().replaceAll("\\s+", "");
        if (s.length() == 0) return new byte[0];
        // If length is odd or contains non-hex, bail out
        if ((s.length() % 2) != 0 || !s.matches("^[0-9A-Fa-f]+$")) {
            return input;
        }
        byte[] out = new byte[s.length() / 2];
        try {
            for (int i = 0; i < out.length; i++) {
                int hi = Character.digit(s.charAt(i * 2), 16);
                int lo = Character.digit(s.charAt(i * 2 + 1), 16);
                if (hi == -1 || lo == -1) return input;
                out[i] = (byte) ((hi << 4) + lo);
            }
            return out;
        } catch (Exception e) {
            return input;
        }
    }
}
