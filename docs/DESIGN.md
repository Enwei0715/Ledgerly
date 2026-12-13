---
name: android-ui-ux-design-system
description: >
  Android-first UI/UX design guidelines featuring Translucent Frosted Glass (Glassmorphism),
  Liquid Morphing physics, Material 3 Expressive dual-track springs, user psychology, and
  seamless tactile & haptic choreography for Jetpack Compose apps.
version: "4.0.0"

# ==============================================================================
# LAYER 1: MACHINE-READABLE ANDROID DESIGN TOKENS (Customize per project)
# Rule: Use dp for layout/touch, sp for typography. Optimize RenderEffect blur & springs.
# ==============================================================================
context:
  platform: "Android (API 31+ RenderEffect / Material 3 Expressive / Jetpack Compose)"
  domain: "[e.g., Consumer Lifestyle / AI Assistant / Media / Fintech]"
  temperament: "[Liquid Glass Delight | Modern Tactile | Utility Precision]"
  motionScheme: "expressive" # expressive (fluid liquid morphing) | standard (utilitarian)
  defaultMode: "system"      # light | dark | system (supports Dynamic Color tinting)

colors:
  background: "#F5F7FA"            # Soft ambient canvas so translucent glass has depth
  surface: "#FFFFFF"               # Opaque fallback surface
  glassSurfaceLight: "rgba(255, 255, 255, 0.72)" # Frosted glass fill (Light mode)
  glassSurfaceDark: "rgba(28, 32, 38, 0.68)"     # Frosted glass fill (Dark mode)
  glassRimLight: "rgba(255, 255, 255, 0.85)"     # Top-left specular light edge
  glassRimShadow: "rgba(255, 255, 255, 0.18)"    # Bottom-right subtle refraction edge
  glassScrim: "rgba(15, 18, 24, 0.32)"           # Backdrop dim behind modal glass sheets
  foreground: "#14171A"            # High-contrast primary ink
  mutedForeground: "#5B626A"       # Secondary metadata (ensure contrast over blur!)
  outline: "rgba(20, 23, 26, 0.08)"
  primary: "#1A73E8"               # Single high-contrast brand accent
  onPrimary: "#FFFFFF"
  success: "#15803D"
  warning: "#B45309"
  destructive: "#DC2626"

glassmorphism:
  # Android RenderEffect Blur & Specular Edge Tokens
  blurThin: "12dp"                 # Floating chips, segmented pills, tooltips
  blurRegular: "24dp"              # Bottom navigation bar, floating dock, bubble switches
  blurThick: "36dp"                # Modal bottom sheets, full-screen overlays, drawers
  rimBorderWidth: "1dp"            # Gradient stroke (top-left bright -> bottom-right soft)
  saturationBoost: 1.15            # Slight vibrancy boost behind glass so colors don't look muddy
  fallbackOpacity: 0.94            # Graceful degradation when Battery Saver disables blur

typography:
  fontSans: "Google Sans, Inter, Roboto, sans-serif"
  fontMono: "JetBrains Mono, monospace"
  scale:
    display: { size: "36sp", lineHeight: "42sp", weight: 700, tracking: "-0.02em" }
    h1:      { size: "28sp", lineHeight: "34sp", weight: 700, tracking: "-0.015em" }
    h2:      { size: "22sp", lineHeight: "28sp", weight: 600, tracking: "-0.01em" }
    h3:      { size: "18sp", lineHeight: "24sp", weight: 600, tracking: "0em" }
    body:    { size: "16sp", lineHeight: "24sp", weight: 400, tracking: "0em" }
    small:   { size: "14sp", lineHeight: "20sp", weight: 400, tracking: "0em" }
    label:   { size: "12sp", lineHeight: "16sp", weight: 600, tracking: "0.04em" }

spacing:
  base: "4dp"
  scale: [4, 8, 12, 16, 20, 24, 32, 48, 64]
  screenPadding: "16dp"

radius:
  sm: "10dp"
  md: "16dp"
  lg: "22dp"
  sheet: "30dp"
  full: "999dp"

