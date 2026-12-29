package dev.betterelytra.gui;

import dev.betterelytra.BetterElytraFlight;
import dev.betterelytra.gui.vue.FaSettingsAotScene;
import dev.hiore.adapter262.HiOreScreen;
import dev.hiore.api.FitPolicy;
import dev.hiore.theme.Space;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import ru.octol1ttle.flightassistant.FAMcooConfigApi;
import ru.octol1ttle.flightassistant.config.options.GlobalOptions;
import ru.octol1ttle.flightassistant.config.options.SafetyOptions;

/**
 * FlightAssistant settings, rebuilt on HiOre 2.0 with a Vue 3 AOT page (Modern theme).
 * The old single long scroll page is now a small set of tabs; every change is saved immediately.
 */
public final class FaSettingsScreen extends HiOreScreen {
    private final Screen parent;
    private final FaSettingsAotScene page;

    public FaSettingsScreen(Screen parent) {
        this(parent, createPage(parent));
    }

    private FaSettingsScreen(Screen parent, FaSettingsAotScene page) {
        super(Component.literal("FlightAssistant 设置"), parent,
                page.scene().withFit(FitPolicy.NONE, Space.NONE));
        this.parent = parent;
        this.page = page;
    }

    @Override
    protected void init() {
        super.init();
        if (Boolean.getBoolean("betterelytra.debugLog")) {
            BetterElytraFlight.LOGGER.info("fa settings init: screen={}x{} fb={}x{} guiScale={}",
                    this.width, this.height,
                    Minecraft.getInstance().getWindow().getWidth(),
                    Minecraft.getInstance().getWindow().getHeight(),
                    Minecraft.getInstance().getWindow().getGuiScale());
        }
    }

    private static FaSettingsAotScene createPage(Screen parent) {
        return new FaSettingsAotScene(currentSettings(),
                Integer.getInteger("betterelytra.debugFaTab", 0), new SettingsHost(parent));
    }

    private static FaSettingsAotScene.Settings currentSettings() {
        GlobalOptions global = FAMcooConfigApi.global();
        SafetyOptions safety = FAMcooConfigApi.safety();
        return new FaSettingsAotScene.Settings(
                global.getAutomationsAllowedInOverlays(),
                safety.getConsiderInvulnerability(),
                safety.getElytraDurabilityAlertMode().ordinal(),
                safety.getElytraAutoOpen(),
                safety.getStallAlertMode().ordinal(),
                safety.getStallAlertMethod().ordinal(),
                safety.getStallLimitPitch(),
                safety.getStallAutoThrust(),
                safety.getVoidAlertMode().ordinal(),
                safety.getVoidLimitPitch(),
                safety.getVoidAutoThrust(),
                safety.getVoidAutoPitch(),
                safety.getSinkRateAlertMode().ordinal(),
                safety.getSinkRateAlertMethod().ordinal(),
                safety.getSinkRateLimitPitch(),
                safety.getSinkRateAutoThrust(),
                safety.getSinkRateAutoPitch(),
                safety.getObstacleAlertMode().ordinal(),
                safety.getObstacleAlertMethod().ordinal(),
                safety.getObstacleLimitPitch(),
                safety.getObstacleAutoThrust(),
                safety.getObstacleAutoPitch(),
                safety.getAltitudeLossAlert(),
                safety.getAltitudeLossAlertMethod().ordinal(),
                safety.getBelowGlideSlopeAlertMode().ordinal(),
                safety.getBelowGlideSlopeAlertMethod().ordinal(),
                safety.getFireworkExplosiveAlert(),
                safety.getFireworkLockExplosive(),
                safety.getFireworkLockObstacles());
    }

    @Override
    public void tick() {
        super.tick();
        if (host() != null && host().isMounted()) {
            this.page.sync(host().scene().tree());
        }
        DebugShot.maybeTake("fa");
    }

    @Override
    public void onClose() {
        FAMcooConfigApi.save();
        if (host() != null) {
            host().unmount();
        }
        if (this.minecraft != null) {
            this.minecraft.setScreenAndShow(this.parent);
        }
    }

