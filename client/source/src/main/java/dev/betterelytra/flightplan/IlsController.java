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

import java.util.Objects;

/**
 * Coupled straight-in ILS: uses the plan's explicit landing runway end when present,
 * otherwise anchors on the last approach navaid and finally scores every runway end by
 * position/heading. Builds a synthetic localizer/glideslope plan on the fixed 3 degree
 * profile, couples FA's autopilot + auto-thrust, and disconnects at the configured
 * decision height.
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
    private static String planRunwayId;
    private static String planEndId;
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
        Resolved resolved = resolveApproach(plan, data, arrival);
        IlsApproach approach = resolved == null ? null : resolved.approach();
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
        planRunwayId = plan.arrivalRunwayId;
        planEndId = plan.arrivalEndId;
        activeApproach = approach;
        decisionY = approach.elevation() + approach.decisionHeight();
        notify(minecraft, "盲降已接通：" + approach.label() + " / DH " + approach.decisionHeight(), 4500);
        BetterElytraFlight.LOGGER.info("ILS coupled to {} at DH {} (selection {})",
                approach.label(), approach.decisionHeight(), resolved.source());
    }

    private record Resolved(IlsApproach approach, String source) {
    }

    private static Resolved resolveApproach(RoutePlan plan, NavData data, NavData.Airport arrival) {
        String source;
        RunwaySelection.Candidate candidate = RunwaySelection.explicit(
                arrival, plan.arrivalRunwayId, plan.arrivalEndId);
        if (candidate != null) {
            source = "explicit " + plan.arrivalRunwayId + "/" + plan.arrivalEndId;
        } else {
            source = "auto";
            NavData.Navaid last = lastNavaid(plan, data);
            if (last != null) {
                candidate = RunwaySelection.boundToNavaid(arrival, last.id);
                if (candidate != null) {
                    source = "route navaid " + last.id;
                }
            }
            if (candidate == null) {
                candidate = RunwaySelection.liveScore(arrival, PilotView.x(), PilotView.z(), compassHeading());
                if (candidate != null) {
                    source = "live score";
                }
            }
        }
        if (candidate != null) {
            return new Resolved(toApproach(arrival, candidate), source);
        }
        Integer heading = derivedHeading(plan, data, arrival);
        if (heading == null) {
            return null;
        }
        IlsApproach derived = new IlsApproach(
                arrival.displayName() + " 按航线推算 " + heading + "°",
                arrival.x, arrival.z, arrival.elevation, heading,
                (float) IlsProfile.GLIDESLOPE_DEGREES, 10, arrival.landingThrust,
                arrival.approachSpeedOrDefault());
        return new Resolved(derived, "derived heading " + heading);
    }

    private static IlsApproach toApproach(NavData.Airport arrival, RunwaySelection.Candidate candidate) {
        return new IlsApproach(
                RunwaySelection.describe(arrival, candidate),
                candidate.thresholdX(arrival), candidate.thresholdZ(arrival),
                candidate.elevation(arrival), candidate.heading(),
                (float) IlsProfile.GLIDESLOPE_DEGREES, candidate.decisionHeight(),
                arrival.landingThrust, arrival.approachSpeedOrDefault());
    }

    private static int compassHeading() {
        return PilotView.heading();
    }

    private static NavData.Navaid lastNavaid(RoutePlan plan, NavData data) {
        if (plan == null || plan.navaids == null || plan.navaids.isEmpty() || data == null) {
            return null;
        }
        return data.navaid(plan.navaids.get(plan.navaids.size() - 1));
    }

    private static Integer derivedHeading(RoutePlan plan, NavData data, NavData.Airport arrival) {
        NavData.Navaid last = lastNavaid(plan, data);
        if (last == null) {
            return null;
        }
        return RunwaySelection.headingFrom(last.x, last.z, arrival.x, arrival.z);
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
        if (!Objects.equals(plan.arrivalRunwayId, planRunwayId)
                || !Objects.equals(plan.arrivalEndId, planEndId)) {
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
        Resolved resolved = arrival == null ? null : resolveApproach(plan, data, arrival);
        IlsApproach approach = resolved == null ? null : resolved.approach();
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
            BetterElytraFlight.LOGGER.info("ILS selection: {} ({})", approach.label(), resolved.source());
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
        planRunwayId = null;
        planEndId = null;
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
