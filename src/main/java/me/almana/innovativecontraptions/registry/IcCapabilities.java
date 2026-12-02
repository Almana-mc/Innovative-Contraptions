package me.almana.innovativecontraptions.registry;

import me.almana.innovativecontraptions.api.energy.EuCapabilities;
import me.almana.innovativecontraptions.content.energy.storage.ElectricalBlockEntity;
import me.almana.innovativecontraptions.content.energy.debug.CreativeSourceBlockEntity;
import me.almana.innovativecontraptions.content.energy.debug.EnergyStorageBlockEntity;
import me.almana.innovativecontraptions.content.machine.MaceratorBlockEntity;
import me.almana.innovativecontraptions.content.fluid.FluidCellContents;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;
import me.almana.innovativecontraptions.content.generator.GeneratorBlockEntity;
import me.almana.innovativecontraptions.content.generator.SolarPanelBlockEntity;
import me.almana.innovativecontraptions.content.generator.GeothermalGeneratorBlockEntity;
import me.almana.innovativecontraptions.content.generator.KineticGeneratorBlockEntity;
import me.almana.innovativecontraptions.content.generator.WaterMillBlockEntity;
import me.almana.innovativecontraptions.content.generator.WindmillBlockEntity;
import me.almana.innovativecontraptions.content.energy.BatteryItem;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

public final class IcCapabilities {
    public static void register(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(EuCapabilities.BLOCK, ICBlockEntities.ELECTRICAL.get(), ElectricalBlockEntity::euHandler);
        event.registerBlockEntity(Capabilities.Item.BLOCK, ICBlockEntities.ELECTRICAL.get(), WorldlyContainerWrapper::new);
        event.registerItem(Capabilities.Fluid.ITEM, (stack, access) -> new FluidCellContents(access),
                ICItems.EMPTY_CELL.get(), ICItems.WATER_CELL.get(), ICItems.LAVA_CELL.get());
        event.registerItem(EuCapabilities.ITEM, (stack, access) -> ((BatteryItem) stack.getItem()).euHandler(access),
                BuiltInRegistries.ITEM.stream().filter(item -> item instanceof BatteryItem).toArray(Item[]::new));
        event.registerBlockEntity(Capabilities.Item.BLOCK, ICBlockEntities.MACERATOR.get(), WorldlyContainerWrapper::new);
        event.registerBlockEntity(
                EuCapabilities.BLOCK,
                ICBlockEntities.GENERATOR.get(),
                (GeneratorBlockEntity be, Direction side) -> be
        );
        event.registerBlockEntity(
                EuCapabilities.BLOCK,
                ICBlockEntities.SOLAR_PANEL.get(),
                (SolarPanelBlockEntity be, Direction side) -> be
        );
        event.registerBlockEntity(
                EuCapabilities.BLOCK,
                ICBlockEntities.WATER_MILL.get(),
                (WaterMillBlockEntity be, Direction side) -> be
        );
        event.registerBlockEntity(
                EuCapabilities.BLOCK,
                ICBlockEntities.WINDMILL.get(),
                (WindmillBlockEntity be, Direction side) -> be
        );
        event.registerBlockEntity(
                EuCapabilities.BLOCK,
                ICBlockEntities.GEOTHERMAL_GENERATOR.get(),
                (GeothermalGeneratorBlockEntity be, Direction side) -> be
        );
        event.registerBlockEntity(
                EuCapabilities.BLOCK,
                ICBlockEntities.KINETIC_GENERATOR.get(),
                (KineticGeneratorBlockEntity be, Direction side) -> be
        );
        event.registerBlockEntity(
                EuCapabilities.BLOCK,
                ICBlockEntities.CREATIVE_SOURCE.get(),
                (CreativeSourceBlockEntity be, Direction side) -> be
        );
        event.registerBlockEntity(
                EuCapabilities.BLOCK,
                ICBlockEntities.ENERGY_STORAGE.get(),
                (EnergyStorageBlockEntity be, Direction side) -> be.buffer()
        );
        event.registerBlockEntity(
                EuCapabilities.BLOCK,
                ICBlockEntities.MACERATOR.get(),
                (MaceratorBlockEntity be, Direction side) -> be
        );
    }

    private IcCapabilities() {
    }
}
