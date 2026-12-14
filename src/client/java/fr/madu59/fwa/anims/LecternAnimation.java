package fr.madu59.fwa.anims;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import fr.madu59.fwa.compat.ModCompat;
import fr.madu59.fwa.compat.mapatlases.MapAtlasesCompat;
import fr.madu59.fwa.config.SettingsManager;
import fr.madu59.fwa.rendering.AnimationRenderingContext;
import fr.madu59.fwa.utils.Curves;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.book.BookModel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public class LecternAnimation extends Animation {

    private final static BookModel bookModel;
    private final float hash;
    private Identifier textureId;

    private static final Identifier BOOK_TEXTURE = Identifier.tryParse("minecraft:textures/entity/enchantment/enchanting_table_book.png");

    public LecternAnimation(BlockPos position, double startTick, boolean oldIsOpen, boolean newIsOpen, BlockState oldState, BlockState newState) {
        super(position, startTick, oldIsOpen, newIsOpen, oldState, newState);
        updateModel();
        this.hash = position.hashCode();
    }

    static {
        bookModel = new BookModel(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.BOOK));
    }

    @Override
    public double getAnimDuration() {
        return 5.0 / SettingsManager.LECTERN_SPEED.getValue();
    }

    @Override
    public double getLifeSpan(){
        return !(hasInfiniteAnimation()  && newIsOpen)? getAnimDuration() : Double.MAX_VALUE;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends Enum<T>> T getCurve() {
        return (T) SettingsManager.LECTERN_EASING.getValue();
    }

    @Override
    public boolean isEnabled(BlockState state){
        return SettingsManager.LECTERN_STATE.getValue();
    }

    @Override
    protected BlockStateModel createStaticModel(BlockStateModel originalModel) {
        return originalModel;
    }

    @Override
    public boolean hideOriginalBlockEntity() {
        return false;
    }

    @Override
    public BlockState getDefaultState(BlockState state){
        return state.setValue(BlockStateProperties.HAS_BOOK, false);
    }

    public boolean hasInfiniteAnimation(){
        return SettingsManager.LECTERN_INFINITE.getValue();
    }

    private double getAngle(double progress) {
        double startAngle = oldIsOpen ? 1.2 : 0.0;
        double endAngle = newIsOpen ? 1.2 : 0.0;
        return startAngle + (endAngle - startAngle) * progress;
    }

    private float getPageAngle(float defaultVal, double nowTick){
        float time = (float)(nowTick - this.startTick);
        if (time <= getAnimDuration()) return defaultVal;
        else {
            float uniqueOffset = (float)((hash + defaultVal * 67) % 100);
            time += uniqueOffset;
            float slowWave = (float) Math.sin(time * 0.1f) * 0.05f;

            float fastWave = (float) Math.sin(time * 0.25f) * 0.02f;

            return defaultVal + (slowWave + fastWave) / 2f;
        }
    }

    @Override
    public void render(AnimationRenderingContext context) {
        if(newIsOpen) return;
        if (textureId == null) {
            if(ModCompat.isMapAtlasesLoaded()) textureId = MapAtlasesCompat.resolveTexture(position);
            if(textureId == null) textureId = BOOK_TEXTURE;
        }
        PoseStack poseStack = context.getPoseStack();
        double nowTick = context.getNowTick();

        Direction facing = defaultState.getValue(BlockStateProperties.HORIZONTAL_FACING);

        VertexConsumer buffer = context.getBufferSource().getBuffer(RenderTypes.entityCutout(textureId));

        int light = getLight();
        BookModel.State bookState = animate(nowTick);

        bookModel.setupAnim(bookState);
        poseStack.translate(0.5F, 1.0625F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(-facing.getClockWise().toYRot()));
        poseStack.mulPose(Axis.ZP.rotationDegrees(67.5F));
        poseStack.translate(0.0F, -0.125F, 0.0F);

        bookModel.renderToBuffer(poseStack, buffer, light, OverlayTexture.NO_OVERLAY);
    }

    public BookModel.State animate(double nowTick){
        return new BookModel.State((float)getAngle(Curves.ease(getProgress(nowTick), getCurve())), getPageAngle(0.1f, nowTick), getPageAngle(0.9f, nowTick));
    }
}
