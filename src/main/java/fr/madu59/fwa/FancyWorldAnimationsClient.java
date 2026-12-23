package fr.madu59.fwa;

import com.mojang.blaze3d.vertex.PoseStack;

import fr.madu59.fwa.anims.AbstractChainAnimation;
import fr.madu59.fwa.anims.Animation;
import fr.madu59.fwa.anims.BellAnimation;
import fr.madu59.fwa.anims.ButtonAnimation;
import fr.madu59.fwa.anims.CampfireAnimation;
import fr.madu59.fwa.anims.ChainAnimation;
import fr.madu59.fwa.anims.ChiseledBookShelfAnimation;
import fr.madu59.fwa.anims.ComposterAnimation;
import fr.madu59.fwa.anims.DoorAnimation;
import fr.madu59.fwa.anims.DripleafAnimation;
import fr.madu59.fwa.anims.EndPortalFrameAnimation;
import fr.madu59.fwa.anims.FenceGateAnimation;
import fr.madu59.fwa.anims.JukeBoxAnimation;
import fr.madu59.fwa.anims.LanternAnimation;
import fr.madu59.fwa.anims.LayeredCauldronAnimation;
import fr.madu59.fwa.anims.LecternAnimation;
import fr.madu59.fwa.anims.LeverAnimation;
import fr.madu59.fwa.anims.RedstoneWireAnimation;
import fr.madu59.fwa.anims.RepeaterAnimation;
import fr.madu59.fwa.anims.TrapDoorAnimation;
import fr.madu59.fwa.anims.TripWireHookAnimation;
import fr.madu59.fwa.anims.VaultAnimation;
import fr.madu59.fwa.api.animations.AnimationAdditions;
import fr.madu59.fwa.compat.ModCompat;
import fr.madu59.fwa.compat.flashback.FlashbackCompat;
import fr.madu59.fwa.compat.blacklist.Blacklist;
import fr.madu59.fwa.compat.blacklist.BlacklistReloadListener;
import fr.madu59.fwa.config.SettingsManager;
import fr.madu59.fwa.config.configscreen.FancyWorldAnimationsConfigScreen;
import fr.madu59.fwa.mixin.SetSectionDirtyInvoker;
import fr.madu59.fwa.rendering.AnimationRenderingContext;
import fr.madu59.fwa.rendering.AnimationRenderer;
import fr.madu59.fwa.utils.Curves;
import fr.madu59.fwa.utils.Backport;
import fr.madu59.fwa.utils.SwingingBlockHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.BigDripleafBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CauldronBlock;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.ChiseledBookShelfBlock;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.JukeboxBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LavaCauldronBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.RepeaterBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.VaultBlock;
import net.minecraft.world.level.block.entity.vault.VaultState;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Mod(value = FancyWorldAnimations.MOD_ID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = FancyWorldAnimations.MOD_ID, value = Dist.CLIENT)
public class FancyWorldAnimationsClient{

	private static final Map<Block, FancyWorldAnimationsClient.Type> typeOfCache = new ConcurrentHashMap<>();
	public static final Animations animations = new Animations();
	private static long startingTime = System.nanoTime();
	private static long timer = 0;

	public FancyWorldAnimationsClient(ModContainer container, IEventBus bus){
        NeoForge.EVENT_BUS.register(FancyWorldAnimationsConfigScreen.class);
		bus.addListener(this::onRegisterClientReloadListeners);
        container.registerExtensionPoint(IConfigScreenFactory.class, (client, parent) -> {
            return new FancyWorldAnimationsConfigScreen(parent);
		});
    }

