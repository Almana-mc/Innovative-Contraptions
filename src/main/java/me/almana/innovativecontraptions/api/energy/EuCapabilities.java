package me.almana.innovativecontraptions.api.energy;

import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.ItemCapability;
import net.neoforged.neoforge.transfer.access.ItemAccess;

public final class EuCapabilities {
    public static final BlockCapability<EuHandler, Direction> BLOCK = BlockCapability.createSided(
            Identifier.fromNamespaceAndPath("innovativecontraptions", "eu_handler"), EuHandler.class);
    public static final ItemCapability<EuItemHandler, ItemAccess> ITEM = ItemCapability.create(
            Identifier.fromNamespaceAndPath("innovativecontraptions", "eu_item_handler"), EuItemHandler.class, ItemAccess.class);

    private EuCapabilities() {
    }
}
