# sourced: sets JDK and CP for compiling against the staging server and Prism client libs
lib=/home/billy/.local/share/PrismLauncher/libraries; server=/home/billy/Projects/wildlands-server/server
JDK=/home/billy/.local/share/PrismLauncher/java/java-runtime-delta/bin
CP=$( (ls $lib/net/neoforged/neoforge/*/neoforge-*-client.jar $lib/net/neoforged/neoforge/*/neoforge-*-universal.jar; find $lib/net/minecraft/client -name '*-srg.jar'; find $server/libraries -name '*.jar' ! -name 'server-*'; ls $server/mods/Cobblemon-neoforge-*.jar $server/mods/Jade-*.jar $server/mods/jei-*.jar $server/mods/kotlinforforge-*.jar $server/mods/architectury-*.jar) | tr '\n' ':')
CP="$CP$(ls /home/billy/Projects/wildlands-server-tools/cobblemon-farmers-neoforge/build/kt/*.jar | tr "\n" ":")"
