package com.example.createletsrace;

import net.neoforged.neoforge.common.ModConfigSpec;

// An example config class. This is not required, but it's a good idea to have one to keep your config organized.
// Demonstrates how to use Neo's config APIs
public class Config {

        private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

        public static final ModConfigSpec.BooleanValue ENABLE_MULTIPLE_RACERS_PER_CLIENT = BUILDER
                .comment("Whether to allow multiple Racers per Client. (Experimental and prone to break with other mods)")
                .translation("createletsrace.configuration.multipleRacersPerClient")
                .define("enableMultipleRacersPerClient", false);

        static final ModConfigSpec SPEC = BUILDER.build();
}
