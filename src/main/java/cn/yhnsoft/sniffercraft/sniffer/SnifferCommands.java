package cn.yhnsoft.sniffercraft.sniffer;

import cn.yhnsoft.sniffercraft.SnifferCraft;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.sniffer.Sniffer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Debug commands for creating sniffer eggs and sniffers with chosen inherited traits. */
@Mod.EventBusSubscriber(modid = SnifferCraft.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SnifferCommands {
    private SnifferCommands() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("sniffercraft")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("egg")
                        .then(Commands.argument("yield", traitArgument())
                                .then(Commands.argument("production", traitArgument())
                                        .then(Commands.argument("growth", traitArgument())
                                                .executes(context -> giveEgg(
                                                        context.getSource(),
                                                        IntegerArgumentType.getInteger(context, "yield"),
                                                        IntegerArgumentType.getInteger(context, "production"),
                                                        IntegerArgumentType.getInteger(context, "growth")))))))
                .then(Commands.literal("sniffer")
                        .then(Commands.argument("yield", traitArgument())
                                .then(Commands.argument("production", traitArgument())
                                        .then(Commands.argument("growth", traitArgument())
                                                .executes(context -> spawnSniffer(
                                                        context.getSource(),
                                                        IntegerArgumentType.getInteger(context, "yield"),
                                                        IntegerArgumentType.getInteger(context, "production"),
                                                        IntegerArgumentType.getInteger(context, "growth"))))))));
    }

    private static IntegerArgumentType traitArgument() {
        return IntegerArgumentType.integer(1, 10_000);
    }

    private static int giveEgg(CommandSourceStack source, int yield, int production, int growth)
            throws CommandSyntaxException {
        var player = source.getPlayerOrException();
        SnifferStats stats = new SnifferStats(yield, production, growth);
        ItemStack egg = new ItemStack(Items.SNIFFER_EGG);
        stats.writeToItem(egg);
        if (!player.getInventory().add(egg)) {
            player.drop(egg, false);
        }
        source.sendSuccess(() -> Component.translatable(
                "commands.sniffercraft.egg.given", stats.yield(), stats.productionSpeed(), stats.growthSpeed()), true);
        return 1;
    }

    private static int spawnSniffer(CommandSourceStack source, int yield, int production, int growth)
            throws CommandSyntaxException {
        var player = source.getPlayerOrException();
        Sniffer sniffer = EntityType.SNIFFER.create(player.level());
        if (sniffer == null) {
            return 0;
        }
        sniffer.moveTo(player.getX() + player.getLookAngle().x * 2,
                player.getY(), player.getZ() + player.getLookAngle().z * 2,
                player.getYRot(), 0);
        SnifferStats stats = new SnifferStats(yield, production, growth);
        stats.writeToEntity(sniffer);
        if (!player.level().addFreshEntity(sniffer)) {
            return 0;
        }
        source.sendSuccess(() -> Component.translatable(
                "commands.sniffercraft.sniffer.spawned", stats.yield(), stats.productionSpeed(), stats.growthSpeed()), true);
        return 1;
    }
}
