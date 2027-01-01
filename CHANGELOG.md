# Changelog

## 26.19.10

### Client

- **No black frame when opening UI screens.** Replaced the 19
  `Minecraft.setScreenAndShow(...)` call sites in the client's own Java
  sources (8 files) with the new `ScreenSwitch.show(...)`, which only calls
  `Gui.setScreen(...)`. In Minecraft 26.2, `setScreenAndShow` immediately forces
  `renderFrame(false)`; `GameRenderer.extract` then computes
  `readyForLevelRendering = resourcesLoaded && advanceGameTime && level != null`,
  so that forced frame skips camera/level extraction and draws GUI only. The
  HiOre simple/hardcore panels deliberately keep transparent margins (D47) and
  `blurBackground() == false`, so the missing world appeared as a one-frame
  black background; the same flash also reproduced with Iris disabled. Letting
  the next normal frame render fixes it; this was neither a HiOre blur issue
  nor an Iris issue. The bundled FlightAssistant fork's upstream
  `setScreenSafe` helper is unchanged.
- Covered the simple/hardcore panels and their swaps, EFB, flight-plan
  list/map/profile and the cross-mod HiOre entry point. No layout, dependency,
  FMTM, protocol, navdata or config change; server remains
  **26.2.13+mc26.2**.
- Verified with `gradle clean build` (Vue AOT 1 file, 60 unit tests) and an
  isolated Iris profile: 26.19.9 showed 3 dark frames in 16 valid opens with
  shaders and 3 in 10 opens without shaders; 26.19.10 showed 0 dark frames in
  40 opens (simple, hardcore, EFB, mod hub; 10 each).

## 26.19.9

### Client

- **White transparent logo.** Replaced `assets/elytra_flight_simulator/icon.png`
  with a 128×128 transparent PNG rendered from the supplied
  `mcoo-flight-simulator-white.svg` (the white-fill, transparent-background
  variant of the same Mcoo Flight Simulator mark). The image is 4,195 B,
  RGBA with only white visible pixels and a transparent background, SHA256
  `C9F6B0FE73ADCBFC06684F4FA0897D1461CC260E4BEC959F0DFF9EE5C78B6885`.
  It is used by Fabric / PCL / ModMenu and, through the existing public
  `textureIconId = "elytra_flight_simulator:icon.png"`, by the HiOre cross-mod
  switcher rows.
- No code, layout, dependency, FMTM, protocol, navdata or config change; the
  HiOre mod hub keeps its own default card-icon rendering. No server change;
  server remains **26.2.13+mc26.2**.

## 26.19.8

### Client

- **Logo icon in the HiOre switcher.** The Mcoo Flight Simulator entry in
  HiOre's cross-mod switcher drawer no longer uses the generic three-bar
  `OreIcons.MENU` glyph. `HiOreSupport` now registers the entry with
  `icon = null` and the public `textureIconId`
  `elytra_flight_simulator:icon.png`, so the drawer draws the same 128×128
  mod logo already used by Fabric/PCL/ModMenu. Both the simple panel's inner
  overlay drawer and the hardcore panel's host drawer resolve the same registry
  entry and show the logo.
- No layout, dependency, FMTM, protocol, navdata or config change; HiOre remains
  an external prerequisite and the HiOre mod hub keeps its own default card-icon
  rendering. No server change; server remains **26.2.13+mc26.2**.

## 26.19.7

### Client

- **New mod icon.** Replaced `assets/elytra_flight_simulator/icon.png` with the
  new Mcoo Flight Simulator emblem from the supplied logo pack. The referenced
  `mcoo-flight-simulator-ink.svg` is a dark single-colour transparent variant
  that would be nearly invisible at 128px in the dark Mod Menu/PCL mod lists, so
  the release uses the supplied 128×128 `icon-128.png` finished icon of the same
  logo family (10,989 B, SHA256 `49FA8875…792F4E`). The `fabric.mod.json` icon
  path is unchanged.
- No code, layout, dependency, FMTM, protocol, navdata or config change; the
  HiOre mod hub keeps its own default card-icon rendering. No server change;
  server remains **26.2.13+mc26.2**.

## 26.19.6

### Client

- **Panel-only backdrop.** Follow-up clarification to 26.19.5: the simple
  panel still needs its dark menu background, but it must cover only the menu
  content rather than the whole screen. `HiOreSimpleScreen.prepare` returns the
  AOT page to its default opaque `PANEL` root (`page.scene()`, no
  `withTransparentRoot()`), so the navy `SURFACE_BASE` backdrop is painted only
  inside the scaled 384×216 design rectangle. The outer screen still paints no
  full-window backdrop and disables blur; the title panorama and in-world game
  with HUD remain visible outside the menu rectangle.
- The 0.75 scale, pointer/keyboard forwarding, inner overlay tree, AOT
  re-entry recovery, Vue layout, typography and sidebar/card surfaces are
  unchanged. No hardcore panel (640×360), HiOre mod hub, FMTM, protocol,
  navdata or config change. No server change; server remains
  **26.2.13+mc26.2**.

## 26.19.5

### Client

- **Simple panel at 75%.** The complete settings UI now renders at 75% of its
  original linear size and stays centred. `ScaledPanelView.SCALE` changes from
  0.5 to 0.75, so the visible design area becomes 384×216 while the outer
  512×288 canvas, `FitPolicy.CONTAIN`, pointer/keyboard forwarding and inner
  overlay tree remain unchanged.
- **Transparent background.** `HiOreSimpleScreen` no longer fills the window
  with `SURFACE_BASE`, disables background blur, and instantiates the AOT page
  with `withTransparentRoot()`. The title screen shows its panorama, while
  in-world play shows the live game and HUD through the panel margins and gaps.
  The sidebar and cards keep their opaque dark surfaces for readability; the
  unused `SimplePanelTheme.BACKGROUND` constant is removed.
- No Vue layout, typography, hardcore panel (640×360), HiOre mod hub, FMTM,
  protocol, navdata or config change. No server change; server remains
  **26.2.13+mc26.2**.

## 26.19.4

### Client

