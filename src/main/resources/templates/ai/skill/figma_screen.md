# Skill: A Figma screen, built and proven on the phone (pixel-perfect)

Use it whenever a screen is built from a Figma design, made to match one, or checked against one: "build this frame",
"make it look like Figma", "fix the spacing on this screen". The rule: **a screen is done when a phone screenshot has
been compared with the Figma export and every real difference is fixed or written down.** It compiling, or looking
close, is not done.

Three sources of truth, one per question:

| Question | Source |
|---|---|
| What should it look like? | the Figma frame |
| What does it look like? | a screenshot of the running app on a phone |
| Do they match? | `scripts/figma_compare.py` and your own look at its images |

The code wins over this file. If a name here disagrees with the project, follow the project and fix this file.

---

## 0. Before you start

| You need | Where it comes from |
|---|---|
| The frame | a Figma link: `https://www.figma.com/design/<fileKey>/<fileName>?node-id=<a>-<b>` (the node id is `<a>:<b>`; a branch link `/design/<fileKey>/branch/<branchKey>/...` uses `<branchKey>` as the file key) |
| Access to Figma | the Figma MCP tools, if your agent has them; else the REST API with the token in the env variable `FIGMA_ACCESS_TOKEN` |
| The screen | an existing one (its layout), or a new one: `artisan make:screen <name>` / `artisan make:feature <name>` first |
| A phone | `adb devices -l` lists one (emulator or USB). None: build and compare what you can, and say the phone check is still to do |

**The token is a secret.** Read it from the environment only. Never ask for it in the chat, never print it, never
write it into a file, a command you show, a log, a commit or a report. Missing: say so and stop the Figma part.

Work in `build/figma/<screen>/` (git-ignored): the spec, the exports, the screenshots, the comparison. Nothing in
there goes into a `res/` folder until it's a real asset.

## 1. Read the whole design

Read every visible layer of the frame, not just the frame itself. Skip layers with `visible: false`.

**With the Figma MCP tools** (names as the Figma MCP server gives them):

| Tool | For |
|---|---|
| `get_metadata` | the layer tree: names, ids, sizes, positions. Start here on a big frame |
| `get_design_context` | one layer's exact values (and a code sketch: it's web code, **translate it, never paste it**) |
| `get_variable_defs` | the design's variables: colours, spacing, type styles |
| `get_screenshot` | the reference picture of a layer or the frame |
| asset download / export | icons as SVG, images as PNG |

**With the REST API** (curl reads the token itself; nothing secret on the command line you show):

```sh
mkdir -p build/figma/<screen>
curl -s -H "X-Figma-Token: $FIGMA_ACCESS_TOKEN" \
  "https://api.figma.com/v1/files/<fileKey>/nodes?ids=<nodeId>" -o build/figma/<screen>/nodes.json
# a PNG / SVG of any layers: the answer holds short-lived URLs, download them at once
curl -s -H "X-Figma-Token: $FIGMA_ACCESS_TOKEN" \
  "https://api.figma.com/v1/images/<fileKey>?ids=<id1>,<id2>&format=svg" -o build/figma/<screen>/svg.json
```

Write what you read into `build/figma/<screen>/spec.md`, one row per element, **before any layout code**:

| Layer (id) | Android view | Size | Padding / gap | Colour | Text style | Asset |
|---|---|---|---|---|---|---|
| `Title` (12:4) | `TextView` | wrap × wrap | top 24 | text → `appTextPrimary` | 22 / 28, Medium, 0 | - |
| `Save` (12:9) | `MaterialButton` | match × 48 | h 16 | fill → `appPrimary`, radius 12 | 16 / 24, SemiBold | - |
| `Back` (12:2) | `ImageButton` | 24 × 24 | - | → `appIconTint` | - | `ic_back.xml` |

Read for each: size and position, auto-layout direction, alignment, padding, gap, hug / fill / fixed, constraints,
clipping; fills (with alpha), strokes, gradients, corner radii (each corner), opacity, shadows, blur; font family,
weight, size, line height, letter spacing, alignment, case, decoration, truncation; component instances, variants,
overrides, repeated items.

