package ru.flags;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class ClientFlags {
    static final ResourceLocation BLANK = ResourceLocation.withDefaultNamespace("textures/block/white_wool.png");
    private static final Map<String, ResourceLocation> TEXTURES = new HashMap<>();
    private static final Set<String> ASKED = new HashSet<>();

    static void openScreen(BlockPos pos) { Minecraft.getInstance().setScreen(new FlagScreen(pos)); }

    static ResourceLocation texture(String id) {
        if (id.isEmpty()) return BLANK;
        ResourceLocation t = TEXTURES.get(id);
        if (t != null) return t;
        if (Minecraft.getInstance().getConnection() != null && ASKED.add(id))
            PacketDistributor.sendToServer(new Net.Ask(id));
        return BLANK;
    }

    static void receive(String id, byte[] png) {
        try {
            var location = ResourceLocation.fromNamespaceAndPath(Flags.ID, "dynamic/" + id);
            Minecraft.getInstance().getTextureManager().register(location, new DynamicTexture(NativeImage.read(png)));
            TEXTURES.put(id, location);
        } catch (Exception ignored) {
        }
    }
}
