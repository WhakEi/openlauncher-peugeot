# Climate control for Hiworld / HCN head units (PSA_W22)

This fork adds car climate control to Open Launcher for Hiworld/HCN MediaTek head
units, verified against the CAN profile **PSA_W22** (2016 Peugeot 4008 /
2017 Peugeot 5008 / 2021 Peugeot 208). **No root and no bootloader changes are needed.**

It ships as **two APKs** built from this one project:

| Module | APK / package | What it is |
|---|---|---|
| `:app` | `com.openlauncher.app` | Open Launcher with a driver-friendly **CLIMATE** home-screen tile |
| `:climate` | `com.openlauncher.climate` ("Climate") | Full-screen climate panel, every control on one screen, no menus. Add it to the sidebar. |
| `:climate-core` | (library) | Shared climate connection used by both |

## Two ways the car is reached

`:climate-core` reads state the same way in all cases, and chooses the best
available path for **sending** commands:

1. **Full control (preferred).** When the app runs as the system user, it writes
   climate commands straight to the CAN box, exactly as the stock AutoCan app does
   — reaching **every** function, including the three vents, A/C MAX and AUTO
   intensity, and setting explicit values instead of blind toggles.
2. **Basic control (fallback).** Otherwise it uses AutoCan's exported remote
   buttons for the functions those cover, and opens AutoCan's own climate page for
   the rest (vents / MAX / intensity). This needs no special signing.

