package com.smokearts;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Locale;

/** Skill tree. Light lines are unlocked, black lines are locked, yellow is your selected power. */
public class SkillTreeScreen extends Screen {
    private static final int W = 320, H = 216, HALF = 11;

    private record Node(Technique power, int x, int y) { }

    private static final Node[] NODES = {
            new Node(Technique.FIST, 60, 48), new Node(Technique.BURST, 60, 96), new Node(Technique.SLAM, 60, 144),
            new Node(Technique.BLADES, 110, 48), new Node(Technique.RIDE, 110, 96), new Node(Technique.FLIGHT, 110, 144),
            new Node(Technique.GRAB, 170, 48), new Node(Technique.JAIL, 170, 96), new Node(Technique.SOLDIERS, 170, 144),
            new Node(Technique.SCREEN, 260, 48), new Node(Technique.WALL, 230, 96), new Node(Technique.SENSE, 290, 96),
            new Node(Technique.CLOCK, 230, 190)};
    // parent, child (positions in NODES)
    private static final int[][] LINKS = {{0, 1}, {1, 2}, {3, 4}, {4, 5}, {6, 7}, {7, 8},
            {9, 10}, {9, 11}, {8, 12}, {11, 12}};

    private int ticks;
    private Node hovered;

    public SkillTreeScreen() {
        super(Component.literal("Smoke Combat"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        ClientControls.send(Powers.TREE, 0);
    }

    @Override
    public void tick() {
        if (++ticks % 20 == 0) ClientControls.send(Powers.TREE, 0);
    }

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return (height - H) / 2;
    }

    private static boolean open(Technique t) {
        return Payloads.level > 0 && Payloads.level >= t.level;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        int l = left(), t = top();
        g.fill(0, 0, width, height, 0x99000000);
        g.fillGradient(l, t, l + W, t + H, 0xFF5C5A50, 0xFF3C3A34);
        g.fill(l, t + 24, l + W, t + 25, 0xFF2A221C);
        g.fill(l, t, l + 28, t + H, 0xFF33291F);
        tab(g, l + 4, t + 4, "blades", true);
        tab(g, l + 4, t + 30, "screen", false); // opens the power wheel

        g.drawString(font, title, l + 34, t + 8, 0xFFFFFF);
        g.fill(l + 186, t + 9, l + 192, t + 15, 0xFF4A7BE0);
        g.drawString(font, "Lv " + Payloads.level, l + 196, t + 8, 0xFFFFFF);
        g.fill(l + 238, t + 9, l + 244, t + 15, 0xFF4CD04C);
        String xp = Payloads.level >= Progress.MAX_LEVEL ? "MAX" : Payloads.xp % 150 + " / 150";
        g.drawString(font, xp, l + 248, t + 8, 0xFFFFFF);

        for (int[] link : LINKS) {
            Node from = NODES[link[0]];
            Node to = NODES[link[1]];
            int color = open(to.power()) ? 0xFFE6E2D2 : 0xFF0C0C0C;
            int bend = t + to.y() - (to.power() == Technique.CLOCK ? 20 : 24);
            vertical(g, l + from.x(), t + from.y() + HALF, bend, color);
            g.fill(Math.min(l + from.x(), l + to.x()), bend, Math.max(l + from.x(), l + to.x()) + 2, bend + 2, color);
            vertical(g, l + to.x(), bend, t + to.y() - HALF, color);
        }

        hovered = null;
        for (Node node : NODES) {
            Technique power = node.power();
            int x = l + node.x(), y = t + node.y();
            boolean open = open(power);
            int border = open && power.ordinal() == Payloads.technique ? 0xFFF2E03C
                    : open ? 0xFFB9B6A8 : 0xFF0C0C0C;
            g.fill(x - HALF, y - HALF, x + HALF, y + HALF, border);
            g.fill(x - HALF + 2, y - HALF + 2, x + HALF - 2, y + HALF - 2, 0xFF26231F);
            g.blit(icon(power.name().toLowerCase(Locale.ROOT)), x - 8, y - 8, 0, 0, 16, 16, 16, 16);
            if (!open) g.fill(x - 8, y - 8, x + 8, y + 8, 0xA0100F0D);
            // badge: the level that unlocks it
            g.fill(x + 5, y + 4, x + 15, y + 14, 0xFFB9B6A8);
            g.fill(x + 6, y + 5, x + 14, y + 13, 0xFF111111);
            g.drawCenteredString(font, String.valueOf(power.level), x + 10, y + 5, 0xFFFFFF);
            if (Math.abs(mouseX - x) <= HALF && Math.abs(mouseY - y) <= HALF) hovered = node;
        }
        g.drawString(font, "Lv 10: Logia Body (50% dodge)", l + 34, t + H - 11,
                Payloads.level >= Progress.MAX_LEVEL ? 0xF2E03C : 0x777777);
        if (hovered != null) tooltip(g, hovered.power(), mouseX, mouseY);
    }

    private static void vertical(GuiGraphics g, int x, int from, int to, int color) {
        g.fill(x, Math.min(from, to), x + 2, Math.max(from, to) + 2, color);
    }

    private static ResourceLocation icon(String name) {
        return ResourceLocation.fromNamespaceAndPath(SmokeMod.MODID, "textures/gui/skill/" + name + ".png");
    }

    private void tab(GuiGraphics g, int x, int y, String name, boolean active) {
        g.fill(x, y, x + 20, y + 20, active ? 0xFFB9B6A8 : 0xFF17120E);
        g.fill(x + 1, y + 1, x + 19, y + 19, 0xFF4A443C);
        g.blit(icon(name), x + 2, y + 2, 0, 0, 16, 16, 16, 16);
    }

    private void tooltip(GuiGraphics g, Technique power, int mouseX, int mouseY) {
        int uses = power.ordinal() < Payloads.uses.size() ? Payloads.uses.get(power.ordinal()) : 0;
        String next = Progress.rank(uses) >= 5 ? "Max rank" : (15 - uses % 15) + " more uses to rank up";
        g.renderComponentTooltip(font, List.of(
                Component.literal(power.title),
                Component.literal(about(power)),
                Component.literal(open(power) ? "Rank " + Progress.rank(uses) + "/5, click to select"
                        : "Unlocks at level " + power.level),
                Component.literal("Cost: " + power.cost + " smoke, used " + uses + " times"),
                Component.literal(next)), mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (hovered != null && open(hovered.power())) {
            ClientControls.send(Powers.SELECT, hovered.power().ordinal());
            return true;
        }
        if (mx >= left() + 4 && mx < left() + 24 && my >= top() + 30 && my < top() + 50 && Payloads.level > 0) {
            minecraft.setScreen(new WheelScreen());
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    private static String about(Technique t) {
        return switch (t) {
            case FIST -> "Ranged smoke punch";
            case SCREEN -> "Hide yourself and blind foes";
            case WALL -> "Raise a solid smoke wall";
            case RIDE -> "Launch where you look";
            case JAIL -> "Cage your target";
            case SOLDIERS -> "4 clones of you";
            case BLADES -> "Cone of hardened smoke blades";
            case SENSE -> "Outline nearby creatures";
            case CLOCK -> "Clones and a choking clock";
            case GRAB -> "Lift and throw a creature";
            case BURST -> "Charged blast";
            case SLAM -> "Lift and slam enemies";
            case FLIGHT -> "Ride a smoke cloud";
        };
    }
}
