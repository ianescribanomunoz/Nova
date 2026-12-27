# Nova Client (Fabric, Minecraft 1.21.11)

For singleplayer, your own server, or servers that allow hacked clients.
This source has not been compiled or tested yet.

## Build with GitHub (nothing to install)
1. Make a new GitHub repository.
2. Upload everything in this folder, including the hidden `.github` folder.
   If the upload skips it, use "Add file > Create new file", name it
   `.github/workflows/build.yml` and paste the contents in.
3. Open the Actions tab, wait for "build", then download `nova-client`.

## Build on your PC
Install JDK 21 and Gradle 9.2 or newer, then run `gradle build` here.
The jar appears in `build/libs`.

## Install
Install Fabric Loader for 1.21.11, then put the jar and Fabric API in `mods`.

## Controls
Right Shift opens the menu. Left click toggles, right click shows settings,
middle click binds a key (Esc or Delete unbinds).
Type to search, drag panel titles, right click a title to collapse it, scroll to move.
Colors > Theme: 0 rainbow, 1 ocean, 2 sunset, 3 toxic, 4 candy.
