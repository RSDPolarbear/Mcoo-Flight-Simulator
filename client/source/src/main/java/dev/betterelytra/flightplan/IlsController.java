package dev.betterelytra.flightplan;

import dev.betterelytra.BetterElytraFlight;
import dev.betterelytra.callout.CalloutSounds;
import dev.betterelytra.integration.FlightAssistantControlBridge;
import dev.betterelytra.integration.PilotView;
import dev.betterelytra.nav.NavData;
import dev.betterelytra.nav.NavDataStore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import ru.octol1ttle.flightassistant.FAMcooControl;
import ru.octol1ttle.flightassistant.FAMcooMode;

/**
 * Coupled straight-in ILS: selects the nearest/aligned runway end, builds a
 * synthetic localizer/glideslope plan, couples FA's autopilot + auto-thrust,
 * and disconnects at the configured decision height.
 */
public final class IlsController {
    private static final double CAPTURE_RANGE = 600.0;
    private static final double CAPTURE_LATERAL = 120.0;
    private static final double CAPTURE_ALIGNMENT = 40.0;

    /** Ticks allowed to trim the engine to the arrival airport's landing thrust before releasing. */
    private static final int THRUST_HOLD_TIMEOUT_TICKS = 40;
    private static final float THRUST_HOLD_TOLERANCE = 0.05f;

    private static boolean enabled;
    private static boolean prompted;
    private static String promptText;
    private static String transientText;
    private static long transientUntil;
    private static boolean aboveDecision;
    private static boolean outerPassed;
    private static boolean innerPassed;
    private static String airportId;
    private static IlsApproach activeApproach;
    private static int decisionY;
    private static boolean thrustHoldActive;
    private static int thrustHoldTicks;
    private static float thrustHoldTarget = Float.NaN;

    private IlsController() {
    }

    public static boolean isEnabled() {
        return enabled;
    }

    /** Latest "ILS can be armed" message, kept for the F1-hidden HUD. */
    public static String promptText() {
        return promptText;
    }

    /** Latest transient ILS message (capture/disconnect/failure) for the F1-hidden HUD. */
    public static String transientText() {
        return System.currentTimeMillis() < transientUntil ? transientText : null;
    }

    public static void setEnabled(boolean value) {
        if (!value) {
            disable(true);
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null) {
            fail(minecraft, "盲降需要进入世界后才能接通");
            return;
        }
        if (!PilotView.inVehicle()) {
            fail(minecraft, "盲降需要驾驶 FMTM 载具");
            return;
        }
        if (PilotView.onGround()) {
            fail(minecraft, "盲降需要离地后接通");
            return;
        }
        RoutePlan plan = PlanManager.current();
        if (plan == null || !plan.isComplete()) {
            fail(minecraft, "盲降需要完整计划：起飞机场 → 导航点 → 落地机场");
            return;
        }
        NavData data = NavDataStore.data();
        NavData.Airport arrival = data.airport(plan.arrival);
        if (arrival == null) {
            fail(minecraft, "盲降的落地机场不在当前导航数据中");
            return;
        }
        IlsApproach approach = resolveApproach(plan, data, arrival);
        if (approach == null) {
            fail(minecraft, "盲降需要跑道数据，或至少一个导航点来推导航向");
            return;
        }
        double dx = PilotView.x() - approach.thresholdX();
        double dz = PilotView.z() - approach.thresholdZ();
        double distance = Math.hypot(dx, dz);
        if (distance < 150.0) {
            fail(minecraft, "距离入口太近，先复飞或重新进近");
            return;
        }
        double pathY = glidePathY(approach, distance);
        if (PilotView.y() > pathY + 30.0) {
            fail(minecraft, "高于下滑道 " + Math.round(PilotView.y() - pathY) + " 格，先下降到约 "
                    + Math.round(pathY) + " 格");
            return;
        }
        if (PilotView.y() < pathY - 80.0) {
            fail(minecraft, "低于下滑道 " + Math.round(pathY - PilotView.y()) + " 格，先爬升到约 "
                    + Math.round(pathY) + " 格");
            return;
        }
        if (!FlightAssistantControlBridge.isReady()) {
            fail(minecraft, "FlightAssistant 尚未就绪");
            return;
        }
        if (!FlightPlanAdapter.activateIls(plan, approach)) {
            fail(minecraft, "盲降计划生成失败，查看日志");
            return;
        }
        FlightAssistantControlBridge.setFlightDirectors(true);
        FlightAssistantControlBridge.setAutoThrust(true);
        FlightAssistantControlBridge.setAutopilot(true);
        FlightAssistantControlBridge.setThrustMode(2);
        FlightAssistantControlBridge.setVerticalMode(2);
        FlightAssistantControlBridge.setLateralMode(2);
        if (!FlightAssistantControlBridge.getAutopilot() || !FlightAssistantControlBridge.getAutoThrust()) {
            fail(minecraft, "自动驾驶/自动油门无法保持接通，请检查安全开关和飞行保护");
            return;
        }
        enabled = true;
        prompted = true;
        promptText = null;
        aboveDecision = PilotView.y() > approach.elevation() + approach.decisionHeight();
        outerPassed = distance <= IlsProfile.OUTER_DISTANCE;
        innerPassed = distance <= IlsProfile.INNER_DISTANCE;
        airportId = arrival.id;
        activeApproach = approach;
        decisionY = approach.elevation() + approach.decisionHeight();
        notify(minecraft, "盲降已接通：" + approach.label() + " / DH " + approach.decisionHeight(), 4500);
        BetterElytraFlight.LOGGER.info("ILS coupled to {} at DH {}", approach.label(), approach.decisionHeight());
    }