- **Half-size simple panel.** The complete settings UI now renders at 50% of its
  previous linear size and is centred in the window. The outer 512×288 canvas and
  `FitPolicy.CONTAIN` still fit the window as before; a `ScaledPanelView` renders the
  original AOT component tree with a 0.5 transform, so typography, controls, cards,
  dropdowns, tooltips and overlays shrink together. The navy background still fills
  the window. No Vue layout or palette change.
- **Input and overlay parity.** Pointer press/move/release and wheel coordinates are
  translated into the inner tree; keyboard and character events are forwarded to it
  through the screen's Fabric keyboard listeners so Tab/arrow focus navigation, text
  entry and key-binding capture keep working. The cross-mod switcher drawer is pushed
  into the inner overlay manager so it scales with the panel, and the AOT re-entry
  recovery now targets the live inner tree. Hardcore panel (640×360), HiOre mod hub,
  FMTM, protocol, navdata and config format remain unchanged.
- No server change; server remains **26.2.13+mc26.2**.

## 26.19.3

### Client

- **One-line brand subtitle.** The sidebar brand block now renders `Mcoo` as a heading
  and the full `FLIGHT SIMULATOR v26.19.3+mc26.2` as a single caption line through a
  Java slot widget (`BrandMetaLabel`). It measures the complete string and scales it
  down only as far as needed to fit the 96-design-pixel rail (target 92), preserving
  the full `+mc26.2` suffix and avoiding both truncation and wrapping.
- **Corrected typography note.** HiOre's HD font uses fixed per-role logical sizes for
  TITLE / HEADING / BODY / LABEL / CAPTION / MONO; the 26.19.2 TypeStyle font-size
  overrides only tighten line heights and fallback metrics and do not change HD glyph
  geometry. The brand line is genuinely scaled by the Java widget above.
- No FMTM, protocol, navdata, config or server change; server remains **26.2.13+mc26.2**.

## 26.19.2

### Client

- **Tighter simple-panel type metrics.** The panel theme overrides every HiOre `TypeStyle`
  with smaller line heights / fallback metrics: title 14/18, heading 11/14, body 8/11,
  label 7/9, caption 6/8 and mono 7/10. HiOre's HD font still renders fixed per-role glyph
  sizes, so this changes vertical metrics and fallback measurement rather than the width or
  height of HD glyphs. The navy palette, card metrics and hardcore panel are unchanged.
- **Plain switcher label.** The sidebar entry above `模组中心` is now just `切换模组`;
  the three-bar glyph prefix was removed. It still opens the standard HiOre cross-mod
  switcher drawer.
- No FMTM, protocol, navdata, config or server change; server remains **26.2.13+mc26.2**.

## 26.19.1

### Client

- **HUD-green accent.** The simple panel now uses the same green as the flight HUD
  (`#5DFC7A`) for toggle/switch rails, sliders, the selected FA-tab underline,
  active navigation text, focus rings, selections and carets. Secondary buttons
  and the active navigation background use a matching dark green. Text on accent
  surfaces is dark for contrast. Layout metrics, the navy card palette and the
  hardcore panel remain unchanged.
- **Switches inside their cards.** Rows now reserve right-side padding and use a
  smaller label/control gap, so the toggle thumb and rail no longer protrude past
  the card edge while the six-character durability label remains fully visible.
- **Mod-hub return fix.** HiOre's Vue AOT runtime does not repopulate conditional
  groups when the same generated page is mounted again after a child screen
  closes. The simple screen now tracks the active main tab and, on re-entry,
  switches through two tabs before restoring the remembered tab. This rebuilds
  every conditional group (main content, sidebar entries, FA sub-tabs) and keeps
  the player's tab and FA sub-tab. The screen uses only public widget APIs and
  does not change HiOre.
- **Module switcher entry.** The old hardcore-panel three-bar switcher action is
  now available in the simple panel as a `≡ 切换模组` button above `模组中心`.
  It opens the standard HiOre cross-mod switcher drawer.
- **Hardcore entry move / no done button.** The `硬核面板` button moved from the
  sidebar footer to the top-right of the page header, where the compact `完成`
  button used to be. The `完成` control is removed; the panel closes with `Esc`
  (or the parent screen's normal close path).
- No FMTM, protocol, navdata, config or server change; server remains **26.2.13+mc26.2**.

## 26.19.0

### Client

- **Simple panel visual redesign.** The simple panel now follows a modern
  "Mcoo Like Jagger"-style settings layout: a 128-design-pixel left rail with the
  Mcoo brand, version, a section heading, the four main sections and the bottom
  hardcore-panel / mod-hub entries, plus a right-hand content area with page titles,
  a compact 完成 button and content-height rounded cards. FlightAssistant settings
  keep all seven sub-tabs, now rendered as HiOre `<tabs>` with the rose underline
  selection style.
- **Navy and rose theme.** `SimplePanelTheme` derives from `OreTokens.SOFT` and
  overrides the palette to deep navy backgrounds / sidebar / cards
  (`#11151D` / `#171C26` / `#1C222E`), a rose accent (`#FF557F`) and light text.
  Card surfaces use the raised role while sidebar, tab strip and form fields use
  the card role, so dropdowns have a visible field. The simple panel uses
  HarmonyOS Sans (HD) and an opaque background fill; both are restored when leaving
  the screen. The hardcore panel and HiOre mod hub keep their original look.
- **Scaling canvas.** The design canvas remains 512×288, but the generated scene
  now keeps its default `FitPolicy.CONTAIN` fit instead of being pinned with
  `FitPolicy.NONE`, so the panel scales up with the window. Long labels, page-header
  wrapping, the about page and the keybind host slot were adjusted for the narrower
  two-column content width.
- No FMTM, protocol, navdata or server change; server remains **26.2.13+mc26.2**.

## 26.18.2

### Client

- **Breathing room for module legends.** The dense `DISPLAYS` / `COMPUTERS` switch labels
  are now rendered at 90% scale (`PanelSwitch` label scale through a text-only pose
  transform), so the now-complete five-character names no longer sit against the switch
  bezels. Other card labels, titles and button sizes keep their original typography.
- No FMTM, protocol, navdata or server change; server remains **26.2.13+mc26.2**.

## 26.18.1

### Client

- **Hardcore panel fixes.** The 110×110 mini route map in `FLIGHT PLAN` now re-syncs its
  drawing bounds from the laid-out widget every frame. Previously it used the content-local
  constructor coordinates, which omitted the scroll pane's top offset and placed the whole
  map 26 design pixels too high (overlapping the card above) while not following the panel
  when scrolling. It is now centered in the card body below the title strip and scrolls
  with the card.
- **Complete module labels.** The `DISPLAYS` card was widened from 300 to 310 design pixels
  (aligning its split with `CALL OUTS` / `FLIGHT DIRECTOR`), giving each of the six columns
  enough room for five-character labels such as 飞行指引器, 自动化模式, 地速与垂速 and
  鞘翅耐久度. The names are unchanged and no longer truncated with an ellipsis.
- No FMTM, protocol, navdata or server change; server remains **26.2.13+mc26.2**.

## 26.18.0

### Client

- **UI refinement on HiOre 2.0.** The simple panel's main tabs and new FlightAssistant
  sub-tabs are Vue button rows (`primary`/`secondary` when active, `ghost` otherwise),
  so hover and selected backgrounds have the same height. The layout now uses Modern
  cards with equal-width half cards, full-width cards for the keybind/about pages and
  fixed-width half-card controls while remaining a 512×288 scene.
- **FlightAssistant settings merged into the simple panel.** The standalone
  `FaSettingsScreen` / `FaSettings.vue` and the "打开 FlightAssistant 设置" button are
  removed. FlightAssistant's seven tabs (general, stall, void, sink rate, obstacle,
  glideslope, fireworks) are now sub-tabs of 飞行辅助; the FA master switch, HUD, safety
  and alert volume live in 通用. The hardcore panel's "FlightAssistant 设置" button and
  `FlightAssistantBridge.createConfigScreen(...)` deep-link to 飞行辅助 > 通用 and return
  to the caller on close.