motion:
  # Material 3 Expressive Dual-Track Spring Physics + Liquid Morphing Multipliers
  # 1. Spatial Springs: Position, bounds, scale, cornerRadius morphing
  spatialLiquid:  { dampingRatio: 0.55, stiffness: 650 } # Gooey/droplet stretch & snap (switches, pills)
  spatialFast:    { dampingRatio: 0.65, stiffness: 800 } # Tactile button compression & micro-morphs
  spatialDefault: { dampingRatio: 0.80, stiffness: 380 } # Seamless Container Transforms & bottom sheets
  spatialSlow:    { dampingRatio: 0.82, stiffness: 220 } # Full-screen shared-element transitions

  # 2. Effects Springs: Color, blur radius & opacity ONLY (critically damped = 1.0, NO shimmer)
  effectsFast:    { dampingRatio: 1.00, stiffness: 3800 } # Specular press bloom & icon tint
  effectsDefault: { dampingRatio: 1.00, stiffness: 1600 } # Glass opacity & backdrop blur transitions
  effectsSlow:    { dampingRatio: 1.00, stiffness: 800 }  # Scrim fades

  # Liquid & Tactile Deformation Ratios
  buttonPressScale: 0.96           # Gentle tactile press compression
  liquidStretchX: 1.18             # Horizontal droplet elongation during fast slide
  liquidSquashY:  0.88             # Vertical volume preservation during horizontal stretch
  dragRubberBand: 0.35             # Elastic resistance past scroll/drag boundaries

haptics:
  # Map UI events to Android HapticFeedbackConstants & Composition Primitives (API 30–35+)
  liquidGlide:    "SEGMENT_FREQUENT_TICK"      # Ultra-fine continuous ticks as finger glides across glass
  dropletSnap:    "TOGGLE_ON"                  # Crisp meniscus break/merge snap when liquid bubble locks
  dropletRelease: "TOGGLE_OFF"                 # Softer release snap when toggling off
  gestureStart:   "GESTURE_START"              # Subtle pickup tick when grabbing a glass sheet/pill
  gestureEnd:     "GESTURE_END"                # Cushioned settling thud when container morph completes
  thresholdCross: "GESTURE_THRESHOLD_ACTIVATE" # Distinct detent when pull/swipe arms an action
  pressConfirm:   "CONFIRM"                    # Double-tap clarity for primary CTA / completion
  errorReject:    "REJECT"                     # Sharp triple-pulse rejection for invalid input / blocked drag
---

# DESIGN.md — Android UI/UX, Frosted Glass & Liquid Tactile Guidelines

> **Core Mandate**: Design a user-centered, high-converting Android app that combines **Translucent Frosted Glass aesthetics**, **Liquid Morphing physics**, and **ethical user psychology**. Interfaces should never feel like rigid boxes snapping abruptly—every press, drag, and screen transition must flow like cohesive liquid across smooth glass, backed by synchronized physical haptics.

---

## 1. Domain Adaptation & Style Register

Calibrate the visual and tactile personality along five deliberate dials before designing screens:

| Dial | Spectrum | Android Expression |
| :--- | :--- | :--- |
| **Energy** | Quiet ↔ Loud | Accent saturation, Dynamic Color tinting, `Expressive` liquid bounce vs. `Standard` |
| **Finish** | Raw ↔ Polished | Translucent frosted glass (`blurRegular`), specular rim lighting, corner morphing |
| **Density** | Sparse ↔ Dense | Whitespace rhythm (`16dp` vs `24dp` gutters), floating glass docks vs. grounded cards |
| **Weight** | Light ↔ Heavy | Type weight contrast, frosted translucency vs. solid elevated surfaces |
| **Seriousness** | Playful ↔ Solemn | Liquid stretch ratio (`1.18` vs `1.04`), haptic richness, microcopy warmth |

---

## 2. Translucent Frosted Glass & Visual Hierarchy

### 2.1 Frosted Glass Craft (Glassmorphism Done Right)
Translucent glass must enhance depth and spatial context—never sacrifice legibility:
* **3-Layer Glass Recipe**: Every frosted glass surface must combine:
  1. **Translucent Tint** (`glassSurfaceLight` / `glassSurfaceDark`) with slight background saturation boost (`1.15x`) so underlying colors glow softly rather than turning muddy gray.
  2. **True Backdrop Blur** (`blurThin` `12dp` to `blurThick` `36dp` via Android `RenderEffect` / Compose `Modifier.blur`).
  3. **Specular Rim Border** (`1dp` directional gradient stroke—brighter on top-left `glassRimLight`, softer on bottom-right `glassRimShadow`) to simulate physical glass thickness and catch ambient light.
* **Contrast Safeguard**: Never place low-contrast muted text directly over busy, unblurred photography. Ensure text over glass maintains **`≥ 4.5:1` contrast** even over bright wallpapers, and provide an automatic high-opacity fallback (`fallbackOpacity: 0.94`) when Android **Battery Saver** or **Reduce Transparency** is enabled.
* **Limit Glass to Floating Layers**: Reserve frosted glass for **elevated, floating, or transitional layers** (bottom navigation dock, floating action pills, bubble switches, modal sheets, media players). Keep base scrolling feeds on a calm solid canvas (`background`) so the glass layers genuinely float above content.