    private static final class SettingsHost implements FaSettingsAotScene.Host {
        private final Screen parent;

        private SettingsHost(Screen parent) {
            this.parent = parent;
        }

        private static GlobalOptions global() {
            return FAMcooConfigApi.global();
        }

        private static SafetyOptions safety() {
            return FAMcooConfigApi.safety();
        }

        private static SafetyOptions.AlertMode alertMode(int index) {
            SafetyOptions.AlertMode[] values = SafetyOptions.AlertMode.values();
            return values[Math.max(0, Math.min(values.length - 1, index))];
        }

        private static SafetyOptions.AlertMethod alertMethod(int index) {
            SafetyOptions.AlertMethod[] values = SafetyOptions.AlertMethod.values();
            return values[Math.max(0, Math.min(values.length - 1, index))];
        }

        @Override
        public void setBoolean(String key, boolean value) {
            GlobalOptions global = global();
            SafetyOptions safety = safety();
            switch (key) {
                case "automationsAllowedInOverlays" -> global.setAutomationsAllowedInOverlays(value);
                case "considerInvulnerability" -> safety.setConsiderInvulnerability(value);
                case "elytraAutoOpen" -> safety.setElytraAutoOpen(value);
                case "stallLimitPitch" -> safety.setStallLimitPitch(value);
                case "stallAutoThrust" -> safety.setStallAutoThrust(value);
                case "voidLimitPitch" -> safety.setVoidLimitPitch(value);
                case "voidAutoThrust" -> safety.setVoidAutoThrust(value);
                case "voidAutoPitch" -> safety.setVoidAutoPitch(value);
                case "sinkRateLimitPitch" -> safety.setSinkRateLimitPitch(value);
                case "sinkRateAutoThrust" -> safety.setSinkRateAutoThrust(value);
                case "sinkRateAutoPitch" -> safety.setSinkRateAutoPitch(value);
                case "obstacleLimitPitch" -> safety.setObstacleLimitPitch(value);
                case "obstacleAutoThrust" -> safety.setObstacleAutoThrust(value);
                case "obstacleAutoPitch" -> safety.setObstacleAutoPitch(value);
                case "altitudeLossAlert" -> safety.setAltitudeLossAlert(value);
                case "fireworkExplosiveAlert" -> safety.setFireworkExplosiveAlert(value);
                case "fireworkLockExplosive" -> safety.setFireworkLockExplosive(value);
                case "fireworkLockObstacles" -> safety.setFireworkLockObstacles(value);
                default -> {
                }
            }
            FAMcooConfigApi.save();
        }

        @Override
        public void setInt(String key, int value) {
            SafetyOptions safety = safety();
            switch (key) {
                case "elytraDurabilityAlertMode" -> safety.setElytraDurabilityAlertMode(alertMode(value));
                case "stallAlertMode" -> safety.setStallAlertMode(alertMode(value));
                case "stallAlertMethod" -> safety.setStallAlertMethod(alertMethod(value));
                case "voidAlertMode" -> safety.setVoidAlertMode(alertMode(value));
                case "sinkRateAlertMode" -> safety.setSinkRateAlertMode(alertMode(value));
                case "sinkRateAlertMethod" -> safety.setSinkRateAlertMethod(alertMethod(value));
                case "obstacleAlertMode" -> safety.setObstacleAlertMode(alertMode(value));
                case "obstacleAlertMethod" -> safety.setObstacleAlertMethod(alertMethod(value));
                case "altitudeLossAlertMethod" -> safety.setAltitudeLossAlertMethod(alertMethod(value));
                case "belowGlideSlopeAlertMode" -> safety.setBelowGlideSlopeAlertMode(alertMode(value));
                case "belowGlideSlopeAlertMethod" -> safety.setBelowGlideSlopeAlertMethod(alertMethod(value));
                default -> {
                }
            }
            FAMcooConfigApi.save();
        }

        @Override
        public void close() {
            FAMcooConfigApi.save();
            Minecraft.getInstance().setScreenAndShow(this.parent);
        }
    }
}
