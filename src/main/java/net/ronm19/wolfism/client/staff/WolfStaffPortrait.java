package net.ronm19.wolfism.client.staff;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Front-facing portraits sampled from the wolf models' existing adult UVs. */
final class WolfStaffPortrait {
    private WolfStaffPortrait() {}

    static void draw(GuiGraphicsExtractor graphics, Identifier species, int x, int y, int size) {
        String kind = species.getPath();
        Identifier texture = Identifier.fromNamespaceAndPath(species.getNamespace(), "textures/entity/wolf/" + kind + ".png");
        int scale = Math.max(1, size / 10);
        int ox = x + (size - 6 * scale) / 2, oy = y + (size - 8 * scale) / 2 + 2 * scale;
        int height = 32, faceU = 4, faceV = 4, leftU = 17, leftV = 15, rightU = 17, rightV = 15, noseU = 4, noseV = 14;
        switch (kind) {
            case "angel_wolf" -> { height = 64; faceU = 28; faceV = 46; leftU = rightU = 25; leftV = rightV = 37; noseU = 48; noseV = 4; }
            case "bee_wolf" -> { height = 64; faceU = 28; faceV = 29; leftU = rightU = 9; leftV = rightV = 36; noseU = 4; noseV = 32; }
            case "demon_wolf" -> { height = 64; faceU = 28; faceV = 17; leftU = rightU = 31; leftV = rightV = 11; noseU = 28; noseV = 27; }
            case "phantom_wolf", "raven_wolf" -> { height = 64; faceU = 28; faceV = 46; leftU = rightU = 25; leftV = 34; rightV = 37; noseU = 48; noseV = 4; }
            default -> { }
        }
        part(graphics, texture, height, leftU, leftV, 2, 2, ox, oy - 2 * scale, scale);
        part(graphics, texture, height, rightU, rightV, 2, 2, ox + 4 * scale, oy - 2 * scale, scale);
        part(graphics, texture, height, faceU, faceV, 6, 6, ox, oy, scale);
        part(graphics, texture, height, noseU, noseV, 3, 3, ox + Math.round(1.5f * scale), oy + 3 * scale, scale);
        if (kind.equals("demon_wolf")) {
            for (float offset : new float[]{0.4f, 4.4f}) {
                int hx = ox + Math.round(offset * scale);
                part(graphics, texture, height, 33, 37, 1, 2, hx, oy - 2 * scale, scale);
                part(graphics, texture, height, 34, 35, 1, 1, hx, oy, scale);
            }
        } else if (kind.equals("bee_wolf")) {
            part(graphics, texture, height, 41, 3, 1, 2, ox + 5 * scale, oy - Math.round(0.7f * scale), scale);
            part(graphics, texture, height, 41, 8, 1, 2, ox + scale, oy - Math.round(0.7f * scale), scale);
        }
    }

    private static void part(GuiGraphicsExtractor graphics, Identifier texture, int textureHeight,
            int u, int v, int width, int height, int x, int y, int scale) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v,
                width * scale, height * scale, width, height, 64, textureHeight);
    }
}
