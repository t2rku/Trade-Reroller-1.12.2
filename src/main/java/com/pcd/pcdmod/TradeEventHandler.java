package com.pcd.pcdmod;

import net.minecraft.client.gui.GuiMerchant;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;

public class TradeEventHandler {

    // Cooldown in milliseconds.
    private static final long COOLDOWN_MS = 500;
    private long lastRerollTime = 0;

    @SideOnly(Side.CLIENT)
    @SubscribeEvent
    public void onGuiKeyboardInput(GuiScreenEvent.KeyboardInputEvent.Pre event) {
        if (!(event.getGui() instanceof GuiMerchant)) return;

        // Only fire on a fresh key-down event (not held).
        if (!Keyboard.getEventKeyState()) return;
        if (Keyboard.getEventKey() != ModKeybinds.rerollKey.getKeyCode()) return;

        long now = System.currentTimeMillis();
        if (now - lastRerollTime >= COOLDOWN_MS) {
            lastRerollTime = now;
            TradeReroller.NETWORK.sendToServer(new PacketRerollTrade());
        }
    }
}
