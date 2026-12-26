package ru.flags;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

import javax.imageio.ImageIO;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;

public class FlagScreen extends Screen {
    private final BlockPos pos;
    private EditBox w, h;
    private byte[] png = new byte[0];
    private String status = "Картинка не выбрана";

    FlagScreen(BlockPos pos) {
        super(Component.literal("Настройка флага"));
        this.pos = pos;
    }

    @Override protected void init() {
        var data = minecraft.level.getBlockEntity(pos) instanceof FlagEntity f ? f.data : Flags.FlagData.EMPTY;
        int x = width / 2, y = height / 2;
        w = addRenderableWidget(new EditBox(font, x - 55, y - 30, 50, 20, Component.literal("Ширина")));
        h = addRenderableWidget(new EditBox(font, x + 5, y - 30, 50, 20, Component.literal("Высота")));
        w.setValue("" + data.width());
        h.setValue("" + data.height());
        addRenderableWidget(Button.builder(Component.literal("Выбрать PNG"), b -> pick())
                .bounds(x - 75, y, 150, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Готово"), b -> {
            PacketDistributor.sendToServer(new Net.Upload(pos, number(w), number(h), png));
            onClose();
        }).bounds(x - 75, y + 24, 150, 20).build());
    }

    private static int number(EditBox box) {
        try { return Integer.parseInt(box.getValue().trim()); }
        catch (NumberFormatException e) { return 1; }
    }

    private void pick() {
        String path = TinyFileDialogs.tinyfd_openFileDialog("PNG", "", null, null, false);
        if (path == null) return;
        try {
            BufferedImage src = ImageIO.read(new File(path));
            var small = new BufferedImage(96, 64, BufferedImage.TYPE_INT_ARGB);
            var g = small.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(src, 0, 0, 96, 64, null);
            g.dispose();
            var out = new ByteArrayOutputStream();
            ImageIO.write(small, "png", out);
            png = out.toByteArray();
            status = new File(path).getName();
        } catch (Exception e) {
            status = "Не получилось прочитать файл";
        }
    }

    @Override public void render(GuiGraphics g, int mx, int my, float t) {
        super.render(g, mx, my, t);
        g.drawCenteredString(font, "Ширина и высота (1-8)", width / 2, height / 2 - 44, 0xFFFFFF);
        g.drawCenteredString(font, status, width / 2, height / 2 + 52, 0xAAAAAA);
    }
}
