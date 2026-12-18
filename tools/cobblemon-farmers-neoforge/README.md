# Cobblemon Farmers (NeoForge 1.21.1 port)

Port of Cobblemon Farmers 2.5.0 by Chakyl (https://modrinth.com/mod/cobblemon-farmers, MIT licence, see LICENSE) from Forge 1.20.1 to NeoForge 1.21.1, for the WildLands pack.

Differences from the original: the EMI integration is replaced by a JEI button; the gardening station's grass and water actions are off (they need the 1.20.1-only Sturdy Farmland Growth Edition); 13 Create steel recipes that used the wrong recipe type were fixed. Worlds from 1.20.1 do not carry over.

Built with plain javac (`build.sh`, paths in `cp.sh` are for the maintainer's PC). The jar has to be in the server's `mods/` folder too; players get it with the pack from the GitHub release `cobblemon-farmers-2.5.0-nf1`.
