package com.example.domainmod.domain;

public enum DomainType {
    MALEVOLENT_SHRINE("malevolent_shrine", "Malevolent Shrine", "§4", 22, 400, 100, 600),
    UNLIMITED_VOID("unlimited_void", "Unlimited Void", "§b", 20, 360, 100, 600),
    CHIMERA_SHADOW_GARDEN("chimera_shadow_garden", "Chimera Shadow Garden", "§5", 18, 440, 85, 560);

    private final String id;
    private final String displayName;
    private final String colorCode;
    private final int radius;
    private final int durationTicks;
    private final int clashPower;
    private final int cooldownTicks;

    DomainType(String id, String displayName, String colorCode,
               int radius, int durationTicks, int clashPower, int cooldownTicks) {
        this.id = id;
        this.displayName = displayName;
        this.colorCode = colorCode;
        this.radius = radius;
        this.durationTicks = durationTicks;
        this.clashPower = clashPower;
        this.cooldownTicks = cooldownTicks;
    }

    public String getId() { return id; }
    public String getDisplayName() { return displayName; }
    public String getColorCode() { return colorCode; }
    public int getRadius() { return radius; }
    public int getDurationTicks() { return durationTicks; }
    public int getClashPower() { return clashPower; }
    public int getCooldownTicks() { return cooldownTicks; }
}