## 2. Map it onto the project

**First, which path.** Build the screen in the toolkit it already uses: XML views (a layout file, ViewBinding) or
Jetpack Compose (`setContent { }`, `@Composable`). A new screen follows the other screens of its module. Never move
a screen from one to the other to match a design: this section is the XML path, **2b** is the Compose path.

```sh
rg -l "setContent \{|@Composable" --glob "*.kt" <module>   # any hit: the module is Compose
```

Reuse before you add. Search first:

```sh
rg -l "TextAppearance|<style name" --glob "*.xml" core/foundation/theme feature app
rg -l "<shape|<vector" --glob "*.xml" -g "**/drawable*/**"
rg -l "<include|<merge" --glob "*.xml"           # shared layout pieces
```

| Figma | Android, in this project |
|---|---|
| Frame | the screen's own layout (`activity_<screen>.xml`, ViewBinding), in its feature module |
| The screen's root | a `ConstraintLayout` (flat: every element placed against the parent or a neighbour). See **ConstraintLayout first** below |
| Auto layout, vertical / horizontal | a chain inside the ConstraintLayout (`layout_constraintVertical_chainStyle="packed"`); a `LinearLayout` only for a small self-contained group (a row inside a card) |
| Gap | the margin on the next element's constraint (`layout_marginTop="16dp"` on `top_toBottomOf`) |
| Hug / fill / fixed | `wrap_content` / `0dp` (match constraints) between two anchors / the dp value |
| A position in % of the frame | a `Guideline` (`layout_constraintGuide_percent="0.5"`), or a bias (`layout_constraintHorizontal_bias="0.3"`) |
| An image or card with a fixed shape | width `0dp` across its anchors, height `0dp`, `layout_constraintDimensionRatio="16:9"`: it keeps Figma's shape at any phone width |
| A colour | a role of the scheme, `?attr/app*` (**theme** skill). The brand is `primary` in `app_colors.xml`. A colour no role fits: add a role (attrs, palette light + dark, both themes). **Never a hex in a layout** |
| Opacity | `android:alpha`, or the alpha in the role's colour when only the fill is see-through |
| A text style | a `TextAppearance.App.<Name>` style in the theme module (`res/values/type.xml`, add the file if it's missing), used as `android:textAppearance` |
| Font | `res/font/` in the theme module (licensed files only), a `<font-family>` XML, set in the text style |
| Corner radius, stroke | `MaterialCardView` (`cardCornerRadius`, `strokeWidth`, `strokeColor`) or a `bg_<name>.xml` shape; each corner its own radius when Figma has them |
| Shadow | `cardElevation` / `elevation`. Android shadows aren't Figma's: get the size and offset close, and note it |
| Icon | the SVG as a VectorDrawable, `ic_<name>.xml` (Android Studio › Vector Asset, or `svg2vector`). One-colour icons take `app:tint="?attr/appIconTint"` (or the role Figma means) |
| Image | WebP from the Figma export, `img_<name>.webp`: `drawable-nodpi` at the size it's drawn, or one file per density bucket for big pictures |
| Status bar / home indicator in the frame | never drawn. The screen's `ScreenConfig` says it: `copy(insets = ..., systemBars = ..., barIcons = ...)` (**screen-pipeline** skill). No padding by hand for the bars |
| Text | `res/values/strings.xml` of the module, never a literal in the layout; then `artisan make:lang` |
| A value used twice or more | `res/values/dimens.xml` of the module, named for what it is (`spacing_screen`, `radius_card`) |

**Sizes.** A Figma phone frame is in dp at 1x (frames 360, 393, 411, 412 wide). Use the numbers as dp, and text
sizes as sp. Letter spacing: Figma px ÷ font size = Android `letterSpacing` (em). Line height: `lineHeight` in the
text style, and `includeFontPadding="false"` so the first line sits where Figma puts it.

### ConstraintLayout first

It gives the most control and the closest match: one flat layer, every edge tied to something Figma also ties it
to, sizes as ratios so nothing stretches out of shape.

```xml
<androidx.constraintlayout.widget.ConstraintLayout
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="?attr/appBackground">

    <!-- the screen's side margins as guidelines: every element lines up on them -->
    <androidx.constraintlayout.widget.Guideline
        android:id="@+id/start"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:orientation="vertical"
        app:layout_constraintGuide_begin="@dimen/spacing_screen" />

    <androidx.constraintlayout.widget.Guideline
        android:id="@+id/end"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:orientation="vertical"
        app:layout_constraintGuide_end="@dimen/spacing_screen" />

    <!-- Figma: 361 × 203, fill width: the ratio keeps that shape on any phone -->
    <com.google.android.material.imageview.ShapeableImageView
        android:id="@+id/cover"
        android:layout_width="0dp"
        android:layout_height="0dp"
        android:layout_marginTop="24dp"
        android:scaleType="centerCrop"
        android:src="@drawable/img_cover"
        app:layout_constraintDimensionRatio="361:203"
        app:layout_constraintEnd_toEndOf="@id/end"
        app:layout_constraintStart_toStartOf="@id/start"
        app:layout_constraintTop_toTopOf="parent"
        app:shapeAppearance="@style/ShapeAppearance.App.Card" />

    <TextView
        android:id="@+id/title"
        android:layout_width="0dp"
        android:layout_height="wrap_content"
        android:layout_marginTop="16dp"
        android:text="@string/cover_title"
        android:textAppearance="@style/TextAppearance.App.Title"
        app:layout_constraintEnd_toEndOf="@id/end"
        app:layout_constraintStart_toStartOf="@id/start"
        app:layout_constraintTop_toBottomOf="@id/cover" />
</androidx.constraintlayout.widget.ConstraintLayout>
```

| Figma | ConstraintLayout |
|---|---|
| Frame padding | two `Guideline`s (`Guide_begin` / `Guide_end`), or `parent` + margins |
| Fixed size W × H | `W dp` × `H dp` |
| Fill width, fixed shape (images, cards, video) | `0dp` × `0dp` + `layout_constraintDimensionRatio="W:H"` with Figma's own numbers. **Images always get a ratio**, never a fixed height on a stretching width |
| Fill width, height from content | `0dp` × `wrap_content` |
| Width as a share of the frame (a 40 % column) | `0dp` + `layout_constraintWidth_percent="0.4"` |
| Stack with equal spacing | a chain, `spread` / `spread_inside`; packed with gaps: `packed` + margins |
| Centred, or off-centre | both sides constrained + `bias` (Figma x ÷ free space) |
| Text next to an icon, on one line | `layout_constraintBaseline_toBaselineOf` for text to text; `top` + `bottom` to the icon for centring |
| A group several elements wrap round (a card's background) | a `View` behind them constrained to the first and last, or a `Barrier` for the tallest of a row |
| Something that may be hidden | constraints that hold with it `GONE` (`layout_goneMarginTop`) |

Only when a group is truly self-contained (a list row, a chip) does it get its own small layout, which is itself a
ConstraintLayout or a `LinearLayout` of 2-3 views. No `RelativeLayout`, no nesting `LinearLayout`s three deep.

**Image sizes.** Take the ratio from the Figma layer's own W × H (`361:203`), not a rounded `16:9`, unless the asset
is that. `scaleType` follows Figma's fill: *Fill* → `centerCrop`, *Fit* → `fitCenter`. Export the image at the
largest size it's drawn (its dp width × 3 for xxhdpi, or × the phone's density ÷ 160) so it isn't scaled up.

**A frame narrower or wider than the phone** (a 375 iOS frame on a 411 dp phone): don't scale the layout to fill
the phone. Fixed things keep their dp, stretchy things follow their constraints (fill → stretches). Compare at the
same dp and expect the stretched parts to differ.

## 2b. The Compose path

The same spec, the same rules (reuse first, roles not hex, strings in `strings.xml`, window things in
`ScreenConfig`), in Compose. Search the project's own Compose pieces first:

```sh
rg -n "MaterialTheme|lightColorScheme|Typography\(|staticCompositionLocalOf" --glob "*.kt"   # its Compose theme
rg -n "^@Composable\s*\n?\s*(internal |public )?fun [A-Z]" --glob "*.kt" -U              # shared composables
```

| Figma | Compose |
|---|---|
| Frame | the screen's root `@Composable` (`<Screen>Screen(state, onEvent)`), the state from its ViewModel |
| Auto layout, vertical / horizontal | `Column` / `Row`; overlapping layers in `Box`; a screen where elements line up across groups (or need a % or a barrier): `ConstraintLayout` from `constraintlayout-compose` (add it if the project hasn't got it) |
| Gap | `Arrangement.spacedBy(<gap>.dp)` |
| Padding | `Modifier.padding(start = .., top = .., end = .., bottom = ..)` |
| Hug / fill / fixed | the default (wraps) / `fillMaxWidth()`, `weight(1f)` / `size(..)`, `height(..)` |
| Primary / counter alignment | `Arrangement.*` / `Alignment.*` (`horizontalAlignment`, `verticalAlignment`) |
| A colour | the project's Compose colours (`MaterialTheme.colorScheme.*` or its own `AppTheme.colors.*`). An app themed in XML (`?attr/app*`): read the role, `Color(LocalContext.current.themeColor(ThemeR.attr.appCard))`, through one small `appColor(attr)` helper, not copied per call. **Never `Color(0xFF...)` in a screen** |
| Opacity | `Modifier.alpha(..)` for the whole layer, `color.copy(alpha = ..)` for one fill |
| Gradient | `Brush.linearGradient(..)` / `radialGradient`, its stops from the spec |
| Corner radius, stroke, clipping | `RoundedCornerShape(12.dp)` (each corner its own when Figma has them), `Modifier.border(1.dp, color, shape)`, `clip(shape)` |
| Shadow | `Modifier.shadow(elevation, shape)`: close, never exact; note it |
| A text style | a `TextStyle` in the project's `Typography` (or its type object), used as `style =`: `fontSize`, `lineHeight` and `letterSpacing` in sp straight from Figma's px |
| Font | `res/font/` + a `FontFamily(Font(R.font.x, FontWeight.Medium))`, set in the text style |
| Icon | the same VectorDrawable, `Icon(painterResource(R.drawable.ic_back), contentDescription, tint = ..)`; `Image(..)` for a multi-colour one |
| Image | `Image(painterResource(R.drawable.img_x), null, Modifier.fillMaxWidth().aspectRatio(361f / 203f), contentScale = ContentScale.Crop)`: Figma's own W ÷ H, the crop Figma shows |
| A share of the width | `Modifier.fillMaxWidth(0.4f)`, or `weight(..)` in a `Row` |
| Text | `stringResource(R.string.x)`, never a literal |
| Repeated block | one `@Composable` with parameters; a list: `LazyColumn { items(..) { Row(it) } }` |
| Status bar / home indicator in the frame | still `ScreenConfig` (**screen-pipeline** skill). Don't add `systemBarsPadding()` on top of insets the screen already gets: that pads twice |
| A value used twice or more | a named `val` next to the screen (`private val ScreenPadding = 16.dp`) or the project's dimens object |

**Text that sits where Figma puts it.** Figma centres the line height around the text. In the style:

```kotlin
val Title = TextStyle(
    fontSize = 22.sp,
    lineHeight = 28.sp,
    letterSpacing = 0.sp,
    fontWeight = FontWeight.Medium,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.None,
    ),
)
```

**A preview at the frame's size** is the quick check before the phone (it doesn't replace it):

```kotlin
@Preview(widthDp = 393, heightDp = 852, showBackground = true)
@Preview(widthDp = 393, heightDp = 852, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SettingsScreenPreview() = SettingsScreen(state = SettingsState.sample, onEvent = {})
```

**Modifier order is layout.** `padding` then `background` pads outside the fill, `background` then `padding` inside
it; `clickable` before `padding` makes the padding tappable. Read Figma's layers to pick the order.

## 3. Build it

- In the project's own shape: the screen from `make:screen` / `make:feature`, its ViewModel, `?attr/app*`, the
  Screen Pipeline for window things. Don't touch other screens to make this one match.
- One repeated block (a row, a card) is one layout (`item_<name>.xml`, or `<include>`) or one `@Composable`, not
  copied five times.
- Names from the Figma layers, cleaned up: `ic_compare`, `img_product`, `bg_compare_card`. Keep a table, Figma id →
  file, in the spec.
- Write down every value you couldn't match and why, as you go (a missing font, a blur Android can't draw).

