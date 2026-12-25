package com.example.cryptography.mixin;

import com.example.cryptography.CoordinatePocketComputerAPI;
import com.example.cryptography.CryptographyAPI;
import dan200.computercraft.api.lua.ILuaAPI;
import dan200.computercraft.shared.computer.core.ServerComputer;
import dan200.computercraft.shared.pocket.core.PocketBrain;
import dan200.computercraft.shared.pocket.core.PocketHolder;
import dan200.computercraft.shared.pocket.core.PocketServerComputer;
import dan200.computercraft.shared.pocket.items.PocketComputerItem;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static com.example.cryptography.Cryptography.isUsePhoneAPI;

@Mixin(PocketComputerItem.class)
public abstract class ItemPocketComputerMixin {
    // 跟踪已添加API的袖珍电脑ID，防止重复添加
    private static final Set<Integer> initializedPocketComputers = ConcurrentHashMap.newKeySet();

    @Inject(method = "tick", at = @At("RETURN"), remap = false)
    private void onTick(ItemStack stack, PocketHolder holder, PocketBrain brain, CallbackInfo ci) {
        PocketServerComputer computer = brain.computer();
        if (computer == null) return;

        try {
            // CC-Tweaked 1.120.0: addApi 在内部 Computer 对象上，不在 ServerComputer 上
            java.lang.reflect.Field computerField = ServerComputer.class.getDeclaredField("computer");
            computerField.setAccessible(true);
            Object coreComputer = computerField.get(computer);

            // 通过内部Computer获取ID，防止重复添加
            java.lang.reflect.Method getID = coreComputer.getClass().getMethod("getID");
            int computerId = (int) getID.invoke(coreComputer);
            if (initializedPocketComputers.contains(computerId)) return;
            initializedPocketComputers.add(computerId);

            java.lang.reflect.Method addApi = coreComputer.getClass().getMethod("addApi", ILuaAPI.class);
            addApi.invoke(coreComputer, new CryptographyAPI());

            if (isUsePhoneAPI) {
                Entity entity = brain.getEntity();
                if (entity != null) {
                    addApi.invoke(coreComputer, new CoordinatePocketComputerAPI(entity, true));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}