    public void onRegisterClientReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new BlacklistReloadListener());
    }

	@SubscribeEvent
	public static void onClientSetup(FMLClientSetupEvent event){
		ModCompat.init();
	}

	@SubscribeEvent
	public static void onLevelUnload(LevelEvent.Unload event){
		animations.clear();
	}

	@SubscribeEvent
	public static void onChunkUnload(ChunkEvent.Unload event){
		animations.removeChunk(event.getChunk());
	}

	@SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
		timer = System.nanoTime() - startingTime;
		if(SettingsManager.MOD_TOGGLE.getValue() && event.getStage() == Stage.AFTER_ENTITIES) {
			double tickDelta = getPartialTick();
			render(new AnimationRenderingContext(event.getPoseStack(), event.getCamera().getPosition(), Minecraft.getInstance().renderBuffers().bufferSource(), event.getFrustum(), tickDelta, false));
		}
    }

	public static void onBlockUpdate(BlockPos blockPos, BlockState oldState, BlockState newState){
		onBlockUpdate(blockPos, oldState, newState, true);
	}

	public static void onBlockUpdate(BlockPos blockPos, BlockState oldState, BlockState newState, boolean propagateChain)
	{
		if(oldState != null && oldState.equals(newState)) return;

		ClientLevel level = Minecraft.getInstance().level;
		if(level == null || newState == null) return;

		if(SettingsManager.LANTERN_STATE.getValue() || SettingsManager.CHAIN_STATE.getValue()){
			if(propagateChain){
				propagateChain(level, blockPos, newState);
			}
		}

		Type type = typeOf(oldState, newState);

		if(type == Type.USELESS || !isSameType(type, newState) || newState.getRenderShape() == RenderShape.INVISIBLE){
			animations.removeAt(blockPos);
			return;
		}

		if(Blacklist.isBlacklisted(newState)){
			return;
		}

		Boolean oldIsOpen = isOpen(oldState, type);
		Boolean newIsOpen = isOpen(newState, type);
		if(newIsOpen == null){
			oldIsOpen = false;
			newIsOpen = false;
		}
		else if(oldIsOpen == null){
			oldIsOpen = newIsOpen;
		}

		int reverseCount = 0;

		double startTick = getPartialTick();

		if (animations.containsAt(blockPos)) {
			Animation animation = animations.getAt(blockPos);
			if (animation.isUnique()) {
				startTick = getPartialTick() - animation.getAnimDuration() * (Curves.unease(1 - Curves.ease(animation.getProgress(getPartialTick()), animation.getCurve()), animation.getCurve()));
				reverseCount = animation.getReverseCount() + 1;
				animations.removeAt(blockPos);
			}
		}
		if(!shouldStartAnimation(oldIsOpen, newIsOpen, type, oldState, newState, blockPos)) return;

		startTick = syncDoors(startTick, blockPos, newState, type, reverseCount);

		Animation animation = createAnimation(blockPos, type, startTick, oldIsOpen, newIsOpen, oldState, newState);
		animation.setReverseCount(reverseCount);
		double distanceToPlayer = distanceToPlayer(blockPos);
		if((!animation.hasInfiniteAnimation() && distanceToPlayer > Math.pow(SettingsManager.ANIMATION_RENDER_DISTANCE.getValue(), 2)) || distanceToPlayer > 10000*10000) return;
		if (animation.isEnabled(newState)) animations.add(blockPos, animation);
	}

	private static double distanceToPlayer(BlockPos blockPos){
		Vec3 camPos = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
		return camPos.distanceToSqr(blockPos.getCenter());
	}

	public static double getPartialTick() {
		double delta =  timer / 50_000_000.0;
		if (ModCompat.isFlashbackLoaded()) {
			delta = FlashbackCompat.getPartialTick(delta);
		}
		return delta;
	}

	public static void render(AnimationRenderingContext context)
	{
		ClientLevel level = Minecraft.getInstance().level;
		if(level == null){
			animations.clear();
			return;
		}
		if(animations.isEmpty()) return;

		AnimationRenderer.prepareFrame(context);

		Vec3 camPos = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
		float dist = SettingsManager.INFINITE_ANIMATION_RENDER_DISTANCE.getValue();
		if(context.isShadow()) dist *= SettingsManager.SHADOW_ANIMATION_RENDER_DISTANCE.getValue();

		dist = dist * dist;

		boolean isShadow = context.isShadow();
		Frustum frustum = context.getFrustum();
		double nowTick = context.getNowTick();

		LevelRenderer levelRenderer = Minecraft.getInstance().levelRenderer;
		List<BlockPos> toRemove = new ArrayList<>();

		for (Map.Entry<Long, Animations.Bucket> chunkEntry : animations.entrySet()) {
			if(chunkEntry.getValue().isEmpty()) continue;

			int x = SectionPos.x(chunkEntry.getKey()) << 4;
			int y = SectionPos.y(chunkEntry.getKey()) << 4;
			int z = SectionPos.z(chunkEntry.getKey()) << 4;
			if(frustum != null && !frustum.isVisible(new AABB(x, y, z, x + 16, y + 16, z + 16))) continue;

			Animation[] animations = chunkEntry.getValue().getAnimations();
			for(int i = 0; i < animations.length; i++){
				Animation animation = animations[i];
				BlockPos animationPos = animation.getPos();

				if(!context.isShadow()) {
					if (animation.isForRemoval()) {
						if (!(animation.isEditedStaticModel()) || animation.isApprovedForRemoval(nowTick)) {
							toRemove.add(animationPos);
						}
					} else if (animation.isFinished(nowTick)) {
						animation.markForRemoval();
						((SetSectionDirtyInvoker) levelRenderer).fwa$setSectionDirty(animationPos.getX() >> 4, animationPos.getY() >> 4, animationPos.getZ() >> 4, true);
					}
				}

				animation.tick(nowTick);

				if (!animation.isRendering() || (animation.isOcclusionCulled() && !isShadow)) continue;

				double dx = camPos.x - (animationPos.getX() + 0.5);
				double dy = camPos.y - (animationPos.getY() + 0.5);
				double dz = camPos.z - (animationPos.getZ() + 0.5);
				if (dx * dx + dy * dy + dz * dz > (double)dist) continue;
				if (frustum != null && !frustum.isVisible(animation.getBoundingBox())) continue;

				if(!context.isShadow()) animation.updateCache();
				renderAnimation(animation, context);
			}
		}
		AnimationRenderer.renderBuffers();

		if(!context.isShadow()) {
			for(BlockPos pos : toRemove){
				animations.removeAt(pos);
			}
		}
	}

	private static boolean shouldStartAnimation(boolean oldIsOpen, boolean newIsOpen, Type type, BlockState oldState, BlockState newState, BlockPos pos)
	{
		if(type == Type.DOOR && !SettingsManager.DOOR_REDSTONE.getValue() && isDifferentRedstonePower(oldState, newState)) return false;
		if(type == Type.TRAPDOOR && !SettingsManager.TRAPDOOR_REDSTONE.getValue() && isDifferentRedstonePower(oldState, newState)) return false;
		if(type == Type.FENCE_GATE && !SettingsManager.FENCEGATE_REDSTONE.getValue() && isDifferentRedstonePower(oldState, newState)) return false;
		if(type == Type.END_PORTAL_FRAME && SettingsManager.END_PORTAL_FRAME_INFINITE.getValue()) return true;
		if(type == Type.CHISELED_BOOKSHELF) return oldState.getBlock() == newState.getBlock();
		if(type == Type.JUKEBOX) return newState.getValue(BlockStateProperties.HAS_RECORD);
		if(type == Type.REPEATER) return oldState.getBlock() == newState.getBlock() && newState.getValue(BlockStateProperties.DELAY) != oldState.getValue(BlockStateProperties.DELAY);
		if(type == Type.LAYERED_CAULDRON) {
			if (oldState.getBlock() == newState.getBlock() && newState.getBlock() instanceof LayeredCauldronBlock && newState.getValue(BlockStateProperties.LEVEL_CAULDRON) != oldState.getValue(BlockStateProperties.LEVEL_CAULDRON)) return true;
			if (oldState.getBlock() != newState.getBlock() && (newState.getBlock() instanceof LayeredCauldronBlock && oldState.getBlock() instanceof CauldronBlock)|| (oldState.getBlock() instanceof LayeredCauldronBlock && newState.getBlock() instanceof CauldronBlock)) return true;
			if (oldState.getBlock() != newState.getBlock() && ((newState.getBlock() instanceof LavaCauldronBlock && oldState.getBlock() instanceof CauldronBlock) || (oldState.getBlock() instanceof LavaCauldronBlock && newState.getBlock() instanceof CauldronBlock))) return true;
			return false;
		}
		if(type == Type.LANTERN) return SwingingBlockHelper.isActiveHangingLantern(newState);
		if(type == Type.CHAIN) {
			return SwingingBlockHelper.isVerticalChain(newState) && (!SettingsManager.CHAIN_GROUNDED.getValue() || !SwingingBlockHelper.isLastGrounded(pos)) && (SettingsManager.CHAIN_STATE.getValue() || ((SwingingBlockHelper.isActiveHangingLantern(SwingingBlockHelper.getLastAnimation(pos)) || SwingingBlockHelper.isActiveHangingLantern(Minecraft.getInstance().level.getBlockState(SwingingBlockHelper.getLast(pos)))) && SettingsManager.LANTERN_OVERRIDE.getValue()));
		}
		if(type == Type.BELL) return true;
		if(type == Type.COMPOSTER) return oldState.getBlock() == newState.getBlock() && newState.getBlock() instanceof ComposterBlock && newState.getValue(BlockStateProperties.LEVEL_COMPOSTER) != oldState.getValue(BlockStateProperties.LEVEL_COMPOSTER);
		if(type == Type.DRIPLEAF) return oldState.getBlock() == newState.getBlock() && newState.getBlock() instanceof BigDripleafBlock && newState.getValue(BlockStateProperties.TILT) != oldState.getValue(BlockStateProperties.TILT);
		if(type == Type.REDSTONE_WIRE) return oldState.getBlock() == newState.getBlock() && newState.getBlock() instanceof RedStoneWireBlock && newState.getValue(BlockStateProperties.POWER) != oldState.getValue(BlockStateProperties.POWER);
		return oldIsOpen != newIsOpen;
	}

	private static void renderAnimation(Animation animation, AnimationRenderingContext context)
	{
		BlockPos pos = animation.getPos();
		PoseStack poseStack = context.getPoseStack();
		poseStack.pushPose();
		poseStack.translate(pos.getX() - context.getCameraPos().x, pos.getY() - context.getCameraPos().y, pos.getZ() - context.getCameraPos().z);
		animation.render(context);
		poseStack.popPose();
	}

	private static Boolean isOpen(BlockState state, Type type)
	{
		if(type == Type.DOOR && state.hasProperty(BlockStateProperties.OPEN)) return state.getValue(BlockStateProperties.OPEN);
		if(type == Type.TRAPDOOR && state.hasProperty(BlockStateProperties.OPEN)) return state.getValue(BlockStateProperties.OPEN);
		if(type == Type.FENCE_GATE && state.hasProperty(BlockStateProperties.OPEN)) return state.getValue(BlockStateProperties.OPEN);
		if(type == Type.LEVER && state.hasProperty(BlockStateProperties.POWERED)) return state.getValue(BlockStateProperties.POWERED);
		if(type == Type.LECTERN) return Backport.getValueOrElse(state, BlockStateProperties.HAS_BOOK, false);
		if(type == Type.BUTTON && state.hasProperty(BlockStateProperties.POWERED)) return state.getValue(BlockStateProperties.POWERED);
		if(type == Type.JUKEBOX) return Backport.getValueOrElse(state, BlockStateProperties.HAS_RECORD, false);;
		if(type == Type.END_PORTAL_FRAME && state.hasProperty(BlockStateProperties.EYE)) return state.getValue(BlockStateProperties.EYE);
		if(type == Type.BELL) return true;
		if(type == Type.CAMPFIRE) return Backport.getValueOrElse(state, CampfireBlock.LIT, false);
		if(type == Type.TRIPWIRE_HOOK && state.hasProperty(BlockStateProperties.ATTACHED)) return state.getValue(BlockStateProperties.ATTACHED);
		if(type == Type.VAULT && state.hasProperty(BlockStateProperties.VAULT_STATE)) return state.getValue(BlockStateProperties.VAULT_STATE) == VaultState.UNLOCKING;
		return ModCompat.isOpen(state, type);
	}

	private static Animation createAnimation(BlockPos pos, Type type, double startTick, boolean oldIsOpen, boolean newIsOpen, BlockState oldState, BlockState newState)
	{
		switch (type)
		{
			case DOOR: return new DoorAnimation(pos, startTick, oldIsOpen, newIsOpen, oldState, newState);
			case TRAPDOOR: return new TrapDoorAnimation(pos, startTick, oldIsOpen, newIsOpen, oldState, newState);
			case FENCE_GATE: return new FenceGateAnimation(pos, startTick, oldIsOpen, newIsOpen, oldState, newState);
			case LEVER: return new LeverAnimation(pos, startTick, oldIsOpen, newIsOpen, oldState, newState);
			case CHISELED_BOOKSHELF: return new ChiseledBookShelfAnimation(pos, startTick, oldIsOpen, newIsOpen, oldState, newState);
			case LECTERN: return new LecternAnimation(pos, startTick, oldIsOpen, newIsOpen, oldState, newState);
			case BUTTON: return new ButtonAnimation(pos, startTick, oldIsOpen, newIsOpen, oldState, newState);
			case JUKEBOX: return new JukeBoxAnimation(pos, startTick, oldIsOpen, newIsOpen, oldState, newState);
			case END_PORTAL_FRAME: return new EndPortalFrameAnimation(pos, startTick, oldIsOpen, newIsOpen, oldState, newState);
			case REPEATER: return new RepeaterAnimation(pos, startTick, oldIsOpen, newIsOpen, oldState, newState);
			case LAYERED_CAULDRON: return new LayeredCauldronAnimation(pos, startTick, oldIsOpen, newIsOpen, oldState, newState);
			case BELL: return new BellAnimation(pos, startTick, oldIsOpen, newIsOpen, oldState, newState);
			case CAMPFIRE: return new CampfireAnimation(pos, startTick, oldIsOpen, newIsOpen, oldState, newState);
			case COMPOSTER: return new ComposterAnimation(pos, startTick, oldIsOpen, newIsOpen, oldState, newState);
			case TRIPWIRE_HOOK: return new TripWireHookAnimation(pos, startTick, oldIsOpen, newIsOpen, oldState, newState);
			case VAULT: return new VaultAnimation(pos, startTick, oldIsOpen, newIsOpen, oldState, newState);
			case LANTERN: return new LanternAnimation(pos, startTick, oldIsOpen, newIsOpen, oldState, newState);
			case CHAIN: return new ChainAnimation(pos, startTick, oldIsOpen, newIsOpen, oldState, newState);
			case DRIPLEAF: return new DripleafAnimation(pos, startTick, oldIsOpen, newIsOpen, oldState, newState);
			case REDSTONE_WIRE: return new RedstoneWireAnimation(pos, startTick, oldIsOpen, newIsOpen, oldState, newState);
			default: return new Animation(pos, startTick, oldIsOpen, newIsOpen, oldState, newState);
		}
	}

	public static Type typeOf(BlockState state){
		Block block = state.getBlock();
		if(typeOfCache.containsKey(block)) return typeOfCache.get(block);
		ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(block);
		Type type = Type.USELESS;
        if(AnimationAdditions.hasAnimation(blockId)) type = AnimationAdditions.getAnimationType(blockId);
		else if(block instanceof DoorBlock) type = Type.DOOR;
		else if(block instanceof TrapDoorBlock) type = Type.TRAPDOOR;
		else if(block instanceof FenceGateBlock) type = Type.FENCE_GATE;
		else if(block instanceof LeverBlock) type = Type.LEVER;
		else if(block instanceof ChiseledBookShelfBlock) type = Type.CHISELED_BOOKSHELF;
		else if(block instanceof LecternBlock) type = Type.LECTERN;
		else if(block instanceof ButtonBlock) type = Type.BUTTON;
		else if(block instanceof JukeboxBlock) type = Type.JUKEBOX;
		else if(block instanceof EndPortalFrameBlock) type = Type.END_PORTAL_FRAME;
		else if(block instanceof RepeaterBlock) type = Type.REPEATER;
		else if(block instanceof LayeredCauldronBlock || block instanceof CauldronBlock || block instanceof LavaCauldronBlock) type = Type.LAYERED_CAULDRON;
		else if(block instanceof BellBlock) type = Type.BELL;
		else if(block instanceof CampfireBlock) type = Type.CAMPFIRE;
		else if(block instanceof ComposterBlock) type = Type.COMPOSTER;
		//else if(block instanceof TripWireHookBlock) type = Type.TRIPWIRE_HOOK;
		else if(block instanceof VaultBlock) type = Type.VAULT;
		else if(block instanceof LanternBlock) type = Type.LANTERN;
		else if(block instanceof ChainBlock) type = Type.CHAIN;
		else if(block instanceof BigDripleafBlock) type = Type.DRIPLEAF;
		else if(block instanceof RedStoneWireBlock) type = Type.REDSTONE_WIRE;
		else type = ModCompat.typeOf(block);
		typeOfCache.put(block, type);
		return type;
	}

	private static Type typeOf(BlockState oldState, BlockState newState)
	{
		Type type = typeOf(oldState);
		if (type != Type.USELESS) return type;
		else return typeOf(newState);
	}

	private static boolean isSameType(Type type, BlockState state)
	{
		return type == typeOf(state);
	}

	public static boolean shouldCancelBlockEntityRendering(BlockPos pos)
	{
		Animation animation = animations.getAt(pos);
		if (animation != null) {
			return animation.hideOriginalBlockEntity() && !animation.isForRemoval() && SettingsManager.MOD_TOGGLE.getValue();
		}
		else{
			return false;
		}
	}

	public static BakedModel getStaticModel(BakedModel original, BlockPos pos)
	{
		Animation animation = animations.getAt(pos);
		if (animation != null) {
			if(animation.isForRemoval()) animation.approveRemoval(getPartialTick());
			if(!animation.isForRemoval()  && SettingsManager.MOD_TOGGLE.getValue()) {
				return animation.getStaticModel(original);
			}
		}
		return original;
	}

	public static void removeAnimationAt(BlockPos position){
		animations.removeAt(position);
	}

	public static void safeRemoveAnimationAt(BlockPos position){
		animations.removeSafeAt(position);
	}

	public static void propagateChain(ClientLevel level, BlockPos blockPos, BlockState newState){
		if(SettingsManager.CHAIN_STATE.getValue()){
			if(SettingsManager.CHAIN_GROUNDED.getValue() && (!newState.isAir() && (!SwingingBlockHelper.isActiveSwingingBlock(newState) || SwingingBlockHelper.isLastGrounded(blockPos)))){
				BlockPos abovePos = blockPos.above();
				while(true) {
					Animation anim = animations.getAt(abovePos);
					if (anim == null || !SwingingBlockHelper.isVerticalChain(anim)) break;
					anim.markForRemoval();
					abovePos = abovePos.above();
				}
			}
			if(newState.isAir() || (SwingingBlockHelper.isActiveSwingingBlock(newState) && !SwingingBlockHelper.isLastGrounded(blockPos))){
				BlockPos abovePos = blockPos.above();
				while(SwingingBlockHelper.isVerticalChain(level.getBlockState(abovePos)) && !animations.containsAt(abovePos)){
					BlockState aboveState = level.getBlockState(abovePos);
					onBlockUpdate(abovePos, aboveState, aboveState, false);
					abovePos = abovePos.above();
				}
			}
		}
		if(!SettingsManager.CHAIN_STATE.getValue()){
			if(!SwingingBlockHelper.isActiveHangingLantern(newState) && !SwingingBlockHelper.isActiveHangingLantern(level.getBlockState(SwingingBlockHelper.getLast(blockPos)))){
				BlockPos abovePos = blockPos.above();
				while(true) {
					Animation anim = animations.getAt(abovePos);
					if (anim == null || !SwingingBlockHelper.isVerticalChain(anim)) break;
					anim.markForRemoval();
					abovePos = abovePos.above();
				}
			}
			if(SwingingBlockHelper.isActiveHangingLantern(newState) && SettingsManager.LANTERN_OVERRIDE.getValue()){
				BlockPos abovePos = blockPos.above();
				while(SwingingBlockHelper.isVerticalChain(level.getBlockState(abovePos)) && !animations.containsAt(abovePos)){
					BlockState aboveState = level.getBlockState(abovePos);
					onBlockUpdate(abovePos, aboveState, aboveState, false);
					abovePos = abovePos.above();
				}
			}
		}
		BlockPos abovePos = blockPos.above();
		if(SwingingBlockHelper.isActiveSwingingBlock(newState)){
			if(SwingingBlockHelper.isVerticalChain(level.getBlockState(abovePos))){
				Animation anim = animations.getAt(abovePos);
				if (anim != null && anim instanceof AbstractChainAnimation chainAnimation) chainAnimation.setLast(false);
			}
		}
		else{
			if(SwingingBlockHelper.isVerticalChain(level.getBlockState(abovePos))){
				Animation anim = animations.getAt(abovePos);
				if (anim != null && anim instanceof AbstractChainAnimation chainAnimation) chainAnimation.setLast(true);
			}
		}
		BlockPos belowPos = blockPos.below();
		if(SwingingBlockHelper.isActiveSwingingBlock(level.getBlockState(belowPos))){
			BlockPos lastPos = SwingingBlockHelper.getLast(belowPos);
			Animation anim = animations.getAt(lastPos);
			if (anim != null && anim instanceof AbstractChainAnimation chainAnimation) chainAnimation.needUpdate();
		}
	}

	public static double syncDoors(double startTick, BlockPos blockPos, BlockState newState, Type type, int reverseCount){
		if(type == Type.DOOR){
			if(Backport.getValueOrElse(newState, DoorBlock.HALF, DoubleBlockHalf.LOWER) == DoubleBlockHalf.LOWER){
				BlockPos abovePos = blockPos.above();
				BlockState aboveState = Minecraft.getInstance().level.getBlockState(abovePos);
				if(aboveState.getBlock() instanceof DoorBlock){
					Animation anim = animations.getAt(abovePos);
					if(anim != null && anim.getReverseCount() >= reverseCount) startTick = anim.getStartTick();
				}
			}
			else{
				BlockPos belowPos = blockPos.below();
				BlockState belowState = Minecraft.getInstance().level.getBlockState(belowPos);
				if(belowState.getBlock() instanceof DoorBlock){
					Animation anim = animations.getAt(belowPos);
					if(anim != null && anim.getReverseCount() >= reverseCount) startTick = anim.getStartTick();
				}
			}
		}
		return startTick;
	}

	public static boolean isDifferentRedstonePower(BlockState oldState, BlockState newState){
		return Backport.getValueOrElse(oldState, BlockStateProperties.POWERED, false) != Backport.getValueOrElse(newState, BlockStateProperties.POWERED, false);
	}

	public static enum Type
	{
		DOOR,
		TRAPDOOR,
		FENCE_GATE,
		LEVER,
		CHISELED_BOOKSHELF,
		LECTERN,
		BUTTON,
		JUKEBOX,
		END_PORTAL_FRAME,
		REPEATER,
		LAYERED_CAULDRON,
		BELL,
		CAMPFIRE,
		COMPOSTER,
		TRIPWIRE_HOOK,
		VAULT,
		LANTERN,
		CHAIN,
		DRIPLEAF,
		REDSTONE_WIRE,
		USELESS
	}
}