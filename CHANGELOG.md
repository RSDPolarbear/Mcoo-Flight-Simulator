# Changelog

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