- **Hardcore panel text and route map.** Custom-drawn text in cards, the top bar,
  switches, buttons, three-way switches, keybinds, field labels, knob percentages,
  toasts and the route-map placeholder is vertically centered using HiOre's measured
  ink box. The 110×110 mini route map in `FLIGHT PLAN` is centered in the card content
  area (4 design pixels lower). The 640×360 canvas and aircraft-panel look are unchanged.
- No FMTM, protocol, navdata or server change; server remains **26.2.13+mc26.2**.

## 26.17.0

### Client

- **HiOre 2.0 UI.** Upgraded to HiOre 26.74.100+26.2. The simple panel and FlightAssistant
  settings are now Vue 3 SFC pages compiled ahead-of-time to plain Java (no runtime JS),
  using the Modern theme at a fixed 512×288. The simple panel has four tabs (flight assist,
  altitude callouts, keybinds, about) and the FA settings page has seven compact tabs; all
  changes are saved immediately.
- **HiOre Mod Hub.** The built-in mod catalog now discovers the mod through
  `fabric.mod.json` (`depends.hiore`, Chinese two-line description) and opens the simple
  panel from the card via `HiOreModCatalog.registerLauncher`.
- **Hardcore panel on HiOre.** The aircraft-style 640×360 panel now runs on `HiOreScreen`
  with the original fixed canvas, scrolling, switches, knobs, text fields and mini route
  map preserved through public `OreInteractive`/`OreWidget` APIs. The hamburger opens the
  HiOre cross-mod switcher directly.
- Build-time Vue AOT tooling needs Node.js 24+; the HiOre Vue Gradle plugin is resolved from
  `client/libs/hiore-maven/` and is not included in the release jar. No FMTM, protocol,
  navdata or server change; server remains 26.2.13+mc26.2.

## 26.16.0

### Client

- **Multiple runways and non-cardinal runway headings.** An airport now stores a `runways` list
  (0..N runways, each with two ends) instead of a single `runway` object. Runways and ends have
  stable ids, headings accept any 0..359 degrees (no snapping to 0/90/180/270), and
  `airport.x/z` is now an airport reference point. Each runway keeps its own `decisionHeight`
  and a recorded `glideslope`; the ILS glideslope stays fixed at 3 degrees. `approachSpeed`
  remains airport-level. Legacy single-runway files are still read and migrated; the editor now
  saves only `runways` and removes the legacy `runway` field.
- **Explicit landing runway end.** The flight-plan chart has a "选择落地端" button that cycles
  every runway end of the arrival airport and saves `arrivalRunwayId` / `arrivalEndId` in the
  plan. ILS resolves its end as: explicit plan end → end bound to the last approach navaid →
  live position/heading score. Labels and logs include airport, runway and end names. Old plans
  without the fields fall back to automatic selection. The chart draws every runway line and
  approach reference point (with runway/end labels); the auto-approach navaid logic searches
  every runway end and shows the runway/end in the status line.
- **EFB airport page.** The airport page lists all runways and lets the pilot page through them
  with `< 1/3 >`; it shows that runway's DH, the fixed 3-degree glideslope (noting a recorded
  value that does not take effect) and the planned landing end. It is still read-only.
- **Navdata editor.** Supports adding/copying/deleting runways, per-runway name/DH/recorded
  glideslope, arbitrary heading 0..359, stable ids, exactly two ends per runway, validation,
  map preview and legacy migration; the packaged exe / portable zip were rebuilt.
- No FMTM source change, no protocol change and no HiOre API change. Server remains
  **26.2.13+mc26.2**.

## 26.15.4

### Client

