# Development

## Building

`./gradlew build`. Mob Rewind builds against Behavioral from the Angelic Maven. To build against an unreleased
Behavioral, run `VERSION=0.1.0 ./gradlew build` in its checkout and pass `-PbehavioralJar=<path to its -dev jar>`, or
put `behavioralJar=<path>` in a gitignored `local.properties`.

## Game tests

Behavioral's game tests for Mob Rewind's mobs live in `src/gametest`, outside the mod's jar.

* `./gradlew runServer -PgameTests=mobrewind` runs all of them headless in a fresh flat world; a comma-separated list
  of prefixes runs fewer, such as `-PgameTests=mobrewindtiger,mobrewindseal`.
* `-PgameTestPort=N` picks another port when another mod's tests hold the default one.
* Leave the filter set: an empty one also runs Behavioral's own tests, which need its test entities.

## Add-ons

`industries.angelic.mobrewind.api` holds stable extension points for add-ons, among them `BoatRegistry` (boats
mobs treat as boats), `MultipartRegistry` (multipart bodies whose hitboxes reach past their parent's box) and
registries of foods, prey and habitats per mob.

The boat and multipart APIs forward to Behavioral. New integrations can register directly with
[Behavioral](https://github.com/AngelicIndustries/Behavioral/blob/main/wiki/Porting.md#sharing-mob-mechanics).
Mob Rewind registers its entity package for movement-driven gait and uses Behavioral's spawn eggs.
If a potion ID conflicts, check the log for the affected keys and available IDs before editing
`config/mobrewind/mobrewind.cfg`. Set matching IDs on the server and clients.
