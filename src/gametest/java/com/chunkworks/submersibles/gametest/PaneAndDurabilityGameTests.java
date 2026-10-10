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
package com.chunkworks.submersibles.gametest;

import com.chunkworks.submersibles.Submarine;
import com.chunkworks.submersibles.SubmersiblesContent;
import com.chunkworks.submersibles.api.Submersibles;
import com.chunkworks.vanillawheels.ModContent;
import com.chunkworks.vanillawheels.domain.Condition;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * A submarine's durability is its Vanilla Wheels profile's (that protocol's D-0034), scaled by the
 * fit-out; and the protocol's own creative tab. The box submarine's profile names 2.
 * Partitions. A blow: on a bare hull (divided by the profile's 2), on a reinforced one (by 4, and
 * the readout says half the wear). The tabs: this protocol's lists the submarines, their chassis,
 * the tube and the torpedo; Vanilla Wheels' leaves the submarines out.
 */
@GameTestHolder(Submersibles.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PaneAndDurabilityGameTests {

    public PaneAndDurabilityGameTests() {}

    @GameTest(template = "tank", timeoutTicks = 40)
    public void aBlowIsDividedByTheProfilesDurabilityAndTheFitOuts(GameTestHelper helper) {
        Rigs.dry(helper);
        Submarine plain = Rigs.sub(helper, 6.5, 2, 6.5, 0.0f, true);
        Submarine reinforced = Rigs.sub(helper, 6.5, 2, 17.5, 0.0f, true);
        reinforced.fitOut().setItem(reinforced.upgradeSlot(0), new ItemStack(Items.IRON_BLOCK));
        helper.assertValueEqual(plain.profile().durability(), 2.0, "the box submarine's profile");
        Zombie zombie = EntityType.ZOMBIE.create(helper.getLevel());
        helper.assertTrue(zombie != null, "a zombie");
        plain.hurt(helper.getLevel().damageSources().mobAttack(zombie), 1.0f);
        reinforced.hurt(helper.getLevel().damageSources().mobAttack(zombie), 1.0f);
        helper.assertValueEqual(plain.condition(), Condition.MAX - 1000, "a point's 2000, halved by the profile");
        helper.assertValueEqual(reinforced.condition(), Condition.MAX - 500, "and halved again by the stand-in Hull Reinforcement");
        helper.assertValueEqual(reinforced.wearShare(), 0.5, "the readout's half the wear");
        helper.succeed();
    }

    @GameTest(template = "tank", timeoutTicks = 20)
    public void theSubmarinesAreInThisProtocolsTabAndNotInVanillaWheels(GameTestHelper helper) {
        CreativeModeTab.ItemDisplayParameters params = new CreativeModeTab.ItemDisplayParameters(
                helper.getLevel().enabledFeatures(), true, helper.getLevel().registryAccess());
        CreativeModeTab ours = SubmersiblesContent.CREATIVE_TAB.get();
        ours.buildContents(params);
        helper.assertTrue(vehicles(ours, false).contains(Rigs.BOX_SUB), "the box submarine: " + vehicles(ours, false));
        helper.assertTrue(vehicles(ours, true).contains(Rigs.BOX_SUB), "and its chassis");
        helper.assertTrue(ours.getDisplayItems().stream().anyMatch(s -> s.is(SubmersiblesContent.TORPEDO_TUBE.get())), "the tube");
        helper.assertTrue(ours.getDisplayItems().stream().anyMatch(s -> s.is(SubmersiblesContent.TORPEDO_ITEM.get())), "the torpedo");
        CreativeModeTab wheels = ModContent.CREATIVE_TAB.get();
        wheels.buildContents(params);
        helper.assertTrue(!vehicles(wheels, false).contains(Rigs.BOX_SUB), "not in Vanilla Wheels': " + vehicles(wheels, false));
        helper.assertTrue(wheels.getDisplayItems().stream().noneMatch(s -> s.is(SubmersiblesContent.TORPEDO_TUBE.get())), "nor the tube");
        helper.succeed();
    }

    /** effects: the profiles of the vehicle items (or the chassis) {@code tab} lists */
    private static Set<ResourceLocation> vehicles(CreativeModeTab tab, boolean chassis) {
        return tab.getDisplayItems().stream()
                .filter(s -> s.is(chassis ? ModContent.CHASSIS.get() : ModContent.VEHICLE_ITEM.get()))
                .map(s -> s.get(ModContent.VEHICLE.get())).collect(Collectors.toSet());
    }
}
