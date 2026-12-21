package com.timi2506.minecrafttouchbar.client.mixin;

import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(KeyboardHandler.class)
public interface KeyboardHandlerAccessor {
    @Invoker("keyPress")
    void minecrafttouchbar$invokeKeyPress(long window, int action, KeyEvent event);

    @Invoker("handleDebugKeys")
    boolean minecrafttouchbar$invokeHandleDebugKeys(KeyEvent event);
}
