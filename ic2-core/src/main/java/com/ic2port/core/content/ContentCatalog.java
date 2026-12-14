package com.ic2port.core.content;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Immutable registry contract shared by all Minecraft adapters. */
public final class ContentCatalog {
    private final Map<String, ContentDefinition> entries;

    public ContentCatalog(List<ContentDefinition> definitions) {
        if (definitions == null) throw new NullPointerException("definitions are required");
        Map<String, ContentDefinition> copy = new LinkedHashMap<String, ContentDefinition>();
        for (ContentDefinition definition : definitions) {
            if (definition == null) throw new IllegalArgumentException("definitions must not contain null");
            if (copy.put(definition.id(), definition) != null) {
                throw new IllegalArgumentException("duplicate content id: " + definition.id());
            }
        }
        entries = Collections.unmodifiableMap(copy);
    }

    public ContentDefinition find(String id) { return id == null ? null : entries.get(id); }
    public int size() { return entries.size(); }
    public List<ContentDefinition> all() {
        return Collections.unmodifiableList(new ArrayList<ContentDefinition>(entries.values()));
    }
}
