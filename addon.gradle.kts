// Asset-only input. Never extend a compile/runtime/publication configuration with this one:
// the modern original must not be loaded by Forge 1.7.10 or bundled with Mob Rewind.
val thirdPartyAssetInputs by configurations.creating {
    isCanBeConsumed = false
    isCanBeResolved = true
    isTransitive = false
}

dependencies {
    // Modrinth labels all three MC variants 1.0.0; pin the unique Forge 1.20.1 version ID.
    add(thirdPartyAssetInputs.name, "maven.modrinth:thalasophobia:diQ6f0tp")
}

tasks.withType<JavaExec>().all {
    if (name.startsWith("runClient") || name.startsWith("runServer")) {
        val assetDirectory = workingDir.resolve("third-party/mods")
        val stageAssets = tasks.register<Copy>("stage${name.replaceFirstChar { it.uppercaseChar() }}ThirdPartyAssets") {
            group = "development"
            description = "Stages the original Thalassophobia jar as data for ${this@all.name}"
            from(thirdPartyAssetInputs)
            into(assetDirectory)
        }
        dependsOn(stageAssets)
    }
    if (name.startsWith("runServer")) {
        doFirst("stripClientOnlyRuntimeMods") {
            classpath = classpath.filter { file ->
                !file.name.contains("angelica", ignoreCase = true)
            }
        }
    }
}