## 4. Run it on the phone

```sh
adb devices -l
adb shell wm size          # e.g. Physical size: 1080x2400
adb shell wm density       # e.g. Physical density: 440
artisan app:install        # build, install, launch
```

The phone's width in dp = px × 160 ÷ density (1080 × 160 ÷ 440 = 393 dp). Compare it with the frame's width now: it
decides what can match exactly.

Open the screen the way a user would (`artisan app:open <deep link>` when it has one, else tap there). Then:

```sh
artisan app:demo on        # a clean status bar: 12:00, full battery, no notifications
adb exec-out screencap -p > build/figma/<screen>/device.png
```

Check the screen opened: no crash (`artisan app:logcat`), nothing cut off, no scrolling the design doesn't have.

## 5. Export the reference

Export the frame as PNG at **scale = the phone's px width ÷ the frame's width** (393 frame, 1080 px phone → 2.75),
so both pictures have the same width and nothing is resized: `get_screenshot`, or
`.../v1/images/<fileKey>?ids=<nodeId>&format=png&scale=2.75`. Save it as `build/figma/<screen>/figma.png`.

## 6. Compare

```sh
python ai/src/main/java/ai/scripts/figma_compare.py build/figma/<screen>/figma.png \
    build/figma/<screen>/device.png --out build/figma/<screen>/round1 --density 440 --cut-top <status bar px>
```

