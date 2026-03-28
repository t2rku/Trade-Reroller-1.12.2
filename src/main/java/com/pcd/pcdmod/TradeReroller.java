package com.pcd.pcdmod;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventHandler;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;
import org.apache.logging.log4j.Logger;

@Mod(modid = TradeReroller.MODID, name = TradeReroller.NAME, version = TradeReroller.VERSION)
public class TradeReroller {
    public static final String MODID   = "pcdmod";
    public static final String NAME    = "Trade Reroller";
    public static final String VERSION = "0.1";

    // Public logger so other classes (e.g. PacketRerollTrade.Handler) can log through it.
    public static Logger LOGGER;
    public static SimpleNetworkWrapper NETWORK;

    @EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        LOGGER  = event.getModLog();
        NETWORK = NetworkRegistry.INSTANCE.newSimpleChannel(MODID);
        NETWORK.registerMessage(PacketRerollTrade.Handler.class, PacketRerollTrade.class, 0, Side.SERVER);
    }

    @EventHandler
    public void init(FMLInitializationEvent event) {
        LOGGER.info("Trade Reroller: Initialization Started");
        if (event.getSide().isClient()) {
            ModKeybinds.register();
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new TradeEventHandler());
        }
    }
}
