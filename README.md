# SCape (Fabric, Minecraft 26.2) - client-side only

Only YOU see your cape. Nothing is sent to servers.

## Install
1. Build (push to GitHub, Actions builds it) or `gradle build` with JDK 25. Use build/libs/localcapes-1.0.0.jar (not -sources).
2. Put the jar in .minecraft/mods together with Fabric API.

## Use (everything from the cape button)
On the title screen click the red cape button right of "Minecraft Realms".
- Preview: back view of the cape + both elytra wings.
- < and >  : switch between your capes (applies instantly).
- ADD      : drag & drop a .png cape file onto the window (any supported format, converted automatically).
- Remove   : deletes the selected cape (click twice to confirm).
- No cape  : back to your normal cape.
- Open folder: opens .minecraft/config/localcapes/ (you can also copy files there by hand).
Your choice is remembered. "Cape" must be on in Skin Customization.

## Commands (also work in a world)
/scape list | use <name> | off | reload | folder

## Supported formats
| Source | Size | Notes |
|---|---|---|
| Minecraft / OptiFine | 64x32 (or 128x64, 256x128 ...) | used as is |
| SkinMC.net | 64x32 | used as is (its elytra is kept) |
| LabyMod / laby.net | 22x17 (or 44x34, 352x272 ...) | cape only -> elytra generated automatically |
| Legacy cape+elytra | 46x22 and multiples | padded to 64x32 |
Anything else is rejected with a message.
