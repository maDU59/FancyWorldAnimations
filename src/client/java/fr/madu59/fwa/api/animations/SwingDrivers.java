package fr.madu59.fwa.api.animations;

import fr.madu59.fwa.anims.Animation;
import org.jetbrains.annotations.ApiStatus;

import fr.madu59.fwa.api.animations.impl.DefaultSwingDriver;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Supplier;

public class SwingDrivers {
    private static final Supplier<SwingDriver> DEFAULT_DRIVER_FACTORY = DefaultSwingDriver::new;
    private static Supplier<SwingDriver> driverFactory = DEFAULT_DRIVER_FACTORY;
    private static SwingDriver driver = null;

    @Deprecated(forRemoval = true)
    public static void register(SwingDriver swingDriver){
        SwingDrivers.driverFactory = () -> swingDriver;
    }

    public static void register(Supplier<SwingDriver> driverFactory){
        SwingDrivers.driverFactory = driverFactory;
    }

    public static void unregister(){
        driverFactory = DEFAULT_DRIVER_FACTORY;
    }

    public static SwingDriver getDriver(){
        return driverFactory.get();
    }

    @ApiStatus.Internal
    @Deprecated(forRemoval = true)
    public static boolean getSwing(BlockPos position, BlockState state, double nowTick, HangingSwing swing){
        return getSwing(position, state, nowTick, swing, null);
    }

    @ApiStatus.Internal
    public static boolean getSwing(BlockPos position, BlockState state, double nowTick, HangingSwing swing, Animation animation){
        swing.set(0f, 0f, 0f);
        SwingDriver driver;
        if(animation == null){
            if(SwingDrivers.driver == null){
                SwingDrivers.driver = driverFactory.get();
            }
            driver = SwingDrivers.driver;
        }
        else driver = animation.getSwingDriver();
        return driver.getSwing(position, state, nowTick, swing);
    }
}
