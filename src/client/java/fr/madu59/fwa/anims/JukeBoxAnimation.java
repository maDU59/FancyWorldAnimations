package fr.madu59.fwa.anims;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import fr.madu59.fwa.compat.ModCompat;
import fr.madu59.fwa.config.SettingsManager;
import fr.madu59.fwa.rendering.AnimationRenderingContext;
import fr.madu59.fwa.utils.Curves;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class JukeBoxAnimation extends Animation{

    private final ItemStackRenderState discState = new ItemStackRenderState();
    private final ItemStack discItemStack;
    
    public JukeBoxAnimation(BlockPos position, double startTick, boolean oldIsOpen, boolean newIsOpen, BlockState oldState, BlockState newState) {
        super(position, startTick, oldIsOpen, newIsOpen, oldState, newState);

        ItemStack itemStack = getDefaultMusicDisc();
        if(Minecraft.getInstance().level.getBlockEntity(position) instanceof JukeboxBlockEntity jukeboxBlockEntity){
            itemStack = jukeboxBlockEntity.getTheItem();
        }
        if (itemStack.isEmpty()) {
            IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
            if (server != null) {
                ServerLevel serverLevel = server.getLevel(Minecraft.getInstance().level.dimension());
        
                if (serverLevel != null) {
                    if (serverLevel.getChunkAt(position).getBlockEntity(position) instanceof JukeboxBlockEntity jukeboxBlockEntity) {
                        itemStack = jukeboxBlockEntity.getTheItem();
                    }
                }
            }
        }
        if (itemStack.isEmpty()) {
            itemStack = getDefaultMusicDisc();
        }
        discItemStack = itemStack;
    }

    @Override
    public double getAnimDuration() {
        return 10 / SettingsManager.JUKEBOX_SPEED.getValue();
    }

    @Override
    public double getLifeSpan(){
        return hasInfiniteAnimation()? Double.MAX_VALUE : getAnimDuration();
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends Enum<T>> T getCurve() {
        return (T) SettingsManager.JUKEBOX_EASING.getValue();
    }

    @Override
    public boolean isEnabled(BlockState state){
        return SettingsManager.JUKEBOX_STATE.getValue() && !ModCompat.isAmendmentsLoaded();
    }

    public boolean hasInfiniteAnimation(){
        return SettingsManager.JUKEBOX_INFINITE.getValue();
    }

    @Override
    protected BlockStateModel createStaticModel(BlockStateModel originalModel) {
        return originalModel;
    }

    private float getDeltaY(double nowTick){
        float progress = (float)Curves.ease(getProgress(nowTick), getCurve());
        if (hasInfiniteAnimation()) return 3f * progress/4f;
        else return progress;
    }

    @Override
    public void render(AnimationRenderingContext context) {
        PoseStack poseStack = context.getPoseStack();

        float scale = 0.67f;

        int light = getRelativeLight(Direction.UP);

        float dy = getDeltaY(context.getNowTick());
        dy = newIsOpen? 1f - dy : dy;

        poseStack.mulPose(Axis.YP.rotationDegrees(90f));
        poseStack.scale(scale, scale, 1);
        poseStack.translate(-23f / 32f, 19f/16f + dy, 8f/16f);

        Minecraft.getInstance().getItemModelResolver().updateForTopItem(discState, discItemStack, ItemDisplayContext.ON_SHELF, Minecraft.getInstance().level, null, position.hashCode());

        discState.submit(poseStack, context.getSubmitNodeCollector(), light, OverlayTexture.NO_OVERLAY, 0);
    }

    private ItemStack getDefaultMusicDisc() {
        LocalPlayer player = Minecraft.getInstance().player;
        if(player != null && player.getMainHandItem().get(DataComponents.JUKEBOX_PLAYABLE) != null) return Minecraft.getInstance().player.getMainHandItem();
        return new ItemStack(Items.MUSIC_DISC_13);
    }
}
