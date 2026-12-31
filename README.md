# MixDogsPlus

Client-side Minecraft mod that gives wolves 10 dog breeds, each with its own look, gait and idle animations.

![Beagle, Husky, Corgi, Retriever, Dalmatian and Shiba tilting their heads](docs/banner.png)

## Features

- Dogs react to food, celebrate taming and doze off when left sitting.
- Each wolf keeps its breed after taming. Players with the mod see the same breed.
- Use a name tag like `Corgi Max` or `Хаски Снежок` to choose a breed.

## Installation

1. Install Fabric, Forge or NeoForge. Fabric also requires Fabric API.
2. Put the matching MixDogsPlus JAR in your client's `mods` folder. No server installation is needed.

## Supported versions

Minecraft 1.20.1, 1.21.1-1.21.11 and 26.1-26.4.1. Forge skips 1.21.2. For NeoForge 1.20.1, use the Forge JAR.

## Building

Run Gradle with JDK 25 and have JDKs 17 and 21 available. The packaging script collects the release JARs in `dist/`.

```bash
./gradlew buildAll
./gradlew -p forge buildAll
./gradlew -p neoforge buildAll
python tools/package.py
```
