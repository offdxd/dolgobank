
package ru.dazz.dolgobank;

import com.mojang.brigadier.arguments.LongArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.common.MinecraftForge;

import java.util.List;
import java.util.Map;

@Mod(Dolgobank.MODID)
public class Dolgobank {
    public static final String MODID = "dolgobank";
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, MODID);

    public static final RegistryObject<Item> PHONE = ITEMS.register("phone",
            () -> new PhoneItem(new Item.Properties().stacksTo(1)));

    public Dolgobank() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new ServerEvents());
    }

    public static long balance(Player player) {
        return Math.max(0, player.getPersistentData().getLong("DolgobankBalance"));
    }
    public static long debt(Player player) {
        return Math.max(0, player.getPersistentData().getLong("DolgobankDebt"));
    }
    public static void setBalance(Player player, long value) {
        player.getPersistentData().putLong("DolgobankBalance", Math.max(0, value));
    }
    public static void setDebt(Player player, long value) {
        player.getPersistentData().putLong("DolgobankDebt", Math.max(0, value));
    }
    public static String rubles(long value) {
        return String.format("%,d ₽", value).replace(',', ' ');
    }

    public static class PhoneItem extends Item {
        public PhoneItem(Properties properties) { super(properties); }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide && player instanceof ServerPlayer sp) {
                sp.sendSystemMessage(Component.literal("┌──── ТЕЛЕФОН ────┐").withStyle(ChatFormatting.GOLD));
                sp.sendSystemMessage(Component.literal("Баланс: " + rubles(balance(player))).withStyle(ChatFormatting.GREEN));
                sp.sendSystemMessage(Component.literal("Долг: " + rubles(debt(player))).withStyle(ChatFormatting.RED));
                sp.sendSystemMessage(Component.literal("Покупка недвижимости и ипотека будут доступны через городские точки обслуживания.")
                        .withStyle(ChatFormatting.GRAY));
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
    }

    public static class ServerEvents {
        @SubscribeEvent
        public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
            if (!(event.getEntity() instanceof ServerPlayer player)) return;
            if (!player.getPersistentData().getBoolean("DolgobankInitialized")) {
                setBalance(player, 0);
                setDebt(player, 0);
                player.getPersistentData().putBoolean("DolgobankInitialized", true);
                player.getInventory().add(new ItemStack(PHONE.get()));
            }
        }

        @SubscribeEvent
        public void onCommands(RegisterCommandsEvent event) {
            event.getDispatcher().register(Commands.literal("life")
                .then(Commands.literal("balance").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    ctx.getSource().sendSuccess(() -> Component.literal(
                        "Баланс: " + rubles(balance(p)) + " | Долг: " + rubles(debt(p))), false);
                    return 1;
                }))
                .then(Commands.literal("setbalance")
                    .requires(src -> src.hasPermission(2))
                    .then(Commands.argument("amount", LongArgumentType.longArg(0))
                    .executes(ctx -> {
                        ServerPlayer p = ctx.getSource().getPlayerOrException();
                        setBalance(p, LongArgumentType.getLong(ctx, "amount"));
                        ctx.getSource().sendSuccess(() -> Component.literal("Баланс обновлён."), true);
                        return 1;
                    })))
                .then(Commands.literal("adddebt")
                    .requires(src -> src.hasPermission(2))
                    .then(Commands.argument("amount", LongArgumentType.longArg(0))
                    .executes(ctx -> {
                        ServerPlayer p = ctx.getSource().getPlayerOrException();
                        long amount = LongArgumentType.getLong(ctx, "amount");
                        setDebt(p, debt(p) + amount);
                        ctx.getSource().sendSuccess(() -> Component.literal("Задолженность обновлена."), true);
                        return 1;
                    })))
                .then(Commands.literal("givephone")
                    .requires(src -> src.hasPermission(2))
                    .executes(ctx -> {
                        ServerPlayer p = ctx.getSource().getPlayerOrException();
                        p.getInventory().add(new ItemStack(PHONE.get()));
                        ctx.getSource().sendSuccess(() -> Component.literal("Телефон выдан."), true);
                        return 1;
                    }))
            );
        }

        @SubscribeEvent
        public void onTooltip(ItemTooltipEvent event) {
            ItemStack stack = event.getItemStack();
            long unit = itemPrice(stack);
            if (unit > 0) {
                long total = unit * stack.getCount();
                event.getToolTip().add(Component.literal("Стоимость: " + rubles(total))
                        .withStyle(ChatFormatting.GOLD));
            }
        }

        private long itemPrice(ItemStack stack) {
            if (stack.isEmpty()) return 0;
            String id = ForgeRegistries.ITEMS.getKey(stack.getItem()).getPath();
            return switch (id) {
                case "diamond" -> 15000;
                case "netherite_ingot" -> 85000;
                case "gold_ingot" -> 3000;
                case "iron_ingot" -> 800;
                case "emerald" -> 9000;
                case "diamond_sword" -> 35000;
                case "golden_apple" -> 12000;
                case "enchanted_golden_apple" -> 90000;
                case "ancient_debris" -> 45000;
                case "copper_ingot" -> 250;
                case "coal" -> 120;
                case "lapis_lazuli" -> 350;
                case "redstone" -> 180;
                default -> 0;
            };
        }
    }
}
