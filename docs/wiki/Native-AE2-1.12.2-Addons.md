# Replacing 1.12.2 AE2 addons on 1.21.1

Legacy addons that use AE2 internals can load their main class and still fail during item registration. In particular, Better P2P 1.12.2 registers its card through a subscriber that uses the removed `appeng.core.CreativeTab`. Check the item's registration and use it against a native grid. Record the original jar and its replacement together when preparing a pack.

## Crafting CPU storage

Extra CPUs 1.2.1 constructs its blocks with the legacy AE2 `FeatureFactory`. The original block entity's `getStorageBytes()` distinguishes the following four items, all at metadata zero. The same byte counts were read from the registered native crafting block types on a running server. The 256k size is part of AE2 19.2.20. Larger sizes come from MEGA Cells 4.11.0. [MEGA Cells release](https://modrinth.com/mod/mega/version/RPG4EriK)

| Extra CPUs item | Native crafting storage | Bytes |
|---|---|---:|
| `extracpus:crafting_storage_256k` | `ae2:256k_crafting_storage` | 262144 |
| `extracpus:crafting_storage_1024k` | `megacells:1m_crafting_storage` | 1048576 |
| `extracpus:crafting_storage_4096k` | `megacells:4m_crafting_storage` | 4194304 |
| `extracpus:crafting_storage_16384k` | `megacells:16m_crafting_storage` | 16777216 |

## Network tools

AE2 Network Analyzer replaces `aenetvistool:net_visualizer` with `ae2netanalyser:network_analyser`. Its modes show network nodes, channels and P2P links. Version 2.1.5 and its Glodium dependency were tested against two connected, unpowered native energy cells. The analyzer read both nodes, flagged both as missing power and returned the link between them. Saved display preferences on an old tool need separate conversion. The overlay still needs a client check. [Original visualizer](https://www.curseforge.com/minecraft/mc-mods/ae2-network-visualiser) · [AE2 Network Analyzer](https://www.curseforge.com/minecraft/mc-mods/ae2-network-analyser/files/7622554) · [Glodium](https://modrinth.com/mod/glodium/version/pfbmdJ3b)

Better P2P 1.5.2 supplies the original `betterp2p:advanced_memory_card` ID. It requires Kotlin for Forge 5 and AE2 19.2.7 or newer. In the 1.12.2 extended-life build, a new card initializes `selectedIndex` to -1. A quest requesting a card with just this data can use a default native stack. A configured old card needs migration of its tunnel selection. [Better P2P release](https://modrinth.com/mod/betterp2p/version/NdUFCPLe)

## Annihilation planes

PlaneFix replaces the implementation inside the 1.12.2 AE2 part enum. It corrects the identity plane's harvesting tool and elevates the shared fake player to an operator to work around vanilla spawn protection. Native AE2 19.2.20 obtains its mining enchantments from the part and uses an owner-specific fake player. In a server test its pickup strategy mined coal ore, returning coal normally and a coal ore block with Silk Touch I. Both harvests ran with an empty operator list and spawn protection disabled. Deployments that protect spawn should check their intended owner permissions. [PlaneFix author’s description](https://www.curseforge.com/minecraft/mc-mods/planefix)

| Original creative stack | Native stack |
|---|---|
| `appliedenergistics2:part` metadata 300, ME Annihilation Plane | `ae2:annihilation_plane` |
| `appliedenergistics2:part` metadata 301, ME Identity Annihilation Plane | `ae2:annihilation_plane[minecraft:enchantments={levels:{"minecraft:silk_touch":1}}]` |

The same registry ID represents both variants. A script or quest converter that emits IDs alone must keep the second row pending until it can emit the enchantment component.
