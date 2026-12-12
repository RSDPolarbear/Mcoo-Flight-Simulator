package dev.betterelytra.integration;

import dev.betterelytra.BetterElytraFlight;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Reflective access to FlightAssistant's computer bus, module controllers and flight plan.
 * Kept optional and defensive: if FA is absent, {@link #isReady()} stays false.
 */
public final class FlightAssistantControlBridge {
    private static boolean ready;

    private static Object computerHost;
    private static Object displayHost;
    private static Object autoflight;
    private static Object planComputer;
    private static Object thrustComputer;

    private static Class<?> autoflightClass;
    private static Class<?> flightPlanClass;
    private static Class<?> moduleControllerClass;
    private static Class<?> jsonClass;

    private static Method identifiersMethod;
    private static Method isEnabledMethod;
    private static Method setEnabledMethod;
    private static Method isFaultedMethod;

    private static Method getThrustModeMethod;
    private static Method setThrustModeMethod;
    private static Method getVerticalModeMethod;
    private static Method setVerticalModeMethod;
    private static Method getLateralModeMethod;
    private static Method setLateralModeMethod;
    private static Method getFlightDirectorsMethod;
    private static Method setFlightDirectorsMethod;
    private static Method getAutoThrustMethod;
    private static Method setAutoThrustMethod;
    private static Method getAutopilotMethod;
    private static Method setAutopilotMethod;
    private static Method getThrustCurrentMethod;
    private static Method setThrustTargetMethod;
    private static Method getClimbThrustMethod;
    private static Method setClimbThrustMethod;
    private static Method getCruiseThrustMethod;
    private static Method setCruiseThrustMethod;
    private static Method getDescendThrustMethod;
    private static Method setDescendThrustMethod;

    private static Class<?> speedModeClass;
    private static Class<?> profileModeClass;
    private static Class<?> pitchModeClass;
    private static Class<?> altitudeModeClass;
    private static Class<?> headingModeClass;
    private static Class<?> coordinatesModeClass;

    // Local copy of the autoflight targets, applied to FA whenever they change.
    private static int thrustMode = 2;
    private static int verticalMode = 2;
    private static int lateralMode = 2;
    private static int targetSpeed = 15;
    private static int climbPercent = 100;
    private static int cruisePercent = 90;
    private static int descendPercent = 30;
    private static float targetPitch = 5.0f;
    private static int targetAltitude = 0;
    private static int targetHeading = 360;
    private static int targetX = 0;
    private static int targetZ = 0;

    private FlightAssistantControlBridge() {
    }

    public static boolean isReady() {
        return ready;
    }

    public static Object planComputer() {
        return ready ? planComputer : null;
    }

    public static float getThrustCurrent() {
        if (!ready || getThrustCurrentMethod == null) {
            return 0.0f;
        }
        try {
            return (Float) getThrustCurrentMethod.invoke(thrustComputer);
        } catch (Throwable throwable) {
            BetterElytraFlight.LOGGER.warn("Could not read FlightAssistant thrust", throwable);
            return 0.0f;
        }
    }

    public static void setManualThrust(float target) {
        if (!ready || setThrustTargetMethod == null) {
            return;
        }
        try {
            float clamped = Math.max(0.0f, Math.min(1.0f, target));
            setThrustTargetMethod.invoke(thrustComputer, clamped, null);
        } catch (Throwable throwable) {
            BetterElytraFlight.LOGGER.warn("Could not set FlightAssistant thrust", throwable);
        }
    }

    public record ModuleRef(Object controller, Identifier id, Component label, boolean computer) {
    }

    public static void init() {
        if (!FlightAssistantBridge.isPresent()) {
            return;
        }
        try {
            Class<?> computerHostClass = Class.forName("ru.octol1ttle.flightassistant.impl.computer.ComputerHost");
            computerHost = computerHostClass.getField("INSTANCE").get(null);
            Class<?> displayHostClass = Class.forName("ru.octol1ttle.flightassistant.impl.display.HudDisplayHost");
            displayHost = displayHostClass.getField("INSTANCE").get(null);

            Class<?> busClass = Class.forName("ru.octol1ttle.flightassistant.api.computer.ComputerBus");
            autoflight = busClass.getMethod("getAutoflight").invoke(computerHost);
            planComputer = busClass.getMethod("getPlan").invoke(computerHost);
            thrustComputer = busClass.getMethod("getThrust").invoke(computerHost);
            autoflightClass = autoflight.getClass();
            Class<?> controlInputClass = Class.forName("ru.octol1ttle.flightassistant.api.autoflight.ControlInput");
            getThrustCurrentMethod = thrustComputer.getClass().getMethod("getCurrent");
            setThrustTargetMethod = thrustComputer.getClass().getMethod("setTarget", float.class, controlInputClass);
            getClimbThrustMethod = autoflightClass.getMethod("getClimbThrust");
            setClimbThrustMethod = autoflightClass.getMethod("setClimbThrust", float.class);
            getCruiseThrustMethod = autoflightClass.getMethod("getCruiseThrust");
            setCruiseThrustMethod = autoflightClass.getMethod("setCruiseThrust", float.class);
            getDescendThrustMethod = autoflightClass.getMethod("getDescendThrust");
            setDescendThrustMethod = autoflightClass.getMethod("setDescendThrust", float.class);

            Class<?> thrustModeClass = Class.forName("ru.octol1ttle.flightassistant.impl.computer.autoflight.AutoFlightComputer$ThrustMode");
            Class<?> verticalModeClass = Class.forName("ru.octol1ttle.flightassistant.impl.computer.autoflight.AutoFlightComputer$VerticalMode");
            Class<?> lateralModeClass = Class.forName("ru.octol1ttle.flightassistant.impl.computer.autoflight.AutoFlightComputer$LateralMode");

            getThrustModeMethod = autoflightClass.getMethod("getSelectedThrustMode");
            setThrustModeMethod = autoflightClass.getMethod("setSelectedThrustMode", thrustModeClass);
            getVerticalModeMethod = autoflightClass.getMethod("getSelectedVerticalMode");
            setVerticalModeMethod = autoflightClass.getMethod("setSelectedVerticalMode", verticalModeClass);
            getLateralModeMethod = autoflightClass.getMethod("getSelectedLateralMode");
            setLateralModeMethod = autoflightClass.getMethod("setSelectedLateralMode", lateralModeClass);

            getFlightDirectorsMethod = autoflightClass.getMethod("getFlightDirectors");
            setFlightDirectorsMethod = autoflightClass.getMethod("setFlightDirectors", boolean.class);
            getAutoThrustMethod = autoflightClass.getMethod("getAutoThrust");
            setAutoThrustMethod = autoflightClass.getMethod("setAutoThrust", boolean.class, Boolean.class);
            getAutopilotMethod = autoflightClass.getMethod("getAutopilot");
            setAutopilotMethod = autoflightClass.getMethod("setAutoPilot", boolean.class, Boolean.class);

            speedModeClass = Class.forName("ru.octol1ttle.flightassistant.impl.computer.autoflight.modes.SpeedThrustMode");
            profileModeClass = Class.forName("ru.octol1ttle.flightassistant.impl.computer.autoflight.modes.VerticalProfileThrustMode");
            pitchModeClass = Class.forName("ru.octol1ttle.flightassistant.impl.computer.autoflight.modes.PitchVerticalMode");
            altitudeModeClass = Class.forName("ru.octol1ttle.flightassistant.impl.computer.autoflight.modes.SelectedAltitudeVerticalMode");
            headingModeClass = Class.forName("ru.octol1ttle.flightassistant.impl.computer.autoflight.modes.HeadingLateralMode");
            coordinatesModeClass = Class.forName("ru.octol1ttle.flightassistant.impl.computer.autoflight.modes.DirectCoordinatesLateralMode");

            moduleControllerClass = Class.forName("ru.octol1ttle.flightassistant.api.ModuleController");
            identifiersMethod = moduleControllerClass.getMethod("identifiers");
            isEnabledMethod = moduleControllerClass.getMethod("isEnabled", Identifier.class);
            setEnabledMethod = moduleControllerClass.getMethod("setEnabled", Identifier.class, boolean.class);
            isFaultedMethod = moduleControllerClass.getMethod("isFaulted", Identifier.class);

            flightPlanClass = Class.forName("ru.octol1ttle.flightassistant.impl.computer.autoflight.FlightPlanComputer$FlightPlan");
            jsonClass = Class.forName("kotlinx.serialization.json.Json");

            readCurrentState();
            ready = true;
            BetterElytraFlight.LOGGER.info("FlightAssistant control bridge ready");
        } catch (Throwable throwable) {
            BetterElytraFlight.LOGGER.warn("FlightAssistant control bridge unavailable", throwable);
        }
    }

    private static void readCurrentState() throws ReflectiveOperationException {
        climbPercent = Math.round((Float) getClimbThrustMethod.invoke(autoflight) * 100.0f);
        cruisePercent = Math.round((Float) getCruiseThrustMethod.invoke(autoflight) * 100.0f);
        descendPercent = Math.round((Float) getDescendThrustMethod.invoke(autoflight) * 100.0f);

        Object thrust = getThrustModeMethod.invoke(autoflight);
        if (thrust == null) {
            thrustMode = 2;
        } else if (speedModeClass.isInstance(thrust)) {
            thrustMode = 0;
            targetSpeed = (Integer) speedModeClass.getMethod("getTargetSpeed").invoke(thrust);
        } else if (profileModeClass.isInstance(thrust)) {
            thrustMode = 1;
            climbPercent = Math.round((Float) profileModeClass.getMethod("getClimbThrust").invoke(thrust) * 100.0f);
            descendPercent = Math.round((Float) profileModeClass.getMethod("getDescendThrust").invoke(thrust) * 100.0f);
        }

        Object vertical = getVerticalModeMethod.invoke(autoflight);
        if (vertical == null) {
            verticalMode = 2;
        } else if (pitchModeClass.isInstance(vertical)) {
            verticalMode = 0;
            targetPitch = (Float) pitchModeClass.getMethod("getTargetPitch").invoke(vertical);
        } else if (altitudeModeClass.isInstance(vertical)) {
            verticalMode = 1;
            targetAltitude = (Integer) altitudeModeClass.getMethod("getTargetAltitude").invoke(vertical);
        }

        Object lateral = getLateralModeMethod.invoke(autoflight);
        if (lateral == null) {
            lateralMode = 2;
        } else if (headingModeClass.isInstance(lateral)) {
            lateralMode = 0;
            targetHeading = (Integer) headingModeClass.getMethod("getTargetHeading").invoke(lateral);
        } else if (coordinatesModeClass.isInstance(lateral)) {
            lateralMode = 1;
            targetX = (Integer) coordinatesModeClass.getMethod("getTargetX").invoke(lateral);
            targetZ = (Integer) coordinatesModeClass.getMethod("getTargetZ").invoke(lateral);
        }
    }

    public static void apply() {
        if (!ready) {
            return;
        }
        try {
            setClimbThrustMethod.invoke(autoflight, climbPercent / 100.0f);
            setCruiseThrustMethod.invoke(autoflight, cruisePercent / 100.0f);
            setDescendThrustMethod.invoke(autoflight, descendPercent / 100.0f);

            Object thrust = switch (thrustMode) {
                case 0 -> speedModeClass.getConstructor(int.class, Component.class).newInstance(targetSpeed, null);
                case 1 -> profileModeClass.getConstructor(float.class, float.class, Component.class)
                        .newInstance(climbPercent / 100.0f, descendPercent / 100.0f, null);
                default -> null;
            };
            setThrustModeMethod.invoke(autoflight, thrust);

            Object vertical = switch (verticalMode) {
                case 0 -> pitchModeClass.getConstructor(float.class, Component.class).newInstance(targetPitch, null);
                case 1 -> altitudeModeClass.getConstructor(int.class, Component.class).newInstance(targetAltitude, null);
                default -> null;
            };
            setVerticalModeMethod.invoke(autoflight, vertical);

            Object lateral = switch (lateralMode) {
                case 0 -> headingModeClass.getConstructor(int.class, Component.class).newInstance(targetHeading, null);
                case 1 -> coordinatesModeClass.getConstructor(int.class, int.class, Component.class)
                        .newInstance(targetX, targetZ, null);
                default -> null;
            };
            setLateralModeMethod.invoke(autoflight, lateral);
        } catch (Throwable throwable) {
            BetterElytraFlight.LOGGER.warn("Could not apply FlightAssistant autoflight targets", throwable);
        }
    }

    public static List<ModuleRef> displays() {
        return modules(displayHost, "menu.flightassistant.system.name.hud", false);
    }

    public static List<ModuleRef> computers() {
        return modules(computerHost, "menu.flightassistant.system.name.computer", true);
    }

    public static List<ModuleRef> displayModules() {
        return displays();
    }

    public static List<ModuleRef> computerModules() {
        return computers();
    }

    private static String chineseName(Identifier identifier, boolean computer) {
        String namespace = identifier.getNamespace();
        String path = identifier.getPath();
        if (!computer) {
            if (!"flightassistant".equals(namespace)) {
                return null;
            }
            return switch (path) {
                case "alert" -> "警报";
                case "altitude" -> "高度";
                case "attitude" -> "姿态";
                case "automation_modes" -> "自动化模式";
                case "coordinates" -> "坐标";
                case "course_deviation" -> "航向偏离";
                case "elytra_durability" -> "鞘翅耐久度";
                case "flight_directors" -> "飞行指引器";
                case "flight_path" -> "飞行路径";
                case "heading" -> "航向";
                case "radar_altitude" -> "雷达高度";
                case "speed" -> "速度";
                case "status" -> "状态";
                case "velocity_components" -> "地速与垂速";
                default -> null;
            };
        }
        if (!"flightassistant".equals(namespace)) {
            return null;
        }
        return switch (path) {
            case "air_data" -> "大气数据";
            case "hud_display_data" -> "HUD数据";
            case "alert" -> "警报";
            case "chunk_status" -> "区块状态";
            case "elytra_status" -> "鞘翅状态";
            case "flight_protections" -> "飞行保护";
            case "ground_proximity" -> "近地警报";
            case "vehicle_envelope" -> "载具包线";
            case "stall" -> "失速";
            case "void_proximity" -> "虚空邻近";
            case "auto_flight" -> "自动飞行";
            case "firework" -> "烟花";
            case "flight_plan" -> "飞行计划";
            case "heading" -> "航向";
            case "pitch" -> "俯仰";
            case "roll" -> "翻滚";
            case "thrust" -> "推力";
            default -> null;
        };
    }

    private static List<ModuleRef> modules(Object controller, String prefix, boolean computer) {        List<ModuleRef> result = new ArrayList<>();
        if (!ready || controller == null) {
            return result;
        }
        try {
            Set<?> ids = (Set<?>) identifiersMethod.invoke(controller);
            for (Object id : ids) {
                if (id instanceof Identifier identifier) {
                    // The cockpit panel exposes FlightAssistant's own built-in modules only. Other
                    // mods can register extra computers into the FlightAssistant bus (upstream FA's
                    // own Do a Barrel Roll compatibility adds `do_a_barrel_roll:roll` and
                    // `do_a_barrel_roll:thrust` when DaBR is installed); those belong to that mod,
                    // not to this panel, and they used to overflow the COMPUTERS card.
                    if (!"flightassistant".equals(identifier.getNamespace())) {
                        continue;
                    }
                    String raw = Component.translatable(prefix + "." + identifier).getString();
                    String clean = raw;
                    if (computer) {
                        if (clean.endsWith("计算机")) {
                            clean = clean.substring(0, clean.length() - 3);
                        } else if (clean.endsWith("计算器")) {
                            clean = clean.substring(0, clean.length() - 3);
                        } else if (clean.endsWith(" computer")) {
                            clean = clean.substring(0, clean.length() - " computer".length());
                        }
                    } else {
                        if (clean.startsWith("显示")) {
                            clean = clean.substring(2);
                        } else if (clean.endsWith(" display")) {
                            clean = clean.substring(0, clean.length() - " display".length());
                        }
                    }
                    String chinese = chineseName(identifier, computer);
                    result.add(new ModuleRef(controller, identifier,
                            Component.literal(chinese != null ? chinese : clean), computer));
                }
            }
        } catch (Throwable throwable) {
            BetterElytraFlight.LOGGER.warn("Could not read FlightAssistant modules", throwable);
        }
        return result;
    }

    public static boolean isEnabled(ModuleRef module) {
        try {
            return (Boolean) isEnabledMethod.invoke(module.controller(), module.id());
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static boolean isFaulted(ModuleRef module) {
        try {
            return (Boolean) isFaultedMethod.invoke(module.controller(), module.id());
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static void setEnabled(ModuleRef module, boolean enabled) {
        try {
            setEnabledMethod.invoke(module.controller(), module.id(), enabled);
        } catch (Throwable throwable) {
            BetterElytraFlight.LOGGER.warn("Could not toggle FlightAssistant module {}", module.id(), throwable);
        }
    }

    public static boolean getFlightDirectors() {
        return getBoolean(getFlightDirectorsMethod);
    }

    public static void setFlightDirectors(boolean value) {
        try {
            setFlightDirectorsMethod.invoke(autoflight, value);
        } catch (Throwable throwable) {
            BetterElytraFlight.LOGGER.warn("Could not set flight directors", throwable);
        }
    }

    public static boolean getAutoThrust() {
        return getBoolean(getAutoThrustMethod);
    }

    public static void setAutoThrust(boolean value) {
        try {
            setAutoThrustMethod.invoke(autoflight, value, Boolean.FALSE);
        } catch (Throwable throwable) {
            BetterElytraFlight.LOGGER.warn("Could not set auto thrust", throwable);
        }
    }

    public static boolean getAutopilot() {
        return getBoolean(getAutopilotMethod);
    }

    public static void setAutopilot(boolean value) {
        try {
            setAutopilotMethod.invoke(autoflight, value, Boolean.FALSE);
        } catch (Throwable throwable) {
            BetterElytraFlight.LOGGER.warn("Could not set autopilot", throwable);
        }
    }

    private static boolean getBoolean(Method method) {
        if (!ready || method == null) {
            return false;
        }
        try {
            return (Boolean) method.invoke(autoflight);
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static int getThrustMode() {
        return thrustMode;
    }

    public static void setThrustMode(int mode) {
        thrustMode = mode;
        apply();
    }

    public static int getVerticalMode() {
        return verticalMode;
    }

    public static void setVerticalMode(int mode) {
        verticalMode = mode;
        apply();
    }

    public static int getLateralMode() {
        return lateralMode;
    }

    public static void setLateralMode(int mode) {
        lateralMode = mode;
        apply();
    }

    public static int getTargetSpeed() {
        return targetSpeed;
    }

    public static void setTargetSpeed(int value) {
        targetSpeed = value;
        apply();
    }

    public static int getClimbPercent() {
        return climbPercent;
    }

    public static void setClimbPercent(int value) {
        climbPercent = Math.max(0, Math.min(100, value));
        apply();
    }

    public static int getCruisePercent() {
        return cruisePercent;
    }

    public static void setCruisePercent(int value) {
        cruisePercent = Math.max(0, Math.min(100, value));
        apply();
    }

    public static int getDescendPercent() {
        return descendPercent;
    }

    public static void setDescendPercent(int value) {
        descendPercent = Math.max(0, Math.min(100, value));
        apply();
    }

    public static float getTargetPitch() {
        return targetPitch;
    }

    public static void setTargetPitch(float value) {
        targetPitch = value;
        apply();
    }

    public static int getTargetAltitude() {
        return targetAltitude;
    }

    public static void setTargetAltitude(int value) {
        targetAltitude = value;
        apply();
    }

    public static int getTargetHeading() {
        return targetHeading;
    }

    public static void setTargetHeading(int value) {
        targetHeading = value;
        apply();
    }

    public static int getTargetX() {
        return targetX;
    }

    public static void setTargetX(int value) {
        targetX = value;
        apply();
    }

    public static int getTargetZ() {
        return targetZ;
    }

    public static void setTargetZ(int value) {
        targetZ = value;
        apply();
    }

    public static Screen createDepartureScreen(Screen parent) {
        return createFlightPlanScreen(parent, "ru.octol1ttle.flightassistant.screen.fms.departure.DepartureScreen");
    }

    public static Screen createEnrouteScreen(Screen parent) {
        return createFlightPlanScreen(parent, "ru.octol1ttle.flightassistant.screen.fms.enroute.EnrouteScreen");
    }

    public static Screen createArrivalScreen(Screen parent) {
        return createFlightPlanScreen(parent, "ru.octol1ttle.flightassistant.screen.fms.arrival.ArrivalScreen");
    }

    private static Screen createFlightPlanScreen(Screen parent, String className) {
        try {
            Class<?> screenClass = Class.forName(className);
            Constructor<?> constructor = screenClass.getConstructor(Screen.class);
            return (Screen) constructor.newInstance(parent);
        } catch (Throwable throwable) {
            BetterElytraFlight.LOGGER.warn("Could not open FlightAssistant screen {}", className, throwable);
            return null;
        }
    }

    public static void saveFlightPlan() {
        if (!ready) {
            return;
        }
        ByteBuffer utf8 = MemoryUtil.memUTF8(".json");
        PointerBuffer patterns = PointerBuffer.create(utf8);
        try {
            Path directory = FabricLoader.getInstance().getConfigDir().resolve("flightassistant/plans");
            Files.createDirectories(directory);
            String selected = TinyFileDialogs.tinyfd_saveFileDialog("Save flight plan",
                    directory.resolve("flight_plan.json").toAbsolutePath().toString(), patterns, "Flight plans");
            if (selected == null) {
                return;
            }
            Object plan = flightPlanClass.getConstructor(planComputer.getClass()).newInstance(planComputer);
            Object companion = flightPlanClass.getField("Companion").get(null);
            Object serializer = companion.getClass().getMethod("serializer").invoke(companion);
            Object json = jsonClass.getField("Default").get(null);
            String text = (String) jsonClass.getMethod("encodeToString", Class.forName("kotlinx.serialization.SerializationStrategy"), Object.class)
                    .invoke(json, serializer, plan);
            Files.writeString(Path.of(selected), text);
            BetterElytraFlight.LOGGER.info("Saved flight plan to {}", selected);
        } catch (Throwable throwable) {
            BetterElytraFlight.LOGGER.warn("Could not save flight plan", throwable);
        } finally {
            patterns.free();
            MemoryUtil.memFree(utf8);
        }
    }

    public static void loadFlightPlan() {
        if (!ready) {
            return;
        }
        ByteBuffer utf8 = MemoryUtil.memUTF8(".json");
        PointerBuffer patterns = PointerBuffer.create(utf8);
        try {
            Path directory = FabricLoader.getInstance().getConfigDir().resolve("flightassistant/plans");
            Files.createDirectories(directory);
            String selected = TinyFileDialogs.tinyfd_openFileDialog("Load flight plan",
                    directory.resolve("flight_plan.json").toAbsolutePath().toString(), patterns, "Flight plans", false);
            if (selected == null) {
                return;
            }
            Object companion = flightPlanClass.getField("Companion").get(null);
            Object serializer = companion.getClass().getMethod("serializer").invoke(companion);
            Object json = jsonClass.getField("Default").get(null);
            Object plan = jsonClass.getMethod("decodeFromString", Class.forName("kotlinx.serialization.DeserializationStrategy"), String.class)
                    .invoke(json, serializer, Files.readString(Path.of(selected)));
            planComputer.getClass().getMethod("load", flightPlanClass).invoke(planComputer, plan);
            BetterElytraFlight.LOGGER.info("Loaded flight plan from {}", selected);
        } catch (Throwable throwable) {
            BetterElytraFlight.LOGGER.warn("Could not load flight plan", throwable);
        } finally {
            patterns.free();
            MemoryUtil.memFree(utf8);
        }
    }
}
