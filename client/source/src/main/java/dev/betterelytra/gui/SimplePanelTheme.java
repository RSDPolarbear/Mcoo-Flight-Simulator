package dev.betterelytra.gui;

import dev.hiore.theme.ButtonVariant;
import dev.hiore.theme.ColorRole;
import dev.hiore.theme.ControlState;
import dev.hiore.theme.FormAppearance;
import dev.hiore.theme.OreTheme;
import dev.hiore.theme.OreTokens;
import dev.hiore.theme.StateStyle;
import dev.hiore.theme.TypeRole;
import dev.hiore.theme.TypeStyle;

/**
 * Dark navy / HUD-green theme for the reworked simple settings panel. The accent
 * colour matches the green used by the flight HUD. Built on the public SOFT token table so
 * spacing, sizes, radii and borders stay identical to the stock HiOre Soft theme. The TypeStyle
 * overrides tighten line heights and fallback type metrics; HiOre's HD font still uses its own
 * fixed per-role logical sizes, so genuinely smaller glyphs need a smaller role or a scaled
 * Java widget (for example the brand meta line).
 */
final class SimplePanelTheme {
    static final OreTheme THEME = build();
    static final int BACKGROUND = THEME.color(ColorRole.SURFACE_BASE);

    private SimplePanelTheme() {
    }

