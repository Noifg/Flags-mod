package ru.flags;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;

public class Net {
    static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> type(String name) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(Flags.ID, name));
    }

    record Upload(BlockPos pos, int width, int height, byte[] png) implements CustomPacketPayload {
        static final Type<Upload> TYPE = Net.type("upload");
        static final StreamCodec<ByteBuf, Upload> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Upload::pos, ByteBufCodecs.VAR_INT, Upload::width,
                ByteBufCodecs.VAR_INT, Upload::height, ByteBufCodecs.BYTE_ARRAY, Upload::png, Upload::new);
        public Type<Upload> type() { return TYPE; }
    }
    record Ask(String id) implements CustomPacketPayload {
        static final Type<Ask> TYPE = Net.type("ask");
        static final StreamCodec<ByteBuf, Ask> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Ask::id, Ask::new);
        public Type<Ask> type() { return TYPE; }
    }
    record Image(String id, byte[] png) implements CustomPacketPayload {
        static final Type<Image> TYPE = Net.type("image");
        static final StreamCodec<ByteBuf, Image> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Image::id, ByteBufCodecs.BYTE_ARRAY, Image::png, Image::new);
        public Type<Image> type() { return TYPE; }
    }

    static void register(RegisterPayloadHandlersEvent e) {
        var r = e.registrar("1");
        r.playToServer(Upload.TYPE, Upload.CODEC, Net::upload);
        r.playToServer(Ask.TYPE, Ask.CODEC, Net::ask);
        r.playToClient(Image.TYPE, Image.CODEC, (p, c) -> ClientFlags.receive(p.id(), p.png()));
    }

    static Path file(ServerPlayer player, String id) {
        return player.server.getWorldPath(LevelResource.ROOT).resolve("flags").resolve(id + ".png");
    }

    static boolean valid(byte[] png) {
        if (png.length < 24 || png.length > 30000) return false;
        ByteBuffer b = ByteBuffer.wrap(png);
        if (b.getLong(0) != 0x89504E470D0A1A0AL) return false;
        int w = b.getInt(16), h = b.getInt(20);
        return w > 0 && w <= 96 && h > 0 && h <= 64;
    }

    static void upload(Upload p, IPayloadContext c) {
        ServerPlayer player = (ServerPlayer) c.player();
        if (!player.canInteractWithBlock(p.pos(), 4) || !player.level().mayInteract(player, p.pos())) return;
        if (!(player.level().getBlockEntity(p.pos()) instanceof FlagEntity flag)) return;
        String id = flag.data.image();
        if (valid(p.png())) {
            try {
                id = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(p.png()));
                Path f = file(player, id);
                Files.createDirectories(f.getParent());
                Files.write(f, p.png());
            } catch (Exception ex) {
                return;
            }
        }
        flag.set(new Flags.FlagData(id, Math.clamp(p.width(), 1, 8), Math.clamp(p.height(), 1, 8)));
    }

    static void ask(Ask p, IPayloadContext c) {
        if (!p.id().matches("[0-9a-f]{40}")) return;
        ServerPlayer player = (ServerPlayer) c.player();
        try {
            PacketDistributor.sendToPlayer(player, new Image(p.id(), Files.readAllBytes(file(player, p.id()))));
        } catch (Exception ignored) {
        }
    }
}
