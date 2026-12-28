package com.smokearts;

public enum Technique {
    FIST("Smoke Fist", 10, 20, 1),
    SCREEN("Smoke Screen", 20, 100, 1),
    WALL("Smoke Wall", 25, 60, 2),
    RIDE("Smoke Ride", 15, 30, 2),
    JAIL("Smoky Jail", 35, 200, 5),
    SOLDIERS("Deep Purple: Smoke Clones", 100, 300, 6),
    BLADES("Black Smoke: Kunai", 15, 30, 1),
    SENSE("Black Smoke: Sense", 10, 100, 3),
    CLOCK("Smoke Clock", 100, 600, 8),
    GRAB("Smoke Grab", 5, 0, 1),
    BURST("Smoke Burst", 10, 0, 2),
    SLAM("Smoke Slam", 25, 0, 3),
    FLIGHT("Flying Nimbus", 10, 0, 4);

    public final String title;
    public final int cost;
    public final int cooldown;
    public final int level;

    Technique(String title, int cost, int cooldown, int level) {
        this.title = title;
        this.cost = cost;
        this.cooldown = cooldown;
        this.level = level;
    }
}
