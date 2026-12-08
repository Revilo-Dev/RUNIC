# runic enhanced workspace guide

## workspace overview

runic enhanced is a minecraft neoforge mod built with java and gradle

the project targets minecraft 1 21 1 and java 21

the main mod package is `net.revilodev.runic`

the project adds runes enhancements synergies relics etching crafting systems custom screens particles networking commands loot behavior and compatibility with other mods

## important directories

- `src/main/java/net/revilodev/runic` contains the mod source code
- `src/main/resources` contains runtime assets data recipes tags loot resources and mod metadata
- `src/generated/resources` contains generated resources and should normally be changed through data generation rather than by hand
- `docs` contains project documentation
- `build` and `.gradle` contain generated gradle output
- `runs` and `logs` contain local runtime output
- `build.gradle` defines the gradle build and neoforge configuration
- `gradle.properties` contains project and dependency versions

## source organization

keep code in the existing package that matches its responsibility

- `runes` contains rune effects slots and enhancement behavior
- `synergy` contains interactions between rune effects
- `relic` contains relic definitions effects and drops
- `mythic` contains mythic rune definitions and effects
- `recipe` contains custom recipe inputs serializers and types
- `screen` contains menus screens and custom interface components
- `network` contains payloads and client server synchronization
- `datagen` contains generated resource providers
- `mixin` contains targeted vanilla integration points
- `compat` contains integrations with other mods
- `registry` contains registered data components and related registry code

prefer the existing registry and reload listener patterns before introducing new infrastructure

keep client only behavior in client packages or client guarded entry points

keep server authoritative behavior on the server and synchronize only the data the client needs

## build and validation

use the gradle wrapper when it is available

common commands are `gradlew build`, `gradlew test`, `gradlew runClient`, `gradlew runServer`, and `gradlew runData`

run focused validation first then use a broader build when the change affects shared systems or generated resources

do not commit generated runtime output from `build`, `runs`, or `logs`

do not hand edit generated resources unless the change is intentionally an input or generated output update

## implementation guidance

make the smallest change that solves the problem and preserve existing behavior outside the requested scope

reuse existing helpers registries data formats tooltip behavior and rendering conventions instead of duplicating them

be careful with minecraft side separation registration order resource reloads networking and persistent data

validate null empty and malformed datapack input at the boundary where it enters the system

avoid unrelated refactors and do not add dependencies without a clear need

## interface conventions

always reuse the circular rune slot glyphs from `GearTooltips` named `SLOT_FILLED` and `SLOT_EMPTY` wherever rune slots appear

do not substitute squares or invent another rune slot icon

reuse tooltip enhancement icons rarity colours descriptions and animated synergy names in other interfaces

## commenting convention

comments are useful but comment spam is not

add comments only where important code needs a small effective human like explanation

comments should explain why a non obvious choice exists rather than restate what the code already says

use only single line comments

use `//` only for code comments

write comments in lowercase

do not use punctuation in comments

do not use emojis in comments

keep each comment to one concise line

do not add comments to every method or obvious statement

when a comment becomes long or needs several lines improve the code structure or documentation instead

examples of the preferred style are `// keep this on the server` and `// preserve the original order for stable tooltips`

avoid block comments javadoc comments todo spam and decorative comments unless a specific tool requires them

## change hygiene

inspect nearby code before editing and follow its established style

keep generated files and source files distinct

review the final diff for accidental formatting generated output secrets and unrelated changes

do not commit or create branches unless explicitly requested
