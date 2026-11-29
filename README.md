<h1>Duels</h1> 

[![](https://jitpack.io/v/Realizedd/Duels.svg)](https://jitpack.io/#Realizedd/Duels)

A duel plugin for spigot. <a href="https://www.spigotmc.org/resources/duels.20171/">Spigot Project Page</a>

> **Private fork for the favelayaw server** (Paper 1.20.4, Java 21), based on Duels by
> [Realized](https://github.com/Realizedd/Duels), branch `party`, licensed under GPL-3.0 (see `LICENSE.md`).
> Not for redistribution. Build with JDK 21: `./gradlew clean build` → `out/Duels-<version>.jar`.

---

### Party permissions (fork)

| Permission | Default | Grants |
|---|---|---|
| `duels.party.create` | op | Create a party and invite players (`/party <player>`). **Premium.** |
| `duels.party.join` | everyone | Accept invites; `leave`, `list`, `kick`, `transfer`, `disband`, `friendlyfire` (owner-only actions still check ownership). |
| `duels.party.toggle` | everyone | `/party toggle` (stop receiving invites). |
| `duels.party.list.others` | op | `/party list <player>`. |
| `duels.party.host` | op | Host party duels of any size (2v2, 3v3, 4v4, uneven, up to `party.max-size`). Includes `duels.party.create`. **The premium.** |
| `duels.party` | op | Legacy umbrella: `create` + `join` + `toggle`. Do **not** give it to the default group, or everyone gets `create`. |

The host is the player who sent the duel request, and they must still be the party owner when the match starts.
A match where both teams have 1 player is a normal 1v1 and needs no host permission.
Invited players only need `duels.party.join`.

A duel is a party duel only when **both** players are in a party. If only one of them is, `/duel` is a normal 1v1.
Arrows (not tridents) ignore party friendly fire, so players can shoot their teammates and themselves.

---

* **[Wiki](https://github.com/Realizedd/Duels/wiki)**
* **[Commands](https://github.com/Realizedd/Duels/wiki/commands)**
* **[Permissions](https://github.com/Realizedd/Duels/wiki/permissions)**
* **[Placeholders](https://github.com/Realizedd/Duels/wiki/placeholders)**
* **[Extensions](https://github.com/Realizedd/Duels/wiki/extensions)**
* **[config.yml](https://github.com/Realizedd/Duels/blob/master/duels-plugin/src/main/resources/config.yml)**
* **[lang.yml](https://github.com/Realizedd/Duels/blob/master/duels-plugin/src/main/resources/lang.yml)**
* **[Support Discord](https://discord.gg/RNy45sg)**


### Getting the dependency

#### Repository
Gradle:
```groovy
maven {
    name 'jitpack-repo'
    url 'https://jitpack.io'
}
```

Maven:
```xml
<repository>
  <id>jitpack-repo</id>
  <url>https://jitpack.io</url>
</repository>
```

#### Dependency
Gradle:
```groovy
compile group: 'com.github.Realizedd.Duels', name: 'duels-api', version: '3.5.1'
```  

Maven:
```xml
<dependency>
    <groupId>com.github.Realizedd.Duels</groupId>
    <artifactId>duels-api</artifactId>
    <version>3.5.1</version>
    <scope>provided</scope>
</dependency>
```

### plugin.yml
Add Duels as a soft-depend to ensure Duels is fully loaded before your plugin.
```yaml
soft-depend: [Duels]
```

### Getting the API instance

```java
@Override
public void onEnable() {
  Duels api = (Duels) Bukkit.getServer().getPluginManager().getPlugin("Duels");
}
```