    private static OreTheme build() {
        OreTheme.Builder builder = OreTokens.SOFT.derive()
                .formAppearance(FormAppearance.ROUNDED)
                .override(ColorRole.SURFACE_BASE, 0xFF11151D)
                .override(ColorRole.SURFACE_CARD, 0xFF171C26)
                .override(ColorRole.SURFACE_SUNKEN, 0xFF0B1017)
                .override(ColorRole.SURFACE_RAISED_DEFAULT, 0xFF1C222E)
                .override(ColorRole.SURFACE_RAISED_HOVER, 0xFF263141)
                .override(ColorRole.SURFACE_RAISED_PRESSED, 0xFF1E2834)
                .override(ColorRole.SURFACE_RAISED_DISABLED, 0xFF1C222E)
                .override(ColorRole.BORDER_OUTER, 0xFF0A0D12)
                .override(ColorRole.BEVEL_LIGHT, 0xFF2A3444)
                .override(ColorRole.BEVEL_DARK, 0xFF0A0E14)
                .override(ColorRole.WELL_SHADOW, 0xFF090C11)
                .override(ColorRole.WELL_RIM, 0xFF2E3848)
                .override(ColorRole.ACCENT_DEFAULT, 0xFF5DFC7A)
                .override(ColorRole.ACCENT_HOVER, 0xFF7FFF98)
                .override(ColorRole.ACCENT_PRESSED, 0xFF43D965)
                .override(ColorRole.ACCENT_DISABLED, 0xFF2C5B3A)
                .override(ColorRole.ACCENT_LIP, 0xFF2F8F4F)
                .override(ColorRole.ACCENT_HIGHLIGHT, 0xFFA4FFBA)
                .override(ColorRole.ACCENT_HIGHLIGHT_PRESSED, 0xFF79CC8D)
                .override(ColorRole.SECONDARY_DEFAULT, 0xFF1E3A29)
                .override(ColorRole.SECONDARY_HOVER, 0xFF294D37)
                .override(ColorRole.SECONDARY_PRESSED, 0xFF162C1F)
                .override(ColorRole.SECONDARY_DISABLED, 0xFF192C20)
                .override(ColorRole.SECONDARY_LIP, 0xFF132218)
                .override(ColorRole.SECONDARY_HIGHLIGHT, 0xFF7CFFA0)
                .override(ColorRole.SECONDARY_HIGHLIGHT_PRESSED, 0xFF56C778)
                .override(ColorRole.TEXT_PRIMARY, 0xFFF5F7FB)
                .override(ColorRole.TEXT_SECONDARY, 0xFFB5C0D1)
                .override(ColorRole.TEXT_MUTED, 0xFF7F8C9F)
                .override(ColorRole.TEXT_DISABLED, 0xFF566171)
                .override(ColorRole.TEXT_ON_LIGHT, 0xFFD8FFE2)
                .override(ColorRole.TEXT_ON_ACCENT, 0xFF06130B)
                .override(ColorRole.TEXT_SHADOW, 0x59000000)
                .override(ColorRole.FOCUS_RING, 0xFFA4FFBA)
                .override(ColorRole.TOOLTIP_BG, 0xFF1A2130)
                .override(ColorRole.TOOLTIP_BORDER, 0xFF344057)
                .override(ColorRole.SCROLL_TRACK, 0x40000000)
                .override(ColorRole.SCROLL_THUMB, 0xFF394658)
                .override(ColorRole.SCROLL_THUMB_HOVER, 0xFF4B5A70)
                .override(ColorRole.SLIDER_FILL, 0xFF5DFC7A)
                .override(ColorRole.SLIDER_KNOB, 0xFFF5F7FB)
                .override(ColorRole.SLIDER_KNOB_HOVER, 0xFFFFFFFF)
                .override(ColorRole.SLIDER_TRACK, 0xFF2F394A)
                .override(ColorRole.SLIDER_TRACK_HIGHLIGHT, 0xFF3A4659)
                .override(ColorRole.SLIDER_THUMB_HIGHLIGHT, 0xFFFFFFFF)
                .override(ColorRole.SLIDER_THUMB_SHADOW, 0xFF0A0D13)
                .override(ColorRole.SWITCH_TRACK, 0xFF2F394A)
                .override(ColorRole.SWITCH_TRACK_HIGHLIGHT, 0xFF394557)
                .override(ColorRole.SWITCH_THUMB, 0xFFF5F7FB)
                .override(ColorRole.SWITCH_THUMB_HIGHLIGHT, 0xFFFFFFFF)
                .override(ColorRole.SWITCH_THUMB_SHADOW, 0xFF0A0D13)
                .override(ColorRole.CHECKBOX_TRACK, 0xFF2F394A)
                .override(ColorRole.CHECKBOX_TRACK_HIGHLIGHT, 0xFF3A4659)
                .override(ColorRole.SELECTION, 0x665DFC7A)
                .override(ColorRole.CARET, 0xFF5DFC7A)
                .override(ColorRole.DIVIDER_DARK, 0xFF11151D)
                .override(ColorRole.DIVIDER_LIGHT, 0xFF2D3848)
                .override(ColorRole.ICON_PRIMARY, 0xFFF5F7FB)
                .override(ColorRole.ICON_MUTED, 0xFF7F8C9F);

        builder.override(TypeRole.TITLE, typeStyle(TypeRole.TITLE, 14, 18))
                .override(TypeRole.HEADING, typeStyle(TypeRole.HEADING, 11, 14))
                .override(TypeRole.BODY, typeStyle(TypeRole.BODY, 8, 11))
                .override(TypeRole.LABEL, typeStyle(TypeRole.LABEL, 7, 9))
                .override(TypeRole.CAPTION, typeStyle(TypeRole.CAPTION, 6, 8))
                .override(TypeRole.MONO, typeStyle(TypeRole.MONO, 7, 10));

        buttonStates(builder, ButtonVariant.GHOST, ColorRole.SURFACE_CARD,
                ColorRole.SURFACE_CARD, ColorRole.SURFACE_RAISED_HOVER,
                ColorRole.SURFACE_RAISED_PRESSED, ColorRole.TEXT_SECONDARY, ColorRole.TEXT_PRIMARY);
        buttonStates(builder, ButtonVariant.SECONDARY, ColorRole.SECONDARY_DEFAULT,
                ColorRole.SECONDARY_DEFAULT, ColorRole.SECONDARY_HOVER, ColorRole.SECONDARY_PRESSED,
                ColorRole.ACCENT_HIGHLIGHT, ColorRole.TEXT_PRIMARY);
        return builder.build();
    }

    private static TypeStyle typeStyle(TypeRole role, int fontSize, int lineHeight) {
        return new TypeStyle(fontSize, lineHeight, OreTokens.SOFT.type(role).color());
    }

    private static void buttonStates(OreTheme.Builder builder, ButtonVariant variant,
                                     ColorRole normalBg, ColorRole focusedBg, ColorRole hoverBg,
                                     ColorRole pressedBg, ColorRole normalText, ColorRole hoverText) {
        builder.overrideState(variant, ControlState.DEFAULT, buttonState(normalBg, normalText))
                .overrideState(variant, ControlState.FOCUSED, buttonState(focusedBg, normalText))
                .overrideState(variant, ControlState.HOVER, buttonState(hoverBg, hoverText))
                .overrideState(variant, ControlState.PRESSED, buttonState(pressedBg, normalText))
                .overrideState(variant, ControlState.DISABLED, buttonState(normalBg, ColorRole.TEXT_DISABLED));
    }

    private static StateStyle buttonState(ColorRole background, ColorRole text) {
        return new StateStyle(background, background, background, background, text,
                ColorRole.FOCUS_RING, 0, 0);
    }
}
