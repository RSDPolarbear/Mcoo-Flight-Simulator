package dev.betterelytra.integration;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import ru.octol1ttle.flightassistant.FAMcooMode;

/**
 * Position / heading source for the add-on's flight-plan, ILS and callout code.
 *
 * <p>While a Fly Me to the Mcoo vehicle is piloted the interpolated aircraft telemetry is the
 * authoritative source; on foot or while gliding the local player is used instead. This keeps the
 * basic HUD and the plan screens working without duplicating a mode switch in every caller.</p>
 */
public final class PilotView {
    private PilotView() {
    }

    public static boolean inVehicle() {
        return FAMcooMode.isVehicleMode();
    }

    public static LocalPlayer player() {
        return Minecraft.getInstance().player;
    }

    public static boolean available() {
        return player() != null;
    }

    public static double x() {
        return inVehicle() ? FAMcooMode.vehicleState.x : player().getX();
    }

    public static double y() {
        return inVehicle() ? FAMcooMode.vehicleState.y : player().getY();
    }

    public static double z() {
        return inVehicle() ? FAMcooMode.vehicleState.z : player().getZ();
    }

    /** Minecraft yaw convention (0 = south, +90 = west). */
    public static float yaw() {
        return inVehicle() ? FAMcooMode.vehicleState.yaw : player().getYRot();
    }

    /** Compass heading in [0, 360). */
    public static int heading() {
        return Math.floorMod(Math.round(yaw() + 180.0f), 360);
    }

    /** Height above ground in blocks, or NaN when the platform cannot resolve it. */
    public static double agl() {
        return inVehicle() ? FAMcooMode.vehicleState.agl : Double.NaN;
    }

    /** True while the platform reports the piloted vehicle as resting on the ground. */
    public static boolean onGround() {
        return inVehicle() && FAMcooMode.vehicleState.onGround;
    }

    /** Vertical speed in blocks per client tick. */
    public static double verticalSpeed() {
        return inVehicle() ? FAMcooMode.vehicleState.velocityY : player().getDeltaMovement().y;
    }
}
