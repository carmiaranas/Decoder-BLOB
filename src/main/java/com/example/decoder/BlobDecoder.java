package com.example.decoder;

import java.util.HashMap;
import java.util.Map;

public class BlobDecoder {
    private final Map<String, DecoderStrategy> strategies = new HashMap<>();

    public BlobDecoder() {
        // register built-in strategies
        register("peoplesoft", new PeopleSoftDecoder());
        register("identity", input -> input);
    }

    public void register(String name, DecoderStrategy strategy) {
        strategies.put(name.toLowerCase(), strategy);
    }

    public DecoderStrategy getStrategy(String name) {
        if (name == null) return strategies.get("peoplesoft");
        return strategies.getOrDefault(name.toLowerCase(), strategies.get("peoplesoft"));
    }
}
