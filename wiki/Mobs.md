# Mobs

Every mob from Alex's Mobs, with its behaviour, taming, breeding, riding, drops and spawning. Each one's spawning can
be turned off in `config/mobrewind/mobrewind.cfg`.

* Alligator Snapping Turtle
* Anaconda
* Anteater
* Bald Eagle
* Banana Slug
* Bison
* Blobfish
* Blue Jay
* Bone Serpent
* Bunfungus
* Cachalot Whale
* Caiman
* Capuchin Monkey
* Catfish
* Cave Centipede
* Cockroach
* Comb Jelly
* Cosmaw
* Cosmic Cod
* Crimson Mosquito
* Crocodile
* Crow
* Devils Hole Pupfish
* Dropbear
* Elephant
* Emu
* Endergrade
* Enderiophage
* Farseer
* Flutter
* Fly
* Flying Fish
* Frilled Shark
* Froststalker
* Gazelle
* Gelada Monkey
* Giant Squid
* Gorilla
* Grizzly Bear
* Guster
* Hammerhead Shark
* Hummingbird
* Jerboa
* Kangaroo
* Komodo Dragon
* Laviathan
* Leafcutter Ant
* Lobster
* Maned Wolf
* Mantis Shrimp
* Mimic Octopus
* Mimicube
* Moose
* Mudskipper
* Mungus
* Murmur
* Orca
* Platypus
* Potoo
* Raccoon
* Rain Frog
* Rattlesnake
* Rhinoceros
* Roadrunner
* Rocky Roller
* Sea Bear
* Seagull
* Seal
* Shoebill
* Skelewag
* Skreecher
* Skunk
* Snow Leopard
* Soul Vulture
* Spectre
* Straddler
* Stradpole
* Sugar Glider
* Sunbird
* Tarantula Hawk
* Tasmanian Devil
* Terrapin
* Tiger
* Toucan
* Triops
* Tusklin
* Underminer
* Void Worm
* Warped Mosco
* Warped Toad

## Natural spawning

Shore animals use the world's horizon for sea level (63 when the provider has no positive horizon).
Hammerhead Sharks and Orcas use the top 17 blocks of the local water column. Blobfish need deep water.
Cave mobs use the ground above their feet. Trees and islands separated by 16 blocks of open air do
not count as a cave roof. Flutters need dark, covered moss. They accept Et Futurum Requiem moss blocks,
mossy cobblestone and mossy stone bricks. Set `flutterMossyStone=false` for moss blocks only.

These settings in the `mobs` section replace the old Y limits. Old keys are ignored. For a custom
ceiling on terrain with a surface at 63, subtract the old Y from 63 to get the new depth in blocks.

| Old key | New key | Default | Measured from |
| --- | --- | ---: | --- |
| `blobfishSpawnHeight` | `blobfishMinimumDepth` | 29 | Water surface, counting the occupied water block |
| `caveCentipedeSpawnHeight` | `caveCentipedeMinimumDepth` | 48 | Local ground surface |
| `murmurSpawnHeight` | `murmurMinimumDepth` | 51 | Local ground surface |

Cave Centipedes can now spawn in deep caves above bedrock. Their old Y 0 limit usually prevented
all natural spawns. Rocky Rollers need 14 blocks of depth and Skreechers need 44.

Built-in spawn lists still select the biomes for Bald Eagles, Cachalot Whales, Enderiophages and
Mudskippers.
Pack spawners such as Just Another Spawner can choose other biomes. Light, water, ground and room
checks still apply. Mungus accepts mushroom biomes and Fungal Fen. With Biomic installed, habitat
and variant checks use the biome at the mob's height.
