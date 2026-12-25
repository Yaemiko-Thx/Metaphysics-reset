package com.example.cryptography.mixin;

import com.example.cryptography.CoordinateAPI;
import com.example.cryptography.CryptographyAPI;
import dan200.computercraft.api.lua.ILuaAPI;
import dan200.computercraft.shared.computer.blocks.ComputerBlockEntity;
import dan200.computercraft.shared.computer.core.ComputerFamily;
import dan200.computercraft.shared.computer.core.ServerComputer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static com.example.cryptography.Cryptography.ComputerPosMapper;

@Mixin(ComputerBlockEntity.class)
public abstract class TileComputerMixin {
    private static final Logger LOGGER = LoggerFactory.getLogger("CryptographyMixin");
    private BlockPos pos;

    @Inject(method = "createComputer", at = @At("RETURN"), remap = false)
    private void createComputer(int id, CallbackInfoReturnable<ServerComputer> cir) {
        LOGGER.info("TileComputerMixin: createComputer called for id {}", id);
        ComputerPosMapper.put(id, pos);
        ServerComputer serverComputer = cir.getReturnValue();
        try {
            // CC-Tweaked 1.120.0: addApi 在内部 Computer 对象上，不在 ServerComputer 上
            java.lang.reflect.Field computerField = ServerComputer.class.getDeclaredField("computer");
            computerField.setAccessible(true);
            Object coreComputer = computerField.get(serverComputer);
            java.lang.reflect.Method addApi = coreComputer.getClass().getMethod("addApi", ILuaAPI.class);

            LOGGER.info("TileComputerMixin: addApi method found, adding CryptographyAPI");
            addApi.invoke(coreComputer, new CryptographyAPI());
            Level level = serverComputer.getLevel();

            CoordinateAPI coordApi = new CoordinateAPI(ComputerPosMapper.get(id), id, level, serverComputer);
            addApi.invoke(coreComputer, coordApi);

            LOGGER.info("TileComputerMixin: APIs added successfully for computer {}", id);
        } catch (NoSuchFieldException e) {
            LOGGER.error("TileComputerMixin: 'computer' field not found in ServerComputer!", e);
        } catch (NoSuchMethodException e) {
            LOGGER.error("TileComputerMixin: addApi method not found!", e);
        } catch (Exception e) {
            LOGGER.error("TileComputerMixin: Failed to add APIs", e);
        }
    }

    @Inject(method = "<init>", at = @At("RETURN"), remap = false)
    public void ComputerBlockEntity(BlockEntityType type, BlockPos pos, BlockState state, ComputerFamily family, CallbackInfo ci) {
        this.pos = pos;
    }
}