`--cut-top` / `--cut-bottom` take the system bars off the screenshot when the frame has none (`--figma-cut-*` when
the frame draws them). It writes `side_by_side.png`, `overlay.png`, `diff.png`, `boxes.png` and `report.json`, and
prints each area that differs, largest first, in px and dp.

**Look at the pictures yourself**, `boxes.png` and `overlay.png` first: the numbers say where, your eyes say what.
Then sort each box:

| Level | What | Fix |
|---|---|---|
| Critical | a missing or extra element, the wrong layout, the wrong asset, a big size difference | first |
| High | spacing, alignment, a text style, a colour | next |
| Medium | a radius, a stroke, a shadow, an icon a few dp off | then |
| Low | anti-aliasing, how a font is drawn, the shadow's softness | write down, don't chase |

## 7. Fix, and compare again

Take the biggest difference, find its cause in the layout or the style (not a nudge that hides it), fix it,
`artisan app:install`, screenshot, compare into `round2`, `round3`... Stop when only Low is left, or when a round
changes nothing: then write down what's left and why.

Never edit the reference to make it match, never resize one picture to fit the other, never change another screen.

## 8. Check what Figma doesn't show

- `artisan app:dark on`: the screen in dark mode. Figma is often light only: in dark, every colour must still come
  from its role, and nothing may become unreadable.
