package com.ic2port.core.content;

/** Stable ids for the clean-room content registry. */
public enum Material {
    COPPER("copper"),
    TIN("tin"),
    LEAD("lead"),
    URANIUM("uranium"),
    RUBBER("rubber"),
    REFINED_IRON("refined_iron"),
    ADVANCED_ALLOY("advanced_alloy");

    private final String id;

    Material(String id) { this.id = id; }

    public String id() { return id; }
}
