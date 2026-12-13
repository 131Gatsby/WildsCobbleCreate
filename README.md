

## Updates are automatic

With the installer or the Prism zip, every launch from Prism (shortcut or Play button) checks for a new pack version before the game starts. With no internet, the game starts with the mods already installed. Installs made before this change: run the installer once more. The .mrpack file does not update itself.

## Default settings

A changed default (keybind or setting) reaches every player who had not changed that setting. Edit `pack/options.txt` or a file under `pack/config/`, run `python3 tools/defaults.py`, then commit and push. The mod that does this is in `tools/wildsdefaults-mod/`.

## Linux and Mac

In Prism Launcher choose Add Instance, then Import, and paste:

`https://github.com/131Gatsby/WildsCobbleCreate/raw/main/WildsCobbleCreate-Prism.zip`

## Windows installer

Download [WildLands-Installer.exe](https://github.com/131Gatsby/WildsCobbleCreate/releases/download/installer/WildLands-Installer.exe) and double-click it. No admin rights are needed.

The program is not code-signed, so Windows may warn you. If Edge holds the download back, open the "..." next to it, choose "Keep", then the arrow beside "Delete" and "Keep anyway". If "Windows protected your PC" appears, click "More info", then "Run anyway".

The older [Install-WildsCobbleCreate.bat](https://raw.githubusercontent.com/131Gatsby/WildsCobbleCreate/main/install/Install-WildsCobbleCreate.bat) (right-click, "Save link as") does the same thing. To rebuild the .exe after changing the installer script, run `install\build-exe.bat` on Windows.

If Windows refuses to run it, install [Prism Launcher](https://prismlauncher.org/download/) yourself, choose Add Instance, then Import, and paste `https://github.com/131Gatsby/WildsCobbleCreate/raw/main/WildsCobbleCreate-Prism.zip`.
