# Corporate Design System

The Corporate Design System is the shared foundation of the group's apps: one shared set of color roles, fonts, icons, sizes and building blocks, so every product is recognisable as its brand, each industry's brands are as alike or as distinct as that industry has chosen, and every product shares the group's quality, accessibility and behaviour, on phones, tablets, desktop and the web, in every language we sell in.

This page is for anyone who applies the system to an app, new or existing. You don't need to read code to use it. The detail sits in [spec/spec.md](spec/spec.md), which this page points to throughout. Where this page says **planned**, the spec describes it but the files don't hold it yet.

## Table of contents

- [What the system gives you](#what-the-system-gives-you)
- [Layers: core, packs and brands](#layers-core-packs-and-brands)
- [Platforms](#platforms)
- [Using it on the web](#using-it-on-the-web)
- [Using it on Android](#using-it-on-android)
- [Languages and their fonts](#languages-and-their-fonts)
- [Rules every app follows](#rules-every-app-follows)
- [What each app decides for itself](#what-each-app-decides-for-itself)
- [Applying it to an app](#applying-it-to-an-app)
- [Checks each app runs](#checks-each-app-runs)
- [Where things are](#where-things-are)
- [Versions](#versions)
- [Licences](#licences)
- [Asking for a change](#asking-for-a-change)

## What the system gives you

| Part | What it is | Details |
| --- | --- | --- |
| Colors | Grey surfaces with navy bars, and gold for the one main action on a screen. Four status colors: red for errors, amber for warnings, green for something done, blue for information. The finance pack keeps navy surfaces, and makes errors bronze, done violet and information steel blue. A light theme and a dark theme, each complete. The app follows the device's light or dark setting. | [spec 4.2](spec/spec.md#42-color-roles) |
| Fonts | Asap for text and figures, Asap Condensed for small, dense parts, and one font for each script Asap doesn't cover (see [Languages and their fonts](#languages-and-their-fonts)). | [spec 4.3](spec/spec.md#43-type), [spec 6](spec/spec.md#6-fonts) |
| Shape and spacing | One corner rounding for cards and buttons, tight spacing so more fits, and window widths for phone, tablet and desktop layouts. | [spec 4.4](spec/spec.md#44-shape-spacing-and-sizes) |
| Focus, hover and pressed | One focus ring for keyboard users, a hover layer for mouse users, a pressed layer for touch. | [spec 4.5](spec/spec.md#45-elevation-and-states) |
| Motion | How long things take to move and how they ease, in sets an industry can choose from (planned). | [spec 4.6](spec/spec.md#46-motion) |
| Icons | Line icons, from Lucide first, and from Material Symbols or Fluent only where Lucide has none. Each icon has one meaning. | [spec 5](spec/spec.md#5-icons), [spec 5.1](spec/spec.md#51-icon-framework) |
| Components | The building blocks: buttons, fields, checkboxes, rows, cards, dialogs, menus, the bottom bar and the side rail, charts. | [spec 7](spec/spec.md#7-components) |
| Endorsement mark | Where a product shows that it belongs to the group, and how: the mark's forms, sizes, clear space and color. The artwork comes from the group brand team, never from this system. | [spec 7.10](spec/spec.md#710-endorsement-slot) |

To see the components, open [catalog/component-catalog.html](catalog/component-catalog.html) in a web browser. It shows each component in both themes. It is drawn from the token files and the icons themselves, and a check keeps it level with them on every change; if it and the spec ever differ, the spec is right. Open it from a copy of this repository, so it finds the Asap fonts beside it.

## Layers: core, packs and brands

The system is built in layers, one inside the other. An app takes the core, its one industry pack and, later, its one brand. Three words come up on this page: a **token** is one named value in the files, such as a color or a size; a **color role** is a token named for what it is used for, such as `text` or `error`, never for the color it holds; a **palette** is the set of colors the roles draw from, which a pack or a brand can change without touching the roles.

```mermaid
flowchart TB
  subgraph CORE["Core: what every app takes"]
    subgraph PACK["Industry pack: one per industry, today finance"]
      BRAND["Brand: inside its pack (planned)"]
    end
  end
```

The tables below say everything the picture shows.

| Layer | What it holds | Where it is | Who decides |
| --- | --- | --- | --- |
| Core | What every app takes: the color roles, fonts, icons, sizes, components and rules on this page, the four status colors among them. | [tokens/](tokens/) (the three files at its top), [icons/](icons/), [fonts/](fonts/) | The council |
| Industry pack | What one industry needs and others don't, such as gain and loss figures for finance; its brand model; the core colors it changes and the ones it locks; where its products show the endorsement mark. An app takes only its own industry's pack. | `tokens/<pack>/` and `icons/<pack>/`; today [tokens/finance/](tokens/finance/) and [icons/finance/](icons/finance/) | Its pack owner, within what the council approves |
| Brand (planned) | One brand's own colors and choices, within what its pack's brand model allows. No brand exists yet. | Inside its pack (planned) | Its brand steward |

A pack's folder follows one pattern, so a second pack looks like the first:

| File | What it is for | In the finance pack |
| --- | --- | --- |
| `color.light.tokens.json`, `color.dark.tokens.json` | The pack's own colors, under its name (`finance.color.gain`), in each theme | Gain and loss, cash |
| `base.tokens.json` | The pack's own sizes | The donut's sizes, the ratio field |
| `pack.json` | Its brand model | Endorsed |
| `palette.tokens.json` | The core colors it changes for its industry, each as a whole ramp of 15 steps (optional) | Errors bronze, done violet, information steel blue, since green and red mean gain and loss there; its surfaces navy, where the core's are grey |
| `locks.json` | The core colors its brands may not change (branded-house and endorsed packs) | The four status colors |
| `endorsement.json` | Where its products show the endorsement mark, and in which forms (branded-house and endorsed packs) | The About screen: the words with the symbol, the words only, or the symbol only |
| `icons/<pack>/` | Its own icons, each with its meaning | Pie chart, briefcase, wallet |

Each pack names one brand model, which says how alike its brands look:

| | Branded house: one look | Endorsed: a visible family | House of brands: each stands alone |
| --- | --- | --- | --- |
| What a brand may choose | Its name, logo and one accent color; its typeface, corners and motion within what its pack allows | Its palette outside what is locked, for the core's roles and its pack's; its typeface, corners and motion within what its pack allows | All that, and its corners, motion, shadow, spacing, component styling, its icons' stroke width and line joins within the core's range, and its chart styling; its typeface from the core's set |
| What is locked | The core minimum and a long pack list | The core minimum and the pack's own extras (the finance pack has none yet) | Nothing visible |
| The endorsement mark | Shown in every place its pack names, the About screen always | Shown in every place its pack names, the About screen always | Never shown |
| Today | No pack | The finance pack | No pack |

**The core minimum** is the four status colors: `error`, `status-warning`, `status-success` and `status-info`. Every branded-house and endorsed pack locks them for its industry, after setting them as it needs; so finance errors stay bronze in every finance brand. In every model, component behaviour, accessibility, the rules and the checks are shared ([spec 4.1](spec/spec.md#41-files-and-format)).

**Who decides what:**

| Who | Decides |
| --- | --- |
| The council: one member per industry, who is its pack owner, and the core team's lead, who chairs it | Every core change, each industry's brand model, the core minimum and each pack's locked extras, where the endorsement mark appears, the enterprise's colors |
| The owner of this repository | Approves each stage of a change, merges it and makes the release's tag. Until the council first met, on 2026-12-25, approved for it, each recorded in [decisions.md](decisions.md) |
| The core team | Makes and checks every change; the only team that edits this repository |
| Pack owners | Propose their pack's brand model and locked extras; decide its values outside what is locked |
| Brand stewards | Approve their brand's values within its model, once the checks pass |
| The group brand team | Supplies the endorsement mark's artwork and phrases, and proposes the enterprise's colors; decides nothing inside the system |

**How the colors are built** (from v1.6.0): the token files hold three tiers. **Hues** are ramps of 15 steps, light to dark, such as `color.hue.navy-1` to `navy-15`; a step with no provisional mark is a chosen color (today's, or a value approved later), and a marked one is computed until the brand team proposes a value. **Slots**, such as `color.palette.primary-14`, each point to a hue; a pack re-points them in its `palette.tokens.json`, the finance pack first from v1.7.0. **Color roles**, such as `color.text`, point to slots, and are what designs and apps use; slots and hues are in no ready-made file. The finance pack's colors and sizes used to sit in the core, where they stay under their old names until v2.0.0, so an app that used them moves across first ([spec 4.1](spec/spec.md#41-files-and-format), [spec 4.2](spec/spec.md#42-color-roles)).

## Platforms

The system works the same on every platform; only the units differ ([spec 4.1](spec/spec.md#41-files-and-format)).

- **Android phones and tablets:** sizes are read as dp, and text sizes as sp, so text follows the reader's font size setting.
- **The web, on any screen:** sizes are CSS px; text sizes and line heights are rem (16 px is 1 rem), so text follows the browser's setting too.
- **Narrow and wide screens:** a phone held upright gets the bottom bar; a wider window gets the same tabs in a side rail, with content centred and capped in width. The breakpoints are the same on Android and the web ([spec 4.4](spec/spec.md#44-shape-spacing-and-sizes), [spec 7.7](spec/spec.md#77-navigation)).
- **Mouse and keyboard:** everything can be reached and used by keyboard, with a visible focus ring, and shows a light hover layer under the mouse ([spec 4.5](spec/spec.md#45-elevation-and-states)).

Another platform, such as an iPhone app or a desktop app that isn't a web page, needs its units added to the spec first: ask for a change (see [Asking for a change](#asking-for-a-change)).

## Using it on the web

Each release from v1.4.0 carries ready-made files for a web app, next to the fonts ([spec 4.7](spec/spec.md#47-outputs-and-versions), [spec 6](spec/spec.md#6-fonts)). Put the ones you use, and the font files they name, in one folder on your own site.

- **The values as CSS:** `corp-core.css`, and `corp-finance.css` for the finance pack. Every color, size and text setting is a CSS variable named `--corp-` plus the token's name (`--corp-color-page`, `--corp-finance-color-gain`), light and dark. A page follows the reader's light or dark setting; `data-corp-theme="light"` or `"dark"` on any element fixes the theme for it and everything inside. The font families come from the font sheets below, not from these files.
- **The values as JSON, for code:** `corp-core-light.json`, `corp-core-dark.json` and `corp-core-base.json`, and the finance pack's three. Each reads `{"tokens": {"color.page": {"value": "rgba(241, 243, 245, 1)"}, …}}`.
- **On the finance pack** (from v1.6.0): use `corp-core-finance.css` and `corp-core-finance-light.json`, `-dark.json` and `-base.json` in place of `corp-core.css` and its three, never beside them. They are the core's values as the finance pack sees them, under the same names: the surfaces, dividers and secondary text stay navy, and errors, done and information take the pack's colors; everything else equals the core's. An app that reads the core's own files instead gets grey surfaces and red errors. `corp-finance.css` and its files are used as before.
- **The fonts:** always link `corp-core-fonts-asap-latin.css`, and the sheet of each other script the app carries (`corp-core-fonts-asap-greek.css`, `-cyrillic`, `-japanese`, `-simplified-chinese`, `-tamil`). A font downloads only when a page shows a character in its range: its script's letters, or a joining mark it holds that no earlier font has.
- **Line heights for Japanese, Chinese and Tamil:** link `corp-core-type-japanese.css` (and the others) for the scripts the app carries.
- **Tag languages:** set `lang` on the page, and on any element whose language you know, user content too. Chinese needs `zh-Hans`, `zh-SG` or `zh-CN` to be drawn in Chinese forms rather than Japanese. Both that and the line heights follow the tag of the element that carries the text style, or a container around it: a tag on a span inside styled text changes neither.
- **Apply a text style's size and line height together**, for example `font: var(--corp-type-body-weight) var(--corp-type-body-size)/var(--corp-type-body-line-height) var(--corp-type-body-family)`.
- **The icons as SVG** (from v1.5.0): `corp-core-icon-<name>.svg`, and `corp-finance-icon-<name>.svg` for the finance pack, named by the icon's meaning (`corp-core-icon-date.svg`, `corp-core-icon-move-up.svg`), each exactly the icon's file, so it takes the text color (`currentColor`). Settings, ellipsis and plus are not among them: they are on their way to being each app's own, so until then take them from [icons/](icons/) of the version you use ([spec 5](spec/spec.md#5-icons)).
- **Known gaps** ([spec 2](spec/spec.md#2-concerns-and-conflicts-read-first), C11): condensed Tamil is drawn at normal width; untagged Japanese, Chinese or Tamil text gets Latin line heights; a Japanese name written with a variation selector may show that character in the computer's own font; Safari has not yet been tested (the browser proofs of v1.4.0, v1.5.0, v1.6.0, v1.7.0 and v1.8.0 ran in Chrome and Firefox only).

## Using it on Android

From v1.5.0, each release has a ready-made zip per layer: `corp-core-android.zip`, and `corp-finance-android.zip` for the finance pack ([spec 4.7](spec/spec.md#47-outputs-and-versions), [spec 5](spec/spec.md#5-icons)). Copy the zip's `res/` folder into the app's resources; `LICENSE-lucide.txt` sits beside it in the zip.

- **Names:** `corp_` plus the token's name with dots and hyphens as underscores: `R.color.corp_color_link`, `R.dimen.corp_space_touch`, `R.color.corp_finance_color_gain`. Icons are `R.drawable.corp_ic_<meaning>` (`corp_ic_date`), and the finance pack's `corp_finance_ic_<meaning>`.
- **On the finance pack** (from v1.6.0): copy `corp-core-finance-android.zip`'s `res/` in place of `corp-core-android.zip`'s, never beside it: it holds the same files and names, its colors as the finance pack sees them. `corp-finance-android.zip` is used as before.
- **Colors** switch with the system's dark setting (`values-night`). Read them with `colorResource()` in Compose, or `getColor(id, theme)`.
- **Sizes** are dp; read them with `dimensionResource()` or `getDimension()`.
- **Text:** each style has `…_size` and `…_line_height` in sp, and `…_weight` as an integer (`integerResource()`, `getInteger()`); apply a style's size and line height together. In Compose, read an sp size as `TextUnit` with `with(LocalDensity.current) { resources.getDimension(id).toSp() }`: `getDimension()` applies the font scale and `toSp()` takes it out again, so the scale is not applied twice ([spec 4.7](spec/spec.md#47-outputs-and-versions)).
- **The five plain numbers** (`icon.stroke`, the two opacities, `chart.donut-label-threshold` and the finance pack's gap) are floats: read them with `ResourcesCompat.getFloat()`, never `getDimension()` or `dimensionResource()`.
- **Not in the zip, read from the token files of the version you use:** each text style's font (four styles use Asap Condensed: `column-head`, `day-head`, `one-day`, `tab`; the rest Asap), until a later version brings Android fonts; and the card shadow, `shadow.card`, in the two theme files. The app ships the fonts itself: Asap from [fonts/](fonts/) and each script's font from the release. Tabular digits (every style but `day-head`) and the tab's 700 when selected are in the token files' descriptions only.
- **Japanese, Chinese and Tamil line heights** follow the app's language setting, not a single piece of text. Simplified Chinese applies from Android 7.0; Traditional Chinese gets none, as on the web; plain `zh` gets the Simplified ones on Android, unlike the web.
- **Icons:** the core's icons and the finance pack's three as vector drawables, tinted by the icon colors; chevron-left and chevron-right mirror in right-to-left. Settings, ellipsis and plus are not included: until they become each app's own, take them from [icons/](icons/) of the version you use and convert them yourself.
- Names on their way out are not in the zip: an app still on one moves to its new name first ([spec 4.7](spec/spec.md#47-outputs-and-versions)).

## Languages and their fonts

The system covers the 28 official languages of the EU, the United States, Canada, Singapore and Japan, in six scripts ([spec 3](spec/spec.md#3-system-rules), the languages' table). Each app chooses its own launch languages and carries only the fonts those languages need.

| Script | Languages | Font after Asap | Fonts list |
| --- | --- | --- | --- |
| Latin | English, French, German, Spanish, Malay and the other EU languages written in Latin letters | Asap alone | [fonts/fonts.json](fonts/fonts.json) |
| Greek | Greek | Fira Sans and Fira Sans Condensed | [fonts/scripts/greek](fonts/scripts/greek/fonts.json) |
| Cyrillic | Bulgarian | Fira Sans and Fira Sans Condensed | [fonts/scripts/cyrillic](fonts/scripts/cyrillic/fonts.json) |
| Japanese | Japanese | Glow Sans J, Normal and Condensed | [fonts/scripts/japanese](fonts/scripts/japanese/fonts.json) |
| Simplified Chinese | Mandarin (Singapore) | Glow Sans SC, Normal and Condensed | [fonts/scripts/simplified-chinese](fonts/scripts/simplified-chinese/fonts.json) |
| Tamil | Tamil (Singapore) | Noto Sans Tamil | [fonts/scripts/tamil](fonts/scripts/tamil/fonts.json) |

- **Asap always comes first**, so Latin letters, digits and currency signs look the same in every language.
- **Getting the fonts:** Asap's files are in [fonts/](fonts/), and from v1.4.0 also on each release. The other scripts' fonts are attached to each release on GitHub, not kept in the folders; each list names its files, and the release page of your version has them. They are large for Japanese and Chinese (about 9 MB a file). On the release, a name's brackets and comma become dots: `NotoSansTamil.wdth.wght.ttf`, `Asap.wdth.wght.ttf` and `Asap-Italic.wdth.wght.ttf`.
- **Each script has its own text settings** in [tokens/scripts/](tokens/scripts/): the font stacks and the line heights. Japanese and Chinese lines sit a little further apart, and Tamil further still, so their taller letters never touch ([spec 4.3](spec/spec.md#43-type)).
- **On the web**, serve the fonts from your own site, never from a font service, and only the scripts a page uses. You may cut a font down to the characters a page needs: none of today's fonts forbids that.
- **Japanese** sets short display text a little tighter and breaks lines by strict rules ([spec 4.3](spec/spec.md#43-type)).
- **Right to left:** no market needs it today, but every layout is written so it can mirror ([spec 3](spec/spec.md#3-system-rules), rule 16).

## Rules every app follows

The spec gives the full list ([spec 3](spec/spec.md#3-system-rules)). In short:

1. **Use the system's colors only.** Don't take colors from the device's wallpaper, and don't add your own.
2. **Never rely on color alone.** A sign, a word or an icon always goes with it, so people who can't tell colors apart still get the meaning.
3. **Errors are red, except in the finance pack, where they are bronze.** In an app that takes the finance pack, green and red mean gain and loss, nothing else, so a done heading is never green there either. Warnings, done and information show their status color on the icon only; their words stay in the text color.
4. **One main action per screen** gets the filled button. Every other action is a plain outline or text button.
5. **Text must be easy to read** in both themes. The system's color pairs are checked for this on every change.
6. **Everything people tap is big enough for a finger**, however small it looks.
7. **Text grows with the reader's font size setting.** Nothing gets cut off; the screen scrolls instead.
8. **Text is never cut short, in any language.** No "…": labels wrap to two lines, and the app shortens its own wording if needed.
9. **Use the system's fonts**, never the device's own, for every script.
10. **Dialogs and menus open inside the app's window**, over a shaded background.
11. **Anything that can't be used yet looks faded the same way everywhere**, and a short note says why.
12. **The accessibility standard is WCAG 2.2, level AA**, in both themes and on every platform. It is what an audit checks in every market we sell in.

## What each app decides for itself

The system doesn't decide these, so each app records its own choices:

- **The wording.** The system gives no text. Each app writes its own labels, messages and titles, in each of its languages.
- **Its languages and markets**, and so which script fonts it carries.
- **The bottom bar style:** text only, icons with text, or icons only ([spec 7.7](spec/spec.md#77-navigation)).
- **Extra icons** beyond the ones the components need, from the same icon sets.
- **Its charts' axes**, and how it formats numbers and dates with the platform's own language data.
- **The screens themselves.**

## Applying it to an app

1. **Pick a version.** Each release has a version number, such as v1.1.0. The app uses one version and keeps it until it chooses to move up (see [Versions](#versions)).
2. **Hand the developers the token files** in [tokens/](tokens/): every color, size and text setting as exact values ([spec 4.1](spec/spec.md#41-files-and-format)), plus the files in [tokens/scripts/](tokens/scripts/) for each script the app uses. The developers turn them into the app's theme. For the web, ready-made files are on each release from v1.4.0 (see [Using it on the web](#using-it-on-the-web)); for Android and the icons, from v1.5.0 (see [Using it on Android](#using-it-on-android)). If the app's build turns the token files into code, it must skip or handle tokens and groups it doesn't use: v1.6.0 adds `color.hue.*` and `color.palette.*` (see [Versions](#versions)).
3. **Include the fonts and icons, with their licences**: Asap, the script fonts for the app's languages, and the icons (see [Licences](#licences)).
4. **Build screens from the components** in [spec 7](spec/spec.md#7-components), and make the app's own choices listed above.
5. **Run the checks below** on each platform the app ships on.

## Checks each app runs

On each platform the app ships on, in both themes:

- **At the largest font size:** the large figure on a summary card and the narrow fields still fit, and nothing is cut off ([spec 9](spec/spec.md#9-open-design-points), point 5).
- **With long text:** in a pseudo-locale that makes every word longer (Android's en-XA; on the web a generated one), labels wrap rather than cut ([spec 3](spec/spec.md#3-system-rules), rule 15).
- **Mirrored:** once in right-to-left (Android's ar-XB; on the web `dir="rtl"`), the layout mirrors and nothing overlaps (rule 16).
- **By keyboard, on the web:** every control can be reached, its focus ring shows, and nothing hides behind a sticky bar.
- **The endorsement mark,** in a branded-house or endorsed app: it shows on the About screen in a form its pack lists, at least the sizes and clear space the spec gives ([spec 7.10](spec/spec.md#710-endorsement-slot)).
- **In each language the app ships,** with the real translations, before that language goes out.

## Where things are

| Folder or file | What's in it |
| --- | --- |
| [spec/spec.md](spec/spec.md) | The full description: every rule, color role, text style and component. |
| [tokens/](tokens/) | The exact values: hues, slots and the color roles that point to them. This is the source of truth: if anything else disagrees, these files win. |
| [tokens/scripts/](tokens/scripts/) | The text settings for each script: font stacks and line heights. |
| [fonts/](fonts/) | Asap's files and licence. |
| [fonts/scripts/](fonts/scripts/) | One folder per script: the list of its font files and their licence. The files themselves are on each release. |
| [tokens/finance/](tokens/finance/), [icons/finance/](icons/finance/) | The finance pack's colors, sizes and icons; its brand model (pack.json), the core colors it changes (palette.tokens.json) and locks (locks.json), and where it shows the endorsement mark (endorsement.json). |
| [icons/](icons/) | The icons, their licence, the list of icons, and each icon's meaning and checks. |
| [catalog/](catalog/) | The component drawing. |
| [decisions.md](decisions.md) | Why each choice was made, numbered D-01 onward. The spec cites these numbers. |
| [scripts/](scripts/) | The automatic checks run on every change (the token files and packs, the fonts, the icons, contrast, colors told apart by people with color blindness, names and the component drawing), and the generators that make the web and Android files (each pack's core copies among them) and the icons on each release, and the hue steps. |

## Versions

A new version is released only through this repository. The version number tells you what changed:

| Change | Example | What it means for an app moving up to it |
| --- | --- | --- |
| Last number (v1.1.**1**) | Wording in this page, the spec or the drawing | Nothing changes in the app. |
| Middle number (v1.**2**.0) | A color or size changed, or something new added, such as a script's fonts, or a new pack's brand model | The app's look may change. Check the screens. |
| First number (v**2**.0.0) | Something removed or renamed, or an industry's brand model changed | The developers have work to do before the app builds again. |

An app sees a change only when it moves up to the new version. Anything to be removed is first marked as on its way out for at least one middle-number release, so an app can move across before it goes. Each release has notes saying what changed and what an app must do. A release is published only after its files have been built again on a fresh machine and compared with it; once published, it cannot change, and a fault is fixed by the next release.

A middle-number release may add tokens and groups anywhere in the token files ([spec 4.7](spec/spec.md#47-outputs-and-versions)). An app whose build generates code from them must skip or handle those it doesn't use. If the app is on the finance pack, its build must also apply [tokens/finance/palette.tokens.json](tokens/finance/palette.tokens.json) to the core's colors, or the app gets the core's grey surfaces and red errors. ATS needs both, in its own change request, before it moves up to v1.6.0 or later. An app that takes the ready-made files has nothing to fix in its build, but changed colors still reach it: check its screens.

### Color names from v2.0.0

At v2.0.0, 33 color roles take the name of their family, renamed outright with no old name kept ([spec 4.2](spec/spec.md#42-color-roles)). The other 12 keep theirs: `text`, `text-secondary`, `data-1` to `data-7`, `icon-action`, `icon-chevron` and `icon-band`, and so do the finance pack's.

| Today | From v2.0.0 |
| --- | --- |
| `page` | `background-page` |
| `card` | `background-surface` |
| `float` | `background-elevated` |
| `band` | `background-band` |
| `summary` | `background-summary` |
| `bar` | `background-bar` |
| `scrim` | `background-overlay` |
| `main-action` | `fill-main-action` |
| `chip-on` | `fill-chip-on` |
| `check` | `fill-check` |
| `bar-pill` | `fill-bar-pill` |
| `on-band` | `text-on-band` |
| `on-summary` | `text-on-summary` |
| `on-summary-muted` | `text-on-summary-muted` |
| `on-main-action` | `text-on-main-action` |
| `on-chip-on` | `text-on-chip-on` |
| `on-check` | `text-on-check` |
| `bar-label` | `text-on-bar` |
| `bar-selected` | `text-on-bar-selected` |
| `slice-label` | `text-on-data` |
| `link` | `text-link` |
| `button-text` | `text-button` |
| `button-on-summary-text` | `text-button-on-summary` |
| `divider` | `border-divider` |
| `button-line` | `border-button` |
| `button-on-summary-line` | `border-button-on-summary` |
| `field-line` | `border-field` |
| `focus` | `border-focus` |
| `focus-inverse` | `border-focus-inverse` |
| `bar-line` | `border-bar-selected` |
| `error` | `status-error` |
| `press` | `interaction-pressed` |
| `hover` | `interaction-hover` |

## Licences

The fonts and icons are free to use, but their licence notices must ship with every app that uses them, for example on its About screen:

- Asap and Asap Condensed: SIL Open Font License 1.1 ([fonts/OFL-asap.txt](fonts/OFL-asap.txt)).
- Fira Sans and Fira Sans Condensed (Greek, Cyrillic): SIL Open Font License 1.1 ([fonts/scripts/greek/OFL.txt](fonts/scripts/greek/OFL.txt)).
- Glow Sans J and SC (Japanese, Simplified Chinese): SIL Open Font License 1.1 ([fonts/scripts/japanese/OFL.txt](fonts/scripts/japanese/OFL.txt)).
- Noto Sans Tamil: SIL Open Font License 1.1 ([fonts/scripts/tamil/OFL.txt](fonts/scripts/tamil/OFL.txt)).
- Lucide icons: ISC, plus MIT for the icons that came from Feather ([icons/LICENSE-lucide](icons/LICENSE-lucide)).

Each release from v1.4.0 also carries these licences next to the fonts: `OFL-asap.txt`, `OFL-fira-sans.txt`, `OFL-glow-sans.txt` and `OFL-noto-sans-tamil.txt`. From v1.5.0, it also carries Lucide's as `LICENSE-lucide.txt`, which is also in each Android zip.

An app ships the notices of the fonts it carries.

## Asking for a change

If the system doesn't cover something your app needs, such as a new component, an icon, a color or another platform, ask for a change rather than working around it in the app. Two ways:

- **Open an issue** on this repository on GitHub, saying what your app needs and why.
- **Or send a message to the owner** of the system.

The council and the roles named in [intent.md](intent/intent.md) decide (section 4, Who contributes). An accepted request is written up as a change request and goes through design, build and review before it reaches a release. Things still undecided are listed in [spec 9](spec/spec.md#9-open-design-points).