    private static IlsApproach resolveApproach(RoutePlan plan, NavData data, NavData.Airport arrival) {
        NavData.Runway runway = arrival.runway;
        if (runway == null) {
            runway = derivedRunway(plan, data, arrival);
        }
        if (runway == null) {
            return null;
        }
        if (runway.ends == null || runway.ends.isEmpty()) {
            return new IlsApproach(arrival.displayName(), arrival.x, arrival.z, arrival.elevation,
                    runway.heading, runway.glideslope, runway.decisionHeight, arrival.landingThrust,
                    arrival.approachSpeedOrDefault());
        }

        int playerHeading = compassHeading();
        IlsApproach best = null;
        double bestScore = Double.MAX_VALUE;
        for (NavData.End end : runway.ends) {
            if (end == null) {
                continue;
            }
            int heading = end.heading == null ? runway.heading : end.heading;
            double dx = PilotView.x() - end.x;
            double dz = PilotView.z() - end.z;
            double distance = Math.hypot(dx, dz);
            double alignment = Math.abs(Mth.wrapDegrees(playerHeading - heading));
            double forwardX = Math.sin(Math.toRadians(heading));
            double forwardZ = -Math.cos(Math.toRadians(heading));
            double along = dx * forwardX + dz * forwardZ;
            double score = distance + alignment * 4.0 + (along > 20.0 ? 1000.0 : 0.0);
            if (score < bestScore) {
                bestScore = score;
                best = new IlsApproach(
                        arrival.displayName() + " " + end.displayName(),
                        end.x, end.z, end.elevation, heading,
                        runway.glideslope, runway.decisionHeight, arrival.landingThrust,
                        arrival.approachSpeedOrDefault());
            }
        }
        return best;
    }

    private static int compassHeading() {
        return PilotView.heading();
    }

    private static NavData.Runway derivedRunway(RoutePlan plan, NavData data, NavData.Airport arrival) {
        if (plan.navaids.isEmpty()) {
            return null;
        }
        NavData.Navaid last = data.navaid(plan.navaids.get(plan.navaids.size() - 1));
        if (last == null) {
            return null;
        }
        double dx = arrival.x - last.x;
        double dz = arrival.z - last.z;
        if (Math.abs(dx) < 0.01 && Math.abs(dz) < 0.01) {
            return null;
        }
        int rawHeading = (int) Math.round(Math.toDegrees(Math.atan2(dx, -dz)));
        int heading = Math.floorMod(Math.round(rawHeading / 90.0f) * 90, 360);
        return new NavData.Runway(heading, 3.0f, 10);
    }