- `artisan app:font 1.3`: bigger text: nothing cut, nothing overlapping.
- The buttons, fields and lists work; the screen's events fire (**analytics-events** skill).
- `artisan app:logcat`: no resource or font errors. `artisan app:demo off` at the end.

## 9. Report

Write it into the feature's plan (`plan/<feature>.md`, **Verified**; **workflow** skill), and give the same to the
person:

```markdown
### <Screen>: matched to Figma
- Frame: <fileName> › <frame name> (<nodeId>), <w>×<h>
- Phone: <model>, Android <n>, <px w>×<px h>, <dpi> dpi (<w> dp)
- Built with: <XML views | Compose>
- Files: <created / changed, one per line>
- Colours: reused <roles>; new <roles, with light / dark values>
- Text styles, spacing, radii: <reused / new>
- Assets: <ic_..., img_..., fonts, each with its Figma id>
- Comparison: round 1 <x> % differs, <n> areas → final <y> % differs, <m> areas
  (build/figma/<screen>/final/boxes.png, overlay.png, diff.png)
- Left as is: <each difference, its level and why>
- Checked: build ✔ installed ✔ opened ✔ dark ✔ font 1.3 ✔ logcat clean ✔
```

Say plainly what wasn't done: no phone, no token, a screen that couldn't be reached. Never report a comparison you
didn't run.