The app shows which path is active in its status line ("Live from car" vs "Live
from car · vents via stock page").

### Reading state (both paths)

The stock AutoCan app owns the MCU serial link and exposes
`com.hcn.autocan/.service.CanService` (exported, no permission). Its binder
implements the OEM interface `com.hcn.autocan.aidl.IAirCtrlServices`:

| transaction | method | notes |
|---|---|---|
| 1 | `airCtrl(int ctrlId, int action)` | action 0 = press, 1 = release (basic path) |
| 2 | `registerCallBack(IAirCallBack)` | AutoCan pushes the OEM `AIR` state object |
| 3 | `unRegisterCallBack(IAirCallBack)` | |

`IAirCallBack.CallBackEvent(in AIR)` (transaction 1) carries the full state. The OEM
binder is hand-written, so `:climate-core` reproduces its descriptors, transaction
codes and the `AIR` parcel (OEM classes copied verbatim). The broadcast
`action.hcn.air.control` is a fallback before the service is bound.

### Full control: direct CAN-box frames

When the app runs as **`android.uid.system`** AND the unit is configured for the
Hiworld PSA protocol (`hcnhw/can_type_settings` company = 3, `hcnhw/car_model_settings`
in 1510–1536), `PsaCanBox` writes the CAN box the same way AutoCan does:

```
payload = { 0x02, 0x3B, function, value }
frame   = 5A A5 + payload + ((sum(payload) & 0xFF) - 1)   # PacketManager.packHead_5AA5
```

written to the UART AutoCan already has open (resolved from `/proc/<autocan-pid>/fd`,
`/dev/ttyS2` on MT8163). PSA_W22 function ids (`HW_PeugeotDecoder.callBackOnTouch`):

| function | meaning | value |
|---|---|---|
| 1 | climate power | 0/1 |
| 2 | A/C | 0/1 |
| 3 | A/C MAX | 0/1 |
| 4 | AUTO | 0/1 |
| 5 / 6 | front / rear defrost | 0/1 |
| 7 | auto-recirc helper | 0/1 |
| 8 / 9 / 10 | windshield / face / feet vent | 0 closed, 1 open |
| 11 | fan | 1 up, 2 down |
| 12 / 13 | driver / passenger temp | 1 up, 2 down |
| 14 | AUTO intensity | 0 soft, 1 normal, 2 fast |
| 15 | DUAL | 0/1 |
| 16 | recirculation | 0/1 |

Recirc on = `{7,0}`+`{16,1}`; fresh air = `{7,0}`+`{16,0}` (AutoCan's own sequence).
The port's baud/raw settings are left exactly as AutoCan configured them; nothing is
ever read from it. A unit-test asserts every generated frame byte-for-byte against a
re-implementation of AutoCan's own `packHead_5AA5`.

#### Why system signing works here (no root, no flash)

This unit's whole ROM — AutoCan, HLauncher, FirstMate, AutoSetting — is signed with
the **public AOSP platform test key** (cert SHA-256
`c8a2e9bc…51192ab8`). The Climate APK is signed with that same key
(`climate/aosp-platform-testkey.p12`, built from the public
`build/target/product/security/platform.*`) and declares
`android:sharedUserId="android.uid.system"`, so Android runs it as the system user
alongside AutoCan — enough to open the port AutoCan opened. This is **not a secret
key** and grants nothing on a normally-signed retail device; it only lines up
because this particular ROM shipped signed with the test key.

### Basic control: AutoCan remote buttons

| ctrlId | function | | ctrlId | function |
|---|---|---|---|---|
| 1 | power | | 8 | recirculation |
| 2 / 3 | fan + / − | | 9 / 10 | front / rear defrost |
| 4 / 5 | driver temp + / − | | 13 | AUTO |
| 6 / 7 | passenger temp + / − | | 14 | DUAL |
| | | | 16 | A/C |

Vents, A/C MAX and AUTO intensity have no remote button, so on the basic path the
Climate app opens AutoCan's own climate page directly (`CanActivity` +
`ToFragment=com.hcn.autocan.hiworld.ford.Fragment_AirSetMondeo`, the page the
decoder itself uses), skipping AutoCan's menu.

## Constant refresh

Both apps stay live with the car at all times:

- `:climate-core` **binds AutoCan once and never unbinds** (the launcher acquires it
  at start-up), so any change the driver makes with the car's own hardware buttons
  is pushed to both apps — even while no climate screen is showing.
- State is persisted and **shared between the two apps** through a small
  `ContentProvider` (`<pkg>.climatestate`): whichever app starts later adopts the
  newer state, so the tile and the full app never disagree.
- Our own explicit commands update the display immediately (optimistic), and the
  car's next report confirms.

**Power off:** the PSA decoder only pushes state while the climate is on; turning it
off arrives as silence. For hardware power-off there is no event to show (state stays
last-known); for our own power press, OFF is inferred when no reply arrives within
~1.6 s.

**AutoCan's own popup:** AutoCan shows its 3-second A/C popup whenever the climate
changes. Leave it enabled — the same code path is what pushes state to these apps
(`air_info_show = 0` would hide the popup *and* stop live updates). The apps do **not**
poll the car (a poll would trigger that popup); they only listen.

## The Climate app (`:climate`)

Derived from AOSP **packages/apps/Car/Hvac** (Google's reference car HVAC panel,
Apache 2.0, see `climate/NOTICE`). Kept: its UI components and per-feature
controllers. Replaced: the Android Automotive `CarHvacManager` backend
(→ `HvacController` on `:climate-core`), and the system-overlay host +
collapse/expand state machine (→ a normal full-screen `ClimateActivity` that is
always fully open, scaled to the screen by `FitScaleLayout`).

Every PSA function on one screen, no menus: power, A/C, A/C MAX, AUTO + AUTO
intensity, DUAL, recirculation, front/rear defrost, driver & passenger temperature,
fan, and the three vents (windshield / face / feet). Driver-focused changes:
temperature bars permanently open with the whole upper / lower part as ▲ / ▼ targets
and the car's real value ("22.5°", "LO", "HI"); press-and-hold repeat slowed to
250 ms; fan bar matches the car's 8 levels (OFF · 7 segments · MAX) and taps set an
absolute level; active toggles are filled and outlined in the accent; seat heaters
hidden (not on this car).

## The launcher tile (`:app`, widget id `CLIMATE`)

Only what you use while driving, sized to the cell (buttons 56–88 dp):

- 1×1: driver temp − / + and fan − / +
- 2×1: + A/C toggle and "open Climate"
- 3×1: + passenger temp − / +

It reflects car-side changes live. Tapping a temperature (or the open button) opens
the full Climate app; if it isn't installed, AutoCan's climate page opens instead.

## Build

Android Studio (Gradle JDK 17–21), or:

```
./gradlew :app:assembleDebug :climate:assembleRelease
```

Outputs: `app/build/outputs/apk/debug/app-debug.apk` and
`climate/build/outputs/apk/release/climate-release.apk` (the Climate release is the
one signed with the platform key — see below).

## Tests

```
./gradlew :climate:testDebugUnitTest :app:testDebugUnitTest
```

Runs both apps on the Android 9 (API 28) framework via Robolectric at 1024×600,
against a fake AutoCan that speaks the OEM Binder protocol, and checks:

- every generated CAN frame byte-for-byte against AutoCan's own framing;
- full-control mode emits the exact frame for each control (and nothing via AutoCan);
- basic mode uses AutoCan buttons and opens the stock page for vents;
- hardware-button changes appear live, including while the app is backgrounded.

Screenshots are written to `*/build/screens/`.

## Install & use

1. **Climate** must be the platform-signed **release** APK for full control. Install
   it first; if you already have an older build, **uninstall it first** (the
   signature and shared-uid change). If it refuses to install as a system app on your
   unit, the basic-control build still works — it just routes vents through the stock
   page.
2. Install the launcher APK and set Open Launcher as the Home app.
3. Home edit mode → add the **CLIMATE** tile; a 2×1 or 3×1 tile works best.
4. Add **Climate** to the sidebar from the app picker.

> The launcher APK in the deliverables is signed with a throwaway debug key. If you
> build it yourself in Android Studio it gets your own debug key — uninstall the
> provided one first in that case, or just use your own build.

## Licensing

Open Launcher: MIT (per its README). `:climate`: Apache 2.0 (AOSP-derived; modified
files carry a notice). The `com.hcn.autocan.*` classes in `:climate-core` are the
stock app's own, included unmodified so the Binder parcel layout matches at runtime.
The AOSP platform key is public and carries no secret. All of this is interop for
personal use on your own vehicle.
