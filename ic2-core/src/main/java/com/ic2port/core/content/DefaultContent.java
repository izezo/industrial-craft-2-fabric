package com.ic2port.core.content;

import java.util.Arrays;

/**
 * The portable baseline catalog shared by every adapter.
 *
 * <p>Adapters may expose a subset while a profile is being measured, but they
 * use these stable ids and metadata once an entry is enabled. The values are
 * deliberately local port defaults until a reference installation supplies a
 * measured golden value.</p>
 */
public final class DefaultContent {
    private DefaultContent() { }

    public static ContentCatalog catalog() {
        return new ContentCatalog(Arrays.asList(
                block("generator", 64, 0, 1),
                block("cable", 64, 0, 0),
                block("storage", 64, 0, 1),
                block("ore_processor", 64, 0, 1),
                block("macerator", 64, 0, 1),
                block("compressor", 64, 0, 1),
                block("extractor", 64, 0, 1),
                item("copper_ingot", 64), item("tin_ingot", 64),
                item("lead_ingot", 64), item("refined_iron", 64),
                item("uranium_ingot", 64), item("rubber", 64),
                item("copper_dust", 64), item("tin_dust", 64),
                item("lead_dust", 64), item("iron_dust", 64),
                item("machine_casing", 64), item("copper_cable", 64),
                item("insulated_copper_cable", 64), item("battery", 16),
                item("empty_cell", 64), item("plate_copper", 64),
                item("plate_tin", 64), item("plate_iron", 64)));
    }

    private static ContentDefinition block(String id, int stack, int mining, int light) {
        return new ContentDefinition("ic2port:" + id, ContentDefinition.Kind.BLOCK,
                stack, 0, mining, light);
    }

    private static ContentDefinition item(String id, int stack) {
        return new ContentDefinition("ic2port:" + id, ContentDefinition.Kind.ITEM,
                stack, 0, 0, 0);
    }
}
