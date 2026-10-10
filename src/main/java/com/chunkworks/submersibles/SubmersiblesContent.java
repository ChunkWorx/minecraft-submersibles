/*
 * Submersibles - a submarine protocol, layered on Vanilla Wheels.
 * Copyright (C) 2026 Rusty Shackleford and nfx
 *
 * This program is free software: you can redistribute it and/or modify it
 * under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or (at your
 * option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT
 * ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE. See the GNU Affero General Public License
 * for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
package com.chunkworks.submersibles;

import com.chunkworks.submersibles.api.Submersibles;
import com.chunkworks.vanillawheels.ModContent;
import com.chunkworks.vanillawheels.api.VanillaWheels;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Every game object the protocol registers: the entity type that makes its submarines, the torpedo,
 * the Torpedo Tube and the torpedo item, the component a packed submarine keeps its fit-out in, the
 * fit-out's menu, and its creative tab. The submarine type's own size is a placeholder: a vehicle sizes itself from
 * its profile, as every Vanilla Wheels vehicle does.
 */
public final class SubmersiblesContent {
    private SubmersiblesContent() {}

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Submersibles.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Submersibles.MOD_ID);
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, Submersibles.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Submersibles.MOD_ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Submersibles.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Submersibles.MOD_ID);

    /** Every submarine: which one, its Vanilla Wheels profile says; how it dives, its submarine profile. */
    public static final DeferredHolder<EntityType<?>, EntityType<Submarine>> SUBMARINE = ENTITIES.register("submarine",
            () -> EntityType.Builder.<Submarine>of(Submarine::new, MobCategory.MISC)
                    .sized(1.5f, 1.0f)
                    .clientTrackingRange(12)
                    .updateInterval(2)
                    .build("submarine"));

    /** A torpedo under way. */
    public static final DeferredHolder<EntityType<?>, EntityType<Torpedo>> TORPEDO = ENTITIES.register("torpedo",
            () -> EntityType.Builder.<Torpedo>of(Torpedo::new, MobCategory.MISC)
                    .sized(0.4f, 0.4f)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build("torpedo"));

    /** A packed submarine's fit-out: its upgrade slots, its weapon slots and its paint slot, in that order. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> FITTED = COMPONENTS.register("fitted",
            () -> DataComponentType.<ItemContainerContents>builder().persistent(ItemContainerContents.CODEC)
                    .networkSynchronized(ItemContainerContents.STREAM_CODEC).cacheEncoding().build());

    /** The Torpedo Tube: fitted in a weapon slot, it fires torpedoes from the hold (D-0003). */
    public static final DeferredItem<Item> TORPEDO_TUBE = ITEMS.registerSimpleItem("torpedo_tube", new Item.Properties().stacksTo(1));

    /** A torpedo, a tube's round, carried in the hold. */
    public static final DeferredItem<Item> TORPEDO_ITEM = ITEMS.registerSimpleItem("torpedo", new Item.Properties().stacksTo(16));

    /** The fit-out: a submarine's upgrade, weapon and paint slots, opened with a crouching click on its hull. */
    public static final DeferredHolder<MenuType<?>, MenuType<FitOutMenu>> FIT_OUT = MENUS.register("fit_out",
            () -> IMenuTypeExtension.create(FitOutMenu::new));

    /** A tube firing: an underwater whoosh, cut from a CC0 recording (devtools/art/sounds/SOURCES.md). */
    public static final DeferredHolder<SoundEvent, SoundEvent> TORPEDO_LAUNCH = SOUNDS.register("torpedo_launch",
            () -> SoundEvent.createVariableRangeEvent(Submersibles.id("torpedo_launch")));

    /** effects: registers everything on {@code modBus} */
    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        COMPONENTS.register(modBus);
        MENUS.register(modBus);
        SOUNDS.register(modBus);
        TABS.register(modBus);
    }

    /**
     * The protocol's own creative tab (Rusty, 2026-10-10: a pane for every mod with recipes): every
     * submarine and its chassis, then the tube and the torpedo. Vanilla Wheels leaves the submarines
     * out of its own (its D-0034).
     */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> CREATIVE_TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.submersibles"))
            .icon(() -> TORPEDO_ITEM.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                List<ResourceLocation> subs = parameters.holders().lookupOrThrow(VanillaWheels.VEHICLES).listElements()
                        .map(holder -> holder.key().location())
                        .filter(id -> Submersibles.submarine(parameters.holders(), id).isPresent())
                        .sorted(Comparator.comparing(ResourceLocation::toString)).toList();
                subs.forEach(id -> output.accept(ModContent.vehicleStack(id)));
                subs.forEach(id -> output.accept(ModContent.chassisStack(id)));
                output.accept(TORPEDO_TUBE.get());
                output.accept(TORPEDO_ITEM.get());
            })
            .build());

    /** The tube and the torpedo in Combat too. */
    static void buildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(TORPEDO_TUBE);
            event.accept(TORPEDO_ITEM);
        }
    }
}
