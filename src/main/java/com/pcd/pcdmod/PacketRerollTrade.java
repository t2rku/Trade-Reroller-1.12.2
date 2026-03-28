package com.pcd.pcdmod;

import io.netty.buffer.Unpooled;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.IMerchant;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.ContainerMerchant;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.server.SPacketCustomPayload;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.reflect.Field;
import java.util.Random;

public class PacketRerollTrade implements IMessage {

    public PacketRerollTrade() {}

    @Override public void fromBytes(ByteBuf buf) {}
    @Override public void toBytes(ByteBuf buf) {}

    public static class Handler implements IMessageHandler<PacketRerollTrade, IMessage> {

        private static final double MAX_DISTANCE_SQ = 16.0 * 16.0;

        @Override
        public IMessage onMessage(PacketRerollTrade message, MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().player;

            player.getServerWorld().addScheduledTask(() -> {
                if (!(player.openContainer instanceof ContainerMerchant)) return;

                ContainerMerchant container = (ContainerMerchant) player.openContainer;

                try {
                    // 1. Resolve merchant
                    IMerchant merchant = (IMerchant) ReflectionHelper
                            .findField(ContainerMerchant.class, "merchant", "field_75178_e")
                            .get(container);

                    if (!(merchant instanceof EntityVillager)) return;
                    EntityVillager villager = (EntityVillager) merchant;

                    // 2. Distance check
                    if (player.getDistanceSq(villager.posX, villager.posY, villager.posZ) > MAX_DISTANCE_SQ) {
                        player.sendStatusMessage(new TextComponentString(TextFormatting.RED + "Too far away!"), true);
                        return;
                    }

                    // 3. Block reroll if the villager has already been traded with.
                    //    We check every trade in the recipe list — if any has a non-zero
                    //    use count it means the player has traded with this villager before.
                    MerchantRecipeList currentRecipes = villager.getRecipes(player);
                    if (currentRecipes != null) {
                        for (int i = 0; i < currentRecipes.size(); i++) {
                            MerchantRecipe recipe = currentRecipes.get(i);
                            if (recipe.getToolUses() > 0) {
                                player.sendStatusMessage(new TextComponentString(
                                    TextFormatting.RED + "Cannot reroll a villager you have traded with!"), true);
                                return;
                            }
                        }
                    }

                    // 4. Read careerId and careerLevel — never modify careerId
                    Field careerIdField = ReflectionHelper.findField(EntityVillager.class, "careerId", "field_175563_bv");
                    careerIdField.setAccessible(true);
                    int careerId = careerIdField.getInt(villager);

                    Field careerLevelField = ReflectionHelper.findField(EntityVillager.class, "careerLevel", "field_175562_bw");
                    careerLevelField.setAccessible(true);
                    int savedCareerLevel = careerLevelField.getInt(villager);

                    // 5. Get CAREER_TRADE_LIST — confirmed 4D array: ITradeList[][][][]
                    //    [profession][career (0-based)][tier (0-based)][tradeOption]
                    Field tradeListField = ReflectionHelper.findField(
                            EntityVillager.class,
                            "CAREER_TRADE_LIST",
                            "field_175561_bA"
                    );
                    tradeListField.setAccessible(true);
                    EntityVillager.ITradeList[][][][] careerTradeList =
                            (EntityVillager.ITradeList[][][][]) tradeListField.get(null);

                    int professionId = villager.getProfession();

                    if (professionId < 0 || professionId >= careerTradeList.length) {
                        player.sendStatusMessage(new TextComponentString(TextFormatting.RED + "Invalid profession: " + professionId), true);
                        return;
                    }

                    EntityVillager.ITradeList[][][] careers = careerTradeList[professionId];

                    if (careerId <= 0 || careerId > careers.length) {
                        player.sendStatusMessage(new TextComponentString(TextFormatting.RED + "Invalid careerId: " + careerId), true);
                        return;
                    }

                    EntityVillager.ITradeList[][] tiers = careers[careerId - 1];

                    // 6. Clear existing trades
                    Field buyingListField = ReflectionHelper.findField(EntityVillager.class, "buyingList", "field_70963_i");
                    buyingListField.setAccessible(true);
                    MerchantRecipeList recipes = (MerchantRecipeList) buyingListField.get(villager);
                    if (recipes == null) {
                        recipes = new MerchantRecipeList();
                        buyingListField.set(villager, recipes);
                    } else {
                        recipes.clear();
                    }

                    // 7. Re-generate trades: for each tier, randomly pick one trade option
                    Random rerollRandom = new Random();
                    for (EntityVillager.ITradeList[] tierOptions : tiers) {
                        if (tierOptions == null || tierOptions.length == 0) continue;
                        int pick = rerollRandom.nextInt(tierOptions.length);
                        tierOptions[pick].addMerchantRecipe(villager, recipes, rerollRandom);
                    }

                    // 8. Restore career fields
                    careerIdField.setInt(villager, careerId);
                    careerLevelField.setInt(villager, savedCareerLevel);

                    // 9. Sync to client
                    villager.setCustomer(null);
                    MerchantRecipeList newList = villager.getRecipes(player);
                    PacketBuffer buf = new PacketBuffer(Unpooled.buffer());
                    buf.writeInt(container.windowId);
                    newList.writeToBuf(buf);
                    player.connection.sendPacket(new SPacketCustomPayload("MC|TrList", buf));

                    player.sendStatusMessage(new TextComponentString(TextFormatting.GREEN + "Trades rerolled!"), true);

                } catch (Exception e) {
                    player.sendStatusMessage(new TextComponentString(TextFormatting.RED + "Critical Error: Check Logs."), true);
                    e.printStackTrace();
                }
            });

            return null;
        }
    }
}