    public static void tick() {
        if (!enabled) {
            updatePrompt();
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            enabled = false;
            return;
        }
        if (!PilotView.inVehicle()) {
            disable(false);
            return;
        }
        RoutePlan plan = PlanManager.current();
        if (plan == null || plan.arrival == null || !plan.arrival.equals(airportId)) {
            disable(false);
            return;
        }
        if (FlightAssistantControlBridge.isReady()
                && (!FlightAssistantControlBridge.getAutopilot() || !FlightAssistantControlBridge.getAutoThrust())) {
            enabled = false;
            return;
        }
        if (activeApproach == null) {
            disable(false);
            return;
        }
        double dx = PilotView.x() - activeApproach.thresholdX();
        double dz = PilotView.z() - activeApproach.thresholdZ();
        double distance = Math.hypot(dx, dz);
        if (!outerPassed && distance <= IlsProfile.OUTER_DISTANCE) {
            outerPassed = true;
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(
                    CalloutSounds.MARKER_OUTER, 0.7f));
        }
        if (!innerPassed && distance <= IlsProfile.INNER_DISTANCE) {
            innerPassed = true;
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(
                    CalloutSounds.MARKER_INNER, 0.8f));
        }
        if (PilotView.y() > decisionY) {
            aboveDecision = true;
        } else if (aboveDecision && distance < 600.0) {
            // Disconnect at DH, but leave the engine at the arrival airport's landing thrust
            // instead of letting it fall back to idle (the platform holds the engine target while
            // the throttle axis is zero, so trimming it first makes the hand-over survivable).
            if (!thrustHoldActive) {
                beginThrustHold(activeApproach);
            }
            if (thrustHoldSettled()) {
                disable(true);
                notify(minecraft, "盲降断开，人工拉平", 5000);
            }
        }
    }

    private static void beginThrustHold(IlsApproach approach) {
        thrustHoldActive = true;
        thrustHoldTicks = 0;
        float target = approach == null ? Float.NaN : approach.landingThrust();
        thrustHoldTarget = Float.isFinite(target) ? Mth.clamp(target, 0.0f, 1.0f) : Float.NaN;
        FAMcooControl.holdThrottle(thrustHoldTarget);
        BetterElytraFlight.LOGGER.info("ILS decision height: holding landing thrust {} before disconnect",
                thrustHoldTarget);
    }

    /** @return true once the engine reaches the landing thrust (or the hold timed out). */
    private static boolean thrustHoldSettled() {
        if (!thrustHoldActive) {
            return true;
        }
        if (!Float.isFinite(thrustHoldTarget)) {
            return true;
        }
        if (++thrustHoldTicks > THRUST_HOLD_TIMEOUT_TICKS) {
            BetterElytraFlight.LOGGER.info("ILS decision height: landing thrust hold timed out at {}",
                    FAMcooMode.vehicleState.engineTarget);
            return true;
        }
        float actual = FAMcooMode.vehicleState.engineTarget;
        return Float.isFinite(actual) && Math.abs(actual - thrustHoldTarget) <= THRUST_HOLD_TOLERANCE;
    }

    private static void updatePrompt() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null) {
            prompted = false;
            promptText = null;
            return;
        }
        if (!PilotView.inVehicle()) {
            prompted = false;
            promptText = null;
            return;
        }
        if (PilotView.onGround()) {
            prompted = false;
            promptText = null;
            return;
        }
        RoutePlan plan = PlanManager.current();
        if (plan == null || !plan.isComplete()) {
            prompted = false;
            promptText = null;
            return;
        }
        NavData data = NavDataStore.data();
        NavData.Airport arrival = data.airport(plan.arrival);
        IlsApproach approach = arrival == null ? null : resolveApproach(plan, data, arrival);
        if (approach == null) {
            prompted = false;
            promptText = null;
            return;
        }
        double dx = PilotView.x() - approach.thresholdX();
        double dz = PilotView.z() - approach.thresholdZ();
        double distance = Math.hypot(dx, dz);
        double forwardX = Math.sin(Math.toRadians(approach.heading()));
        double forwardZ = -Math.cos(Math.toRadians(approach.heading()));
        double along = dx * forwardX + dz * forwardZ;
        double lateral = Math.abs(dx * forwardZ - dz * forwardX);
        double alignment = Math.abs(Mth.wrapDegrees(compassHeading() - approach.heading()));
        double pathY = glidePathY(approach, distance);
        double vertical = PilotView.y() - pathY;

        boolean inRange = distance >= 30.0
                && distance <= CAPTURE_RANGE
                && along <= -30.0
                && lateral <= CAPTURE_LATERAL
                && alignment <= CAPTURE_ALIGNMENT
                && vertical <= 30.0
                && vertical >= -45.0;
        if (!inRange) {
            prompted = false;
            promptText = null;
            return;
        }
        if (!prompted) {
            prompted = true;
            promptText = "盲降可接通：" + approach.label() + "，距入口 " + Math.round(distance) + " 格";
            player.sendOverlayMessage(Component.literal(promptText));
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(
                    CalloutSounds.ILS_CAPTURE, 0.75f));
            BetterElytraFlight.LOGGER.info("ILS capture window entered: {} distance={} lateral={}",
                    approach.label(), Math.round(distance), Math.round(lateral));
        }
    }

    private static double glidePathY(IlsApproach approach, double distance) {
        return IlsProfile.altitude(approach, distance);
    }

    private static void fail(Minecraft minecraft, String message) {
        BetterElytraFlight.LOGGER.warn(message);
        notify(minecraft, message, 4000);
    }

    private static void notify(Minecraft minecraft, String message, int durationMs) {
        transientText = message;
        transientUntil = System.currentTimeMillis() + durationMs;
        if (minecraft.player != null) {
            minecraft.player.sendOverlayMessage(Component.literal(message));
        }
    }

    private static void disable(boolean turnOffAutopilot) {
        enabled = false;
        aboveDecision = false;
        prompted = false;
        promptText = null;
        outerPassed = false;
        innerPassed = false;
        airportId = null;
        activeApproach = null;
        thrustHoldActive = false;
        thrustHoldTicks = 0;
        thrustHoldTarget = Float.NaN;
        FAMcooControl.clearThrottleHold();
        if (turnOffAutopilot && FlightAssistantControlBridge.isReady()) {
            FlightAssistantControlBridge.setAutopilot(false);
            FlightAssistantControlBridge.setAutoThrust(false);
        }
    }
}