- **Autopilot and auto-throttle can no longer be engaged on the ground.** Turning either one on
  now requires piloting an aircraft off the ground (the platform's `onGround` flag). On the ground
  the hardcore panel switches stay off and show a hint ("离地后才能接通自动油门 / 自动驾驶");
  the FlightAssistant setters enforce the same rule for their own screens. Turning them off is
  always allowed, and an autopilot already engaged in flight is not forced off by touchdown.
- No FMTM source change and no protocol change. Server remains **26.2.13+mc26.2**.

## 26.15.3

### Client

- **Smooth thrust during the approach speed hold.** Holding a fixed approach speed used to push
  the engine target between idle and full power: the speed loop integrated the speed error
  directly into the engine target, and the engine-target tracking deadband (0.02) was too coarse
  for the low thrust a jet needs on approach. The approach speed loop now runs in thrust space
  (`T = engine target²`) with an I+D law (`dT/dt = k_i × error − k_d × speed rate`), normalised
  by the platform's public `engineSpeed`, seeded with a drag-based initial thrust, and its command
  is slew-limited to 0.3 per second; the engine-target tracking deadband is 0.002. The HUD
  throttle now slides instead of jumping between 0 % and 100 %.
- No FMTM source change and no protocol change. Server remains **26.2.13+mc26.2**.

## 26.15.2

### Client

- **Fixed the blank screen when leaving the mod from another HiOre mod's switcher.** Opening the
  MFS panel from another HiOre-based mod (for example FMTM's vehicle garage) used that screen as
  the parent. HiOre had already detached it, and re-showing the stale `Screen` instance could
  render an empty panel (FMTM's garage only builds its UI on the first `init`), so pressing ESC
  once showed a blank screen and a second ESC was needed to leave. The panel now opens without a
  parent from the switcher, so ESC / **Done** returns straight to the game. The hardcore panel's
  hamburger entry still returns to the hardcore panel.
- No server change. Server remains **26.2.13+mc26.2**.

## 26.15.1

### Client

- **Hardcore panel: KEY BIND card tidied up.** The ILS toggle and the FlightAssistant master switch
  swapped places, and the card now follows a fixed order: open settings → FA master switch → HUD →
  toggle ILS → the remaining FA keys. The card height is derived from the number of rows
  (`14 + rows × 18 + 6`) instead of a fixed 194 px, so eight entries end at 92 px and the large empty
  area under the last row is gone (panel content 531 → 429, maximum scroll 201 → 99). The 640×360
  canvas, the other cards and the bind/scroll interaction are unchanged.
- No server change. Server remains **26.2.13+mc26.2**.

## 26.15.0

### Client

- **Only aircraft drive the flight-sim features.** The full-data HUD is now gated on the platform's
  published flight profile instead of "riding any managed vehicle": aircraft profiles
  (`AIRPLANE`, `ROTORCRAFT`, `AIRSHIP`, `QUADCOPTER`, `HELICOPTER`, `SPACESHIP`) enter full-data
  mode, while `GROUND_BASIC`, an empty profile or any future unknown value falls back to the basic
  HUD and logs `FMTM vehicle profile '…' is not an aircraft` once.
  - Ground vehicles are proxied by the same platform (a yellow-glowing minecart today, a red-glowing
    baby happy ghast for aircraft) but the proxy entity and model are implementation details — the
    check reads `VehicleAttitude.flightProfile()` only, so a future ground-vehicle rework does not
    require a mod update, and a future *air* profile must be added to the whitelist on purpose.
  - The control path was already gated by the platform (`airplane && flightSimulatorSupported`),
    so ground vehicles never reached the autopilot provider; this closes the telemetry/HUD side.
- **Bindable HUD toggle.** New keybind **"Toggle HUD"** (default `H`) switches FlightAssistant's
  global HUD flag exactly like the HUD switch in either panel, and persists it. It is listed in the
  keybind areas of both the simple panel and the hardcore panel and can be rebound there.
- No server change. Server remains **26.2.13+mc26.2**.

## 26.14.3

### Client

- **Hardcore panel: HiOre cross-mod menu entry in the top-left.** The hardcore panel now draws the
  same hamburger icon the simple panel has in its title bar. The panel itself is a plain screen, and
  HiOre's switcher drawer can only be opened on a mounted HiOre scene, so the button hands over to
  the simple panel and opens the drawer right away, keeping the hardcore panel as the parent — closing
  the simple panel returns to the hardcore panel and the saved `uiMode` stays `hardcore`. Missing
  HiOre shows a toast instead of failing. The 640×360 layout, the other cards and the `SIMPLE` button
  are unchanged.
- **Free look no longer disturbs the autopilot.** FlightAssistant's "global automation override" used
  to be bound to left Alt, the same default key the vehicle platform uses for free look, so holding it
  silently switched AP/AT off. It now ships unbound, and while piloting a vehicle it is ignored even if
  a player keeps it on left Alt (rebinding it to another key still works). The pitch/heading
  "pilot grabbed the controls" resistance is also skipped in vehicle mode: there the platform's free
  look turns the view while the control provider flies, so a turned view is not an override — it used
  to cancel the turn and then disconnect the AP with an alert after 20°/40°.
  - Verified with Fly Me to the Mcoo 26.40.78 and 26.43.80 on a biplane: holding left Alt and turning
    the view ~120° keeps `ap=true at=true fd=true`, no "autopilot disconnected" alert, and releasing
    the key returns the view to the nose. Only the fork's key default and the two automation checks
    changed; FMTM's free look, its camera API and the server are untouched.
- No server change. Server remains **26.2.13+mc26.2**.

## 26.14.2

### Client

- **The automatically appended approach navaid now follows the route, not the pilot position.** When
  a landing airport is picked on the flight-plan chart, the runway end is chosen from the last
  waypoint the pilot selected before the airport (or from the departure airport when the plan has
  no waypoints at all), and that end's bound `approachNavaid` is appended as before.
  - Previously the nearest end to the player/vehicle position was used; standing somewhere else
    could bind the wrong-side approach fix for an otherwise correct route.
  - The first editor-order end is only used when the plan has neither a waypoint nor a departure
    airport. Dedupe, undo and the no-runway / unbound / bad-id fallbacks are unchanged.
- No server change. Server remains **26.2.13+mc26.2**.

## 26.14.1

### Client

- **Descent thrust no longer starves fast aircraft.** The descent phase holds a fixed thrust setting,
  and the old 30 % default was not enough for a jet: the Eclipse test flight bled speed below its
  stall speed in the descent and hit the ground before reaching the next waypoint. The panel's
  **DESCENT %** default is now 60 %.
- **Descent underspeed guard.** The fixed hold is complemented by a speed floor: when the aircraft
  drops below `stallSpeed × 1.2` (or 65 % of the climb/cruise reference speed when the pack does not
  declare a stall speed), the auto-throttle adds thrust proportionally up to 100 %. Normal descents
  still fly at the configured setting; APPROACH speed hold, the landing thrust and the flight phase
  machine are unchanged.
- The speed reference is recorded during climb/cruise and cleared on touchdown/reset, so switching
  aircraft or starting a new flight does not inherit a stale value.
- FA fork rebuilt and merged; no server change. Server remains **26.2.13+mc26.2**.

## 26.14.0

### Client

- **Navaids now only carry a position and an altitude.** The per-waypoint `speed` field is gone from
  the client model, the navdata example and the navdata editor; old files that still contain it keep
  loading and the field is simply ignored (and no longer written back by the editor).
- **Arrival airports carry the approach speed.** `approachSpeed` (m/s, 0..100, missing or `<=0`
  means 15) is now the only source for the approach target speed. The autothrottle still only holds
  speed in the APPROACH phase and FA still clamps it to at least `stallSpeed × 1.2`.
- **Runway ends can bind an approach navaid.** Each of the two runway ends gains an optional
  `approachNavaid`. When a landing airport is picked on the flight-plan chart, the client selects the
  runway end nearest to the pilot/vehicle threshold and appends that end's navaid as the last plan
  waypoint automatically, so the final approach fix no longer has to be selected by hand.
  - An already selected point is not duplicated; the status line reports it as already planned.
  - Undo removes the automatically appended point only while it is still the last waypoint, so
    manually selected navaids are never deleted by accident.
  - Airports without runway ends, ends without a binding, or bindings to a missing navaid degrade to
    the previous manual selection flow with an explanatory status line.
- **ILS uses the airport approach speed.** The synthetic outer/inner ILS fixes now use the arrival
  airport's `approachSpeed` (fallback 15) instead of a hard-coded 15; the 400/100-block geometry,
  3 degree glideslope and decision height behaviour are unchanged.
- **Navdata editor**: removed the navaid speed field, added the airport approach speed and a runway
  end binding dropdown, added save-time validation for the value ranges and binding ids, repackaged
  the Windows executable and refreshed the README.
- **Compatibility**: old navdata (with `navaid.speed`, without the new fields) loads normally and
  falls back to 15 m/s; new navdata keeps working in older clients because the removed `speed` field
  defaults to 15. The server is unchanged and keeps forwarding the raw JSON.
- No server change. Server remains **26.2.13+mc26.2**.

## 26.13.1

### Client

- **Auto-throttle split by flight phase.** Normal flight no longer chases one common airspeed:
  takeoff / climb / cruise / descent / go-around hold a thrust setting instead, so fast aircraft
  are not capped by a slow aircraft's speed target and thrust no longer swings between idle and
  full power. A new **CRUISE %** field (default 90) joins the existing climb / descent percentages
  (descent now defaults to 30 % so a descent does not idle the engine and bleed speed into a stall).
- **Speed hold is approach-only.** Once the last flight-plan waypoint becomes the active target,
  the autothrottle switches to speed hold and decelerates to that waypoint's `speed` (fallback 15),
  clamped to at least `stallSpeed × 1.2`; landing still uses the arrival airport's `landingThrust`.
  The manual speed mode is also only active in the approach phase.
- **Approach phase fix.** The synthetic final approach fix appended before the arrival airport has
  the same altitude as the last navaid, which previously kept the phase at CRUISE forever. The
  last enroute waypoint now always starts the APPROACH phase.
- **Smoother speed loop.** ±0.8 m/s deadband, ±0.08/tick thrust slew, horizontal (XZ) speed instead
  of 3D speed; engine-target loop retuned (0.02 deadband, lower gain, ±0.45 axis limit) so
  `engineTarget` no longer oscillates between 0.2 and 1.0 in level cruise.
- Hardcore panel: thrust mode labels are now **approach / profile / plan**, with four thrust rows
  (speed / cruise % / climb % / descend %) inside the AUTOFLIGHT card.
- No server change. Server remains **26.2.13+mc26.2**.

## 26.13.0

### Client

- **Flight-plan mini map on the hardcore panel.** The `FLIGHT PLAN` card now keeps its five action
  buttons in a narrower column on the left (212 design px instead of the full 324) and embeds a
  110x110 schematic map on the right. The map fits the current plan by default (departure, navaids,
  arrival), falls back to all navdata when there is no plan, then to the pilot position, and shows
  a "no chart data" placeholder when nothing is available.
- The map draws a dark plate, an adaptive 1-2-5 decade grid, the route polyline, airport / navaid
  markers, a heading-rotated own-ship triangle and a small view-span label (for example `1700格`).
  Markers are culled to the map rectangle and capped; the card height, the other cards, the
  640x360 design canvas and the overall scaling are unchanged.
- Dragging inside the map pans it; the map hit test runs before the panel's drag-to-scroll handler,
  so the panel does not scroll while panning. The mouse wheel still scrolls the panel and never
  zooms the map. Dragging outside the map still scrolls the panel.
- New `MiniRouteMap` helper plus 9 unit tests for the fit / projection / pan / grid math.
- No new dependencies, no protocol or config format changes.
- Server remains **26.2.13+mc26.2**.

## 26.12.3

### Client

- **Four fixes from player feedback. No new features.**
- **Hardcore panel module list.** Third-party registrations into the FlightAssistant computer bus
  are no longer shown in the COMPUTERS card. Upstream FlightAssistant ships a Do a Barrel Roll
  compatibility bridge that registers `do_a_barrel_roll:roll` / `:thrust` whenever DaBR is
  installed; those two extra buttons pushed the grid to a fourth row that spilled out of the card
  and over the FLIGHT DIRECTOR title. The panel now lists `flightassistant` modules only (the
  other registrations keep working), widens the grid when more than 18 modules exist and truncates
  long labels.
- **Autopilot selected-altitude readout.** The magenta/cyan target-altitude number on top of the
  altitude tape shared a row with the automation-mode strip, whose fourth slot text is wider than
  its slot and spilled over it. It is now drawn one row above the strip
  (`HudFrame.top - 21`, clamped to 2 px on a full-height frame).
- **Elytra readout in the basic HUD.** The remaining-elytra-time readout is shown again whenever
  an elytra is equipped while on foot (hidden when no elytra is worn, replaced by the aircraft
  durability while piloting a vehicle). The meaningless "thrust" line is gone from the basic HUD.
- **Manual thrust keys removed.** The four FlightAssistant thrust keys (idle / decrease / increase
  / TOGA) are no longer registered, so they disappear from both panels and from the vanilla
  controls screen; the client-side 5 %-step controller and the simple panel's key swap were
  removed with them. While piloting a vehicle the throttle is owned by auto-thrust (or by the
  platform's own keys with the autopilot off), and in elytra flight there is nothing to command.
  Side effect: the manual-TOGA go-around trigger is currently unreachable; the code is kept for a
  future hook into the platform throttle.
- No server change. Server remains **26.2.13+mc26.2**.

## 26.12.2

### Client

- **Three fixes from player feedback. No new features.**
- **Hardcore panel module name.** The vehicle envelope computer added in 26.12.0 had no
  localized name, so the COMPUTERS card showed the raw translation key (`menu.flig…`).
  Added the `vehicle_envelope` mapping and the `zh_cn` / `en_us` / `ru_ru` language entries.
  The card keeps its 17 modules (6+6+5) and its layout is unchanged.
- **Autopilot pitch hunting.** FlightAssistant's vertical modes can demand vertical speeds the
  aircraft cannot reach, which used to drive the pitch target to the platform's 75° limit: the
  wing stalled, the aircraft pitched up while sinking, and the loop repeated. The vehicle pitch
  command is now clamped to `min(pack maxPitch, 30°)` and uses proportional + pitch-rate damping
  with a small deadband and a command slew limit. Measured before the fix: target 85°, nose 75°,
  3.7 m/s, −9 m/s vertical. After: the target still asks 33–85°, the nose holds 30.0–30.4°,
  climbs at +3.8 m/s at 12 m/s, and a 26 s / 263-sample trace shows no sustained oscillation.
- **ILS decision-height thrust.** Disconnecting at DH used to let the engine fall back to idle.
  It now trims the engine to the arrival airport's `landingThrust` (up to 40 ticks) before
  releasing AP/AT, so the platform keeps that power for the manual flare (44 % held to touchdown
  in the verification flight).
- Autopilot climb rate is limited by the vehicle pack's engine speed, not by this mod: the
  platform zeroes thrust at that speed, so a higher auto-thrust target cannot climb.
- No server change. Server remains **26.2.13+mc26.2**.

## 26.12.1

### Client

- **Verification pass for 26.12.0, plus three fixes.** No new features.
- **ILS is airborne-only.** `IlsController` now rejects coupling and suppresses the
  "ILS can be armed" prompt while the platform reports the vehicle on the ground, so a
  runway / platform take-off can no longer be captured by the autopilot.
- **Auto-thrust saturation is no longer a go-around.** The FlightAssistant fork now only
  enters `GO_AROUND` on a pilot-commanded TOGA (`ThrustComputer.manualToga`); an
  auto-thrust spool-up from idle to 100 % during an approach no longer aborts the approach.
- **Envelope warnings trigger at the platform clamp.** The platform limits the vehicle to the
  pack's `max_y` / `maxSpeed`, so the old strict `>` checks never fired. Maximum altitude now
  warns at `>= maxAltitude`; overspeed warns at `maxSpeed - 0.5 m/s` (nose-projection /
  telemetry rounding allowance).
- **Verified end-to-end (PCL + minimal `fmtm` profile, FMTM 26.37.69 / API 1.2):**
  planned ILS from 420 blocks (localizer / glideslope / AP+AT / DH disconnect / runway
  touchdown), stall / overspeed / maximum-altitude / engine-out warnings, manual AP/AT with
  altitude hold and release in the `fmtm` profile, and the in-world hardcore panel in PCL
  (semi-transparent, ESC returns directly, FMTM low-fuel / low-durability banners and
  MouseFlight marker preserved).
- No server change. Server remains **26.2.13+mc26.2**.

## 26.12.0

### Client

- **Vehicle-only flight capability on Fly Me to the Mcoo 26.37.69 / API 1.2.**
  Autopilot, auto-thrust, flight directors, alerts, flight-plan tracking, ILS and Airbus
  altitude callouts now run only while piloting an FMTM vehicle; elytra gliding and walking keep
  the basic HUD only.
- **Control through the platform sink.** A registered ordinary `FlightSimControlProvider`
  translates FlightAssistant pitch / heading / thrust targets into `VehicleInputSink` PID axes.
  It returns `false` whenever the autopilot is disengaged, the player dismounts, telemetry is
  lost or an exception occurs, restoring native keyboard / MouseFlight input on the same tick.
  Auto-thrust requires the autopilot to be engaged (the basic sink cannot take only throttle).
- **Real vehicle status HUD.** `VehicleStatus` now feeds the throttle / aircraft durability /
  fuel readings, and API 1.2 `setVehicleHudPanelVisible(false)` hides only the five numeric rows,
  keeping the low-fuel / low-durability banners, alert sounds and MouseFlight marker.
- **Vehicle envelope alerts.** New `VehicleEnvelopeComputer` / `VehicleEnvelopeAlert` cover
  overspeed, maximum altitude and engine-out; stall uses the pack `stallSpeed`, GPWS uses the
  platform AGL probe. Missing pack limits stay NaN and never invent thresholds.
- **Airbus callouts use vehicle AGL / descent**, not elytra gliding; the 3 s startup silence,
  5-block re-arm and per-height latches are unchanged.
- **Soft-dependency hardening.** All FMTM API 1.2 references are isolated in `FmtmApiAdapter`,
  loaded reflectively only when both `FlyMeApi` and `VehicleStatus` are present; FMTM absent or
  older than API 1.2 keeps the basic HUD without `NoClassDefFoundError`.
- Dependencies: `flymetothemcoo-api-26.37.69+26.2.jar` (`compileOnly`, `suggests` >= 26.37.69),
  PCL / test instances updated; old 26.35.67 jar backed up.

### Server

- No change. Server remains **26.2.13+mc26.2**.

## 26.11.0

### Client

- **Vehicle HUD takeover framework.** While piloting a Fly Me to the Mcoo vehicle with status
  data available, the platform's own corner HUD is hidden and this mod's HUD takes over three
  readings: the thrust line shows the aircraft throttle, the elytra durability line becomes the
  aircraft durability (percent), and the firework count becomes the fuel level (percent).
  Only the last two labels change ("推力" stays). Everything reverts when not piloting or when
  no status data is available, including the elytra / firework readings.
- Hidden FMTM HUD uses Fabric's public `HudElementRegistry.replaceElement` on
  `flymetothemcoo:vehicle_hud`; no FMTM classes are referenced and nothing is embedded.
- FlightAssistant fork: `FAMcooVehicleState` gained `statusAvailable` / `throttle` / `fuelRatio` /
  `healthRatio` / low-value alert flags; `FAMcooMode.hasVehicleStatus()` and
  `hidesNativeVehicleHud()`; `ThrustComputer`, `FireworkComputer` and `ElytraDurabilityDisplay`
  pick the vehicle readings while available. New language keys for the "耐久" / "燃料" labels
  (zh_cn / en_us / ru_ru).
- The vehicle status fields themselves are not part of FMTM's public API 1.0 yet, so they stay
  empty in production until upstream ships the requested `VehicleStatus` API
  (`docs/FMTM-STATUS-API-REQUEST.md`). A dev-only flag
  `-Dbetterelytra.debugFmtmStatus=true` fakes throttle 62% / fuel 75% / durability 42% for
  end-to-end HUD verification.
- Known trade-off: FMTM draws its corner panel, the low-fuel/low-durability banners and the
  MouseFlight nose marker in the same HUD element, so hiding it hides those too (alert sounds
  remain).

### Server

- No change. Server remains **26.2.13+mc26.2**.

## 26.10.0

### Client

- **Fly Me to the Mcoo 完全数据 HUD.** With FMTM `26.33.63+26.2` installed, piloting
  one of its vehicles now switches the HUD to the full instrument set driven by vehicle
  telemetry: attitude (pitch / roll), heading, speed, altitude, vertical speed, radar
  altitude, ground speed and coordinates. Dismounting, storing the vehicle, disconnecting,
  or running an older FMTM build automatically falls back to the basic player HUD.
- Uses only the public `dev.flymetothemcoo.api` 1.0 artifact (`compileOnly`) and declares
  FMTM under `suggests`; the mod is still a soft dependency with no reflection, no embedded
  code and no server-side changes.
- FlightAssistant fork: new telemetry hook (`FAMcooMode.sample()`, `FAMcooVehicleState`,
  `FAMcooVehicleTelemetry`). In full-data mode `AirDataComputer` and
  `HudDisplayDataComputer` read the vehicle snapshot (converted to FlightAssistant's
  nose-up pitch convention; forward speed projected on the aircraft nose), and the pitch
  ladder / heading scale are projected against the aircraft attitude instead of the camera,
  so third-person flight also reads correctly.
- `FAMcooMode.fullData` is now derived from telemetry availability instead of being set
  manually.
- Logs `FMTM telemetry active: full-data HUD` / `FMTM telemetry inactive: basic HUD` on
  mode changes, and warns once when FMTM is installed but too old to expose `FlyMeApi`.
- Licence: FMTM API is GPL-3.0-only, compile-time only, not embedded. FlightAssistant fork
  remains LGPL-3.0-only.

### Server

- No change. Server remains **26.2.13+mc26.2**.

## 26.9.0

### Client

- **FlightAssistant is now a fork, flattened into the mod jar** (no more nested jar).
  Upstream: `Henner4746/FlightAssistant` 3.2.0, commit `2de6419`. Source and build
  instructions live in `client/vendor/flightassistant/`.
- **The HUD switch no longer depends on the flight state.** With the switch on, the
  basic profile (heading / speed / altitude / vertical speed plus alerts) renders on
  foot, while gliding, or in a vehicle. The full instrument set is reserved for
  vehicle telemetry once Fly Me to the Mcoo exposes its persistent attitude API (R10).
- Removed the `FAConfigDisplayMixin` workaround; the display selection now lives in
  the fork.
- `fabric.mod.json` now declares the bundled dependencies explicitly:
  `architectury`, `fabric-language-kotlin`, `yet_another_config_lib_v3`.
- Fixed the Chinese labels of FlightAssistant's keybinds: `zh_cn.yml` used the old
  `key.flightassistant.*` path (and missed the `main` level), so the controls screen
  fell back to English. The block now uses `key.category.flightassistant.*`, matching
  `en_us` and `ru_ru`.
- Fixed the simple panel listing every FlightAssistant keybind twice (the same loop
  was duplicated in `HiOreSimpleScreen.visibleKeybinds()`).
- Simple panel keybinds: removed the ILS toggle (it stays in the hardcore panel),
  swapped the "Toggle mod enabled" and "Decrease thrust" slots, and balance the two
  columns by item count.
- **FlightAssistant settings now use the HiOre panel.** The YACL screen's three
  per-flight-state display tabs are gone (the HUD uses a fixed basic profile), and the
  options duplicated from the main panel (FA / HUD / safety switches and alert volume)
  were removed. Each section is a single card with padded, aligned flat rows; the only
  bottom button is `返回` (back to the main panel). Changes save immediately.
- The main panel's FlightAssistant entry is now labelled "打开 FlightAssistant 设置".
- Licence: the modified FlightAssistant fork remains LGPL-3.0-only; its full source
  ships with the project.

### Server

- No change. Server remains **26.2.13+mc26.2**.

## 26.8.0

### Client

- **Removed the bundled Do a Barrel Roll** and every barrel-roll related feature:
  the nested jar, the reflective config bridge, the controller takeover layer, the
  `ROLL` card in the hardcore panel, and the roll / sensitivity / damping controls
  in the simple panel.
- Camera roll for flown vehicles is the aircraft mod's job now. Players who want
  barrel rolls install Do a Barrel Roll themselves; this mod neither depends on it
  nor reads its configuration.
- **Cicada is no longer a required dependency** (it was only used by the bundled DaBR).
- Licence surface simplified: the jar only embeds FlightAssistant (LGPL-3.0-only).

### Server

- No change. Server remains **26.2.13+mc26.2**.

## 26.7.2

### Client

- Tidied `NOTICE.md` into two parts: the project licence and the embedded
  third-party components. No behavioural, UI or protocol change.
- Rebuilt and republished; functionally identical to 26.7.1.

### Server

- No change. Server remains **26.2.13+mc26.2**.

## 26.7.1

### Client

- The project itself is now licensed under **GPL-3.0-only** (was MIT). The old
  "MIT source + bundled GPL component" explanation is gone: the whole distribution
  is GPL-3.0, while the embedded LGPL component keeps its LGPL obligations.
- About page updated: GPL-3.0 licence line, no-warranty note, embedded component
  licences, and the source/licence URL.
- The bundled Do a Barrel Roll jar only differs in `fabric.mod.json` (ModMenu
  entrypoint removed). The patched file and the patch script now ship inside the
  jar under `licenses/`, giving downstream users the corresponding source.
- The jar now embeds `NOTICE_<name>.md` next to `licenses/GPL-3.0.txt` and
  `licenses/LGPL-3.0.txt`.

### Server

- Server **26.2.13+mc26.2**: licence metadata only (`fabric.mod.json`,
  `LICENSE`, `NOTICE.md`). No protocol, payload or data-format changes.
- Compatible with client 26.7.1.

## 26.7.0

### Client

- Added "Settings / About" tabs to the simple panel using HiOre `OreTabs`.
  - The settings page keeps every existing control and still scrolls as one page.
  - The about page shows the mod name, runtime version, a short description, license notes and credits.
  - The tab strip is fixed below the title bar and does not scroll with the content.
- Title bar layout unchanged: switcher menu top-left, hardcore button top-right.

### Server

- No server code changes.
- Server remains **26.2.12+mc26.2** and is compatible with client 26.7.0.

## 26.6.0

### Client

- Added cross-mod screen switching on top of HiOre E6.
  - The simple panel registers itself in `HiOreScreenRegistry` as `elytra_flight_simulator:panel`.
  - A menu icon button in the panel header opens the HiOre mod switcher drawer, which lists every registered HiOre screen and switches to it.
  - Opening this panel from another mod's switcher returns to the origin screen when closed.
  - HiOre minimum is now **26.52.60+** (E6 fix release: drawer captures input exclusively, repeat open toggles instead of stacking).
- No other behaviour changed.

### Server

- No server code changes.
- Server remains **26.2.12+mc26.2** and is compatible with client 26.6.0.

## 26.5.0

### Client

- Removed the PAPI client rendering feature.
  - Deleted `PapiDisplayMixin` and `PapiBlockDisplayAccessor`; the mixin config no longer lists them.
  - Removed the per-frame `Display.BlockDisplay#blockRenderState()` hook and lamp-head detection.
  - PAPI indication is now provided by a separate PAPI mod; this mod no longer reads `block_display` lamp heads.
  - Without that separate mod, lamps keep the datapack's nearest-player behaviour.
- Removed the PAPI contract documents from `docs/`.
- No other client behaviour changed: height callouts, FlightAssistant, Do a Barrel Roll, EFB/flight plan/nav, and both panels are untouched.

### Server

- No server code changes.
- Server remains **26.2.12+mc26.2** and is compatible with client 26.5.0.

## 26.4.0

### Client

- Updated PAPI head detection for **Mcoo-Lights-Addition 26.8.0**.
  - White heads: `minecraft:white_concrete`
  - Red heads: `minecraft:red_concrete`
  - Scale: `0.6 / 0.6 / 0.075` (epsilon `0.01`)
  - Java API uses `Blocks.CONCRETE.white()` / `Blocks.CONCRETE.red()`; NBT names remain `white_concrete` / `red_concrete`.
  - Head spacing, local-X ordering, center offset `1.5`, and thresholds `6.2° / 4.6° / 1.4° / -0.2°` are unchanged.
  - The per-frame `Display.BlockDisplay.blockRenderState()` hook is unchanged.
  - Lamp heads from 26.7.0 and older (`light[level=8]` / `cave_air`) are no longer recognised and fall back to the datapack's nearest-player behaviour.
  - PAPI client rendering remains always enabled.

### Server

- No server code changes.
- Server remains **26.2.12+mc26.2** and is compatible with client 26.4.0.

## 26.3.13

### Client

- Added per-player **PAPI client rendering**.
  - Supports PAPI lamp detection from **Mcoo-Lights-Addition** (`block_display` heads).
  - The client now colours each PAPI lamp head from the local player's eye position every frame.
  - Uses the per-frame `Display.BlockDisplay.blockRenderState()` path, not the cached `getBlockState()`.
  - Thresholds: `6.2° / 4.6° / 1.4° / -0.2°` for heads i0…i3.
  - Four lamp heads are identified by nearby display state and ordered by local X.
  - Looking at the back of a lamp keeps the last computed colour.
  - No configuration switch; PAPI client rendering is always enabled.
  - Servers without the client mod still use the datapack's nearest-player PAPI behaviour.

### Server

- No server code changes.
- Server remains **26.2.12+mc26.2** and is compatible with client 26.3.13.

## 26.2.13

### Client

- Renamed display name to **Mcoo Flight Simulator**.
- Hardcore panel now uses a fixed **640 × 360** design canvas.
  - Changing GUI scale scales the whole panel instead of reflowing controls.
  - Panel is centered and automatically reduced when the window is smaller than the design canvas.
  - Mouse input, drag scrolling, wheel scrolling, and scissor clipping are transformed with the panel.
- Hardcore panel background is now semi-transparent; the world remains visible around and between panel cards.
- Removed the legacy simple panel (`BetterElytraScreen`).
  - Simple panel now always uses HiOre.
  - HiOre **26.46.57+** is now a required dependency.
- Simple panel now uses HiOre `SCENE_WIDE` (448) with stable-width scroll content.
- Fixed simple-panel alignment:
  - Header title and hardcore button vertically centered.
  - FA settings and Done buttons use the same height and right edge.
  - Single callout master toggle uses one container instead of nested cards.
  - Removed the redundant bottom "面板" heading.

### Server

- No server code changes in this release.
- Server remains **26.2.12+mc26.2** and is compatible with client 26.2.13.

## 26.2.12

- Renamed the project and jars to Mcoo Flight Simulator.
- Split the repository into `main` (client) and `server` branches.
- Added GitHub Releases for client and server builds.
- Client: 26.2.12+mc26.2.
- Server: 26.2.12+mc26.2.

## Historical releases

Client versions 26.1.0 through 26.1.11 and server versions 26.1.0 through 26.1.1 are preserved under `client/releases/` and `server/releases/` in their respective branches.

## Versioning

```text
year . feature-total . fix-total
```

Only the year change resets the counters.
