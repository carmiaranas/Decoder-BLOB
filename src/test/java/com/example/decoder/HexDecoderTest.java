package com.example.decoder;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

public class HexDecoderTest {

    @Test
    public void decodesSimpleHexPairs() {
        HexDecoder d = new HexDecoder();
        byte[] input = "48656c6c6f20576f726c64".getBytes(); // "Hello World"
        byte[] out = d.decode(input);
        assertArrayEquals("Hello World".getBytes(), out);
    }

    @Test
    public void ignoresNonHexInputReturnsOriginal() {
        HexDecoder d = new HexDecoder();
        byte[] input = "this-is-not-hex".getBytes();
        byte[] out = d.decode(input);
        // For invalid hex, decoder should return the original bytes (not a new transformed value)
        // It may either return the same array or a new array with same contents; allow either.
        if (out != input) {
            assertArrayEquals(input, out);
        } else {
            assertSame(input, out);
        }
    }
}
