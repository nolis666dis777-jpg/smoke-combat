package com.smokearts;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import org.joml.Matrix4f;

/** The power wheel. Point at a slice, then click or let go of the wheel key. Scroll to change page. */
public class WheelScreen extends Screen {
    private static final String[] PAGE_NAMES = {"Attack", "Control", "Movement and Clones"};
    private static final Technique[][] PAGES = {
            {Technique.FIST, Technique.BLADES, Technique.BURST, Technique.SLAM},
            {Technique.GRAB, Technique.SCREEN, Technique.JAIL, Technique.WALL, Technique.SENSE},
            {Technique.RIDE, Technique.FLIGHT, Technique.SOLDIERS, Technique.CLOCK}};
    private static final int INNER = 36;
    private static final int OUTER = 110;
    private static int page;
    private int hovered = -1;

    public WheelScreen() {
        super(Component.literal("Smoke Combat"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static String shortName(Technique t) {
        String name = t.title.substring(t.title.indexOf(':') + 1).trim();
        return name.replace("Smoke ", "").replace("Smoky ", "");
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        graphics.fill(0, 0, width, height, 0x66000000);
        Technique[] slices = PAGES[page];
        int cx = width / 2;
        int cy = height / 2;
        double step = Math.PI * 2 / slices.length;
        double dx = mouseX - cx;
        double dy = mouseY - cy;
        hovered = -1;
        if (dx * dx + dy * dy > INNER * INNER) {
            double angle = Math.atan2(dy, dx) + Math.PI / 2 + step / 2; // 0 is the top slice
            hovered = (int) Math.floor(((angle % (Math.PI * 2)) + Math.PI * 2) % (Math.PI * 2) / step);
        }
        for (int i = 0; i < slices.length; i++) {
            double start = -Math.PI / 2 - step / 2 + step * i;
            int color = i == hovered ? 0xE05BC8E8 : slices[i].ordinal() == Payloads.technique ? 0xD0505868 : 0xC01A1D28;
            ring(graphics, cx, cy, INNER, OUTER, start + 0.01, start + step - 0.01, color);
            ring(graphics, cx, cy, OUTER, OUTER + 2, start, start + step, 0xFFC8CDDC);
        }
        for (int i = 0; i < slices.length; i++) {
            double mid = -Math.PI / 2 + step * i;
            int x = cx + (int) (Math.cos(mid) * 74);
            int y = cy + (int) (Math.sin(mid) * 74);
            boolean locked = Payloads.level < slices[i].level;
            graphics.drawCenteredString(font, shortName(slices[i]), x, y - 9, locked ? 0x777777 : 0xFFFFFF);
            graphics.drawCenteredString(font, locked ? "Lv " + slices[i].level : slices[i].cost + " smoke",
                    x, y + 2, 0x9AA3B8);
        }
        graphics.drawCenteredString(font, "< " + PAGE_NAMES[page] + " >", cx, cy + OUTER + 10, 0x5BC8E8);
        Technique shown = hovered >= 0 ? slices[hovered] : Technique.values()[Payloads.technique];
        graphics.drawCenteredString(font, shown.title, cx, cy - OUTER - 16, 0xFFFFFF);
        graphics.drawCenteredString(font, "Scroll: page", cx, cy + OUTER + 22, 0x9AA3B8);
    }

    private static void ring(GuiGraphics graphics, int cx, int cy, int from, int to,
                             double start, double end, int color) {
        VertexConsumer buffer = graphics.bufferSource().getBuffer(RenderType.gui());
        Matrix4f matrix = graphics.pose().last().pose();
        int parts = 16;
        for (int i = 0; i < parts; i++) {
            double a = start + (end - start) * i / parts;
            double b = start + (end - start) * (i + 1) / parts;
            corner(buffer, matrix, cx, cy, to, a, color);
            corner(buffer, matrix, cx, cy, from, a, color);
            corner(buffer, matrix, cx, cy, from, b, color);
            corner(buffer, matrix, cx, cy, to, b, color);
        }
        graphics.flush();
    }

    private static void corner(VertexConsumer buffer, Matrix4f matrix, int cx, int cy,
                               int radius, double angle, int color) {
        buffer.addVertex(matrix, (float) (cx + Math.cos(angle) * radius),
                (float) (cy + Math.sin(angle) * radius), 0).setColor(color);
    }

    private void choose() {
        if (hovered >= 0) ClientControls.send(Powers.SELECT, PAGES[page][hovered].ordinal());
        onClose();
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        choose();
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        page = Math.floorMod(page - (int) Math.signum(scrollY), PAGES.length);
        return true;
    }

    @Override
    public boolean keyReleased(int key, int scan, int modifiers) {
        if (ClientControls.WHEEL.matches(key, scan) && hovered >= 0) {
            choose();
            return true;
        }
        return super.keyReleased(key, scan, modifiers);
    }
}
