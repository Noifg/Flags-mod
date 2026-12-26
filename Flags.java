package ru.flags;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.*;

@Mod(Flags.ID)
public class Flags {
    public static final String ID = "flags";

    public record FlagData(String image, int width, int height) {
        public static final FlagData EMPTY = new FlagData("", 2, 1);
        static final Codec<FlagData> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("image").forGetter(FlagData::image),
                Codec.INT.fieldOf("width").forGetter(FlagData::width),
                Codec.INT.fieldOf("height").forGetter(FlagData::height)).apply(i, FlagData::new));
        static final StreamCodec<io.netty.buffer.ByteBuf, FlagData> STREAM = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, FlagData::image,
                ByteBufCodecs.VAR_INT, FlagData::width,
                ByteBufCodecs.VAR_INT, FlagData::height, FlagData::new);
    }

    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);
    static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, ID);

    public static final DeferredBlock<FlagBlock> BLOCK = BLOCKS.register("flag",
            () -> new FlagBlock(BlockBehaviour.Properties.of().strength(1f).noOcclusion()));
    public static final DeferredItem<BlockItem> ITEM = ITEMS.registerSimpleBlockItem(BLOCK);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FlagEntity>> ENTITY = ENTITIES.register("flag",
            () -> BlockEntityType.Builder.of(FlagEntity::new, BLOCK.get()).build(null));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<FlagData>> DATA = COMPONENTS.register("flag",
            () -> DataComponentType.<FlagData>builder().persistent(FlagData.CODEC).networkSynchronized(FlagData.STREAM).build());

    public Flags(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        COMPONENTS.register(bus);
        bus.addListener(Net::register);
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) e.accept(ITEM.get());
        });
    }
}