## Checklist

1. The frame, Figma access and a phone are there; the token stays in the environment.
2. Every visible layer is read, and `build/figma/<screen>/spec.md` is written before layout code.
3. The screen's own toolkit is used (XML or Compose, never switched); existing styles, roles, drawables, layouts and
   composables are searched and reused; anything new is named for what it is.
4. Colours are theme roles (`?attr/app*`, or the project's Compose colours), never a hex; text is in `strings.xml`;
   window things are `ScreenConfig`.
5. XML: a flat `ConstraintLayout`, guidelines for the screen margins; every image and fixed-shape card sized by
   Figma's W:H ratio (`aspectRatio` in Compose), never a fixed height on a stretching width.
6. Icons and images come from Figma exports, not look-alikes.
7. Built, installed, opened on the phone; the reference exported at the phone's scale.
8. `figma_compare.py` run, its pictures looked at, differences sorted and fixed in rounds.
9. Dark mode, font 1.3, logcat checked.
10. The report written in the plan, with the numbers and what's left.

## Gotchas

- **Figma's text box isn't Android's.** Figma centres the line height around the text; Android puts the extra
  space below unless `includeFontPadding="false"` and the line height is set in the style (Compose: the
  `PlatformTextStyle` + `LineHeightStyle` pair in 2b). Text that sits 2-4 dp too
  low is this.
- **Letter spacing units.** Figma gives px (or %), Android wants em: `px ÷ font size`. Pasting 0.5 makes it huge.
- **`get_design_context` gives web code** (and sometimes absolute positions). Use its numbers, build the Android
  layout from the structure: auto layout → `LinearLayout` / constraints, never a pile of absolute margins.
- **Export URLs expire** (the REST image endpoint answers with short-lived links): download right away.
- **A status bar drawn in the frame** is not a view to build: it's the system's. Cut it before comparing.
- **The frame width isn't the phone's** on most phones. Don't stretch fixed art or text to close the gap.
- **Compose letter spacing is sp, XML's is em.** Figma px go straight in as `.sp` in Compose; in XML divide by
  the font size.
- **A fixed height on a stretching image** looks right on the Figma width and squashed or cropped on every other
  phone: give it a ratio (`layout_constraintDimensionRatio`, `aspectRatio`).
- **Hidden layers and unused variants** are in the file too: build only what's visible in this frame.
- **Shadows and blur** never match exactly: Android's elevation shadow comes from a light source. Close, then note it.
- **Fonts**: a font Figma uses but the project doesn't have (or isn't licensed for) shows as a different width
  everywhere. Get the file, or say which font stands in.
- **Ad slots** in a design are placeholders: the real slot comes from the **wire-ad** skill, and its content will
  never match the picture.

## Connected

| | |
|---|---|
| Start from | `artisan prompt <screen> "..."` |
| Commands | `artisan make:screen`, `artisan app:shot` |
| Prove it | `scripts/figma_compare.py` on a screenshot, `artisan check:strings` |
| Next to it | [theme.md](theme.md), [feature.md](feature.md), [wire_ad.md](wire_ad.md) |