### 2.2 Ditch Flat `Label: Value` Rows & Typography (`sp`)
* **Metrics over labels**: Differentiate data via **size, weight, contrast, and icons** instead of uniform `Label: Value` rows. Apply the **5px Blur Test**—primary metrics and the Primary CTA must remain unmistakably dominant.
* **Typography**: Max **2 font families**. Support Android **Dynamic Font Scaling** up to 150% without clipping. Left-align paragraphs > 3 lines; keep body at `16sp` and metadata `≥ 12sp`.
* **Law of Proximity**: Keep related elements tight (`Label` to `Input`: `6–8dp`) and separate groups generously (`20–24dp`).

---

## 3. Liquid Motion & Tactile Choreography

Treat UI elements like cohesive droplets of liquid resting on smooth glass. When touched, dragged, or transitioned, they **compress, stretch, flow, and seamlessly morph** into their next state without hard cuts.

### 3.1 The Golden Rule of Dual-Track Springs
* **Spatial Springs (`spatialLiquid`, `spatialDefault`)** drive position, scale, bounds, and `cornerRadius` morphing (allowing natural droplet overshoot).
* **Effects Springs (`effectsFast`, `effectsDefault`)** drive opacity, color, and blur radius (critically damped `dampingRatio = 1.0` so transparency never flickers or shimmers).
* **100% Interruptible**: Users can catch, reverse, or redirect any liquid transition mid-flight while preserving physical velocity.

### 3.2 Full-Lifecycle Liquid & Tactile Choreography Matrix

| Action Scenario | Liquid Visual & Glass Choreography | Spring Token | Synchronized Android Haptic |
| :--- | :--- | :--- | :--- |
| **1. Seamless Screen Transition (Liquid Container Transform)** | **Zero hard page cuts.** Tapping a glass card, pill, or FAB smoothly **morphs its bounds, corner radius (`22dp → 0dp`), and backdrop blur** directly into the destination screen (`SharedTransitionLayout`). Content crossfades inside the expanding container. | `spatialDefault` (bounds) + `effectsDefault` (fade/blur) | *Silent* during expansion; subtle `GESTURE_END` only if snapping a modal sheet into place. |
| **2. Button & Glass Pill Press** | Within `<16ms` of touch-down: subtle volume compression (`scale: 0.96`), corner radius tightens slightly (`16dp → 12dp`), and a **radial specular light bloom** illuminates under the fingertip, flowing toward the release point on lift. | `spatialFast` + `effectsFast` | Silent on light press; `CONFIRM` on high-stakes Primary CTA commit (e.g., Pay, Send). |
| **3. Liquid Bubble Switch & Floating Tab Indicator** | **Touch-down**: The frosted glass bubble widens horizontally (`scaleX: 1.18, scaleY: 0.88`) like a water droplet pressed under a thumb. **Drag**: Follows finger 1:1 with elastic neck tension before detaching. **Release**: Snaps across the track with damped droplet wobble while the inner icon morphs smoothly. | `spatialLiquid` + `effectsFast` | `SEGMENT_FREQUENT_TICK` while dragging across center; crisp `TOGGLE_ON` / `TOGGLE_OFF` the exact frame the droplet locks in. |
| **4. Dragging Glass Sheets & Cards** | **Grab**: Sheet lifts slightly with subtle border brightening. **Drag**: 1:1 finger tracking; pulling past top/bottom bounds engages progressive **liquid rubber-banding** (`0.35` resistance) and smoothly scales backdrop blur intensity (`0dp → 36dp`). | `spatialDefault` | `GESTURE_START` on grab → speed-modulated `PRIMITIVE_LOW_TICK` while scrubbing → `GESTURE_END` cushioned thud on settle. |
| **5. Swipe-to-Action & Pull-to-Refresh** | Action pill stretches organically out of the edge (`pill -> circle` morph) as pull distance increases, snapping into an armed circle once past the threshold. | `spatialLiquid` | `GESTURE_THRESHOLD_ACTIVATE` (distinct mechanical detent) the exact millisecond the action arms. |
| **6. Predictive Back Gesture (Android 14+)** | Swiping from screen edge smoothly shrinks the current glass container toward the swipe vector (`scale: 0.90`, `radius: 28dp`), revealing the underlying screen's live blur in real time. | Continuous 1:1 gesture-driven | `GESTURE_START` on edge catch + `GESTURE_THRESHOLD_ACTIVATE` when past commit point. |
| **7. Error / Boundary Rejection** | Horizontal damped oscillation (`±6dp`, 2 cycles) + brief red rim glow on the glass border. | `spatialFast` (`damping: 0.45`) | `REJECT` (sharp triple-pulse haptic rejection). |

