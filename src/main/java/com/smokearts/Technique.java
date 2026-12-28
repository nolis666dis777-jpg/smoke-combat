package com.smokearts;

public enum Technique {
    FIST("Smoke Fist", 10, 20),
    SCREEN("Smoke Screen", 20, 100),
    WALL("Smoke Wall", 25, 60),
    RIDE("Smoke Ride", 15, 30),
    JAIL("Smoky Jail", 35, 200),
    SOLDIERS("Deep Purple: Smoke Soldiers", 50, 300);

    public final String title;
    public final int cost;
    public final int cooldown;

    Technique(String title, int cost, int cooldown) {
        this.title = title;
        this.cost = cost;
        this.cooldown = cooldown;
    }
}