### 3.3 Advanced Android Haptic Craft (`VibrationEffect.Composition`)
* **Never use legacy `Vibrator.vibrate(ms)`**—it produces a muddy, cheap buzz. Always use `View.performHapticFeedback(HapticFeedbackConstants.*)` or `VibrationEffect.Composition` (`PRIMITIVE_LOW_TICK`, `PRIMITIVE_TICK`, `PRIMITIVE_THUD`, `PRIMITIVE_CLICK`) tuned for linear resonant actuators (LRA).
* **Velocity-Coupled Haptics**: During continuous drags or fluid scrubbing, scale tick amplitude (`0.2` to `0.8`) proportionally to finger velocity so fast glides feel silky and slow adjustments feel precise.
* **Tactile Rest**: Never vibrate on passive screen loads, scroll-by animations, or non-interactive elements. Always respect system haptic settings.

---

## 4. UX Psychology & Ethical Conversion

* **Smart Defaults & Direct Value**: Pre-fill sensible defaults and expose live interactive content immediately instead of blank forms or multi-step walls.
* **Progressive Disclosure**: Show only what is needed for the current step (Hick's Law). Place contextual actions directly inside or adjacent to the glass card they affect.
* **Transparent Trust & Momentum**: Display clear upfront totals, honest timelines, and step indicators. Use contrast or loss framing ethically—**strictly zero dark patterns** (no hidden fees, pre-checked upsells, or confirm-shaming).
* **Action-Oriented Microcopy**: Use specific `Verb + Noun` labels (`"Save Workout"`, `"Unlock Pro"`) instead of vague `"Submit"` or `"OK"`.

---

## 5. Android Ergonomics, Navigation & Edge-to-Edge

* **Floating Glass Navigation Bar**: Keep bottom destinations to **3–5 core items**. Float the frosted glass pill/bar cleanly above the system navigation bar, respecting `WindowInsets.navigationBars` and `WindowInsets.statusBars` (Edge-to-Edge).
* **Thumb Zone & Touch Targets**: Place primary actions in the lower third of the screen. Enforce a minimum **`48×48dp`** touch target (expand invisible hit-slop if visual glass pill is smaller) with at least **`8dp`** separation between adjacent targets.
* **Controls Match Precision**: Use floating segmented glass pills for 2–4 options, tactile steppers for small numbers, and inline validation with actionable recovery hints.

---

## 6. System Thinking & All UI States

Design complete state matrices—never just the ideal Happy Path:
1. **Interactive**: `Default`, `Pressed` (liquid compression + specular bloom), `Focused` (high-contrast focus ring), `Dragging`, `Disabled` (reduced opacity, blur removed).
2. **Loading**: Smooth shimmer skeletons matching final card geometry (`>1s` delay) to prevent layout shift.
3. **Empty**: Empathetic illustration/icon, clear explanation, and a single Primary CTA to create the first item.
4. **No Results**: Clear feedback + one-tap `"Reset Filters"` pill.
5. **Error**: Plain-language explanation + constructive recovery action (`"Retry"`, `"Undo"`).
6. **Post-Action**: Seamless liquid transition from action button into a reassuring confirmation/tracking card.

---

## 7. Anti-Patterns & Pre-Ship QA Checklist

### Strict Anti-Patterns (Never Do These)
* **Muddy Over-Blurring**: Stacking multiple translucent glass layers on top of each other without contrast checks, making text unreadable.
* **Disconnected Hard Cuts**: Navigating between related master/detail views with abrupt cuts instead of a shared-element Liquid Container Transform.
* **Bouncy Opacity**: Animating alpha or background blur with an underdamped spring (`damping < 1.0`), causing distracting visual flashing.
* **Buzzing Haptics**: Using fixed-millisecond `vibrate(50)` calls or vibrating on every passive scroll item.
* **Ignoring System Insets**: Letting floating glass bars collide with the Android gesture navigation pill or camera cutout.

### Pre-Ship Verification Checklist
- [ ] **Glass Legibility**: Does all text over frosted glass pass **`≥ 4.5:1` contrast** on both light and dark wallpapers, with a clean fallback when Battery Saver disables blur?
- [ ] **Liquid Continuity**: Do primary card/button taps smoothly morph (`Container Transform`) into the next view with 100% gesture interruptibility?
- [ ] **Tactile & Haptic Sync**: Do bubble switches, button presses, and sheet drags combine `spatialLiquid`/`spatialDefault` springs with crisp `HapticFeedbackConstants`?
- [ ] **Thumb & Edge-to-Edge**: Are all interactive targets **`≥ 48×48dp`**, placed comfortably in the thumb zone, and padded cleanly against `WindowInsets`?
- [ ] **All States Covered**: Are Loading, Empty, No Results, Error, and Post-Action states designed and tested at 130% dynamic font size?