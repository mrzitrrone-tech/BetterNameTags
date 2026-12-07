<div>

<h1 align="center">🏷️ Display Name Tags</h1>

</div>

Replace your players' boring old name tags with customizable ones based on 
text displays! (Thanks to [EntityLib](https://github.com/Tofaa2/EntityLib)!)


<p align="center">
    <img width="650px" src=nametags.gif />
</p>


## Requirements

- Minecraft **26.3** (the latest release) — the plugin is built against the
  newest Paper API (`26.3.build.273-stable`) and declares `api-version: '26.3'`,
  so it also loads on newer versions once they are out
- **Paper** or **Folia** (Folia is fully supported, `folia-supported: true`)
- Java **25** or newer
- [PacketEvents](https://modrinth.com/plugin/packetevents) **2.14.0** or newer
  (the first release with Minecraft 26.3 support)
- Optional: [Simple Voice Chat](https://modrinth.com/plugin/simple-voice-chat)
  for the voice status icon line, [PlaceholderAPI](https://www.spigotmc.org/resources/placeholderapi.6245/)
  for placeholders

## Configuration

Currently, you can customize default name tags and create grouped name tags
that are applied per permission, so different players can have different
name tags.

Install the plugin and access the `plugins/NameTags/config.yml` for more information.

### Permission based groups

Every entry under `groups` in `config.yml` can define its own permission node:

```yaml
groups:
  vip:
    # Optional — the permission that unlocks this group.
    # Defaults to "nametags.groups.<name>" when omitted,
    # so you can e.g. reuse an existing permission like "group.vip".
    permission: group.vip
    # Optional — if a player has several groups, all of them are applied
    # from the lowest to the highest priority. Higher priority wins for
    # settings both groups define. Defaults to 0.
    priority: 10
    background: red
    text:
      - "<gold>VIP</gold> <white>%player_name%</white>"
```

Grant the permission to a player (for example with LuckPerms:
`/lp user <name> permission set group.vip true`) and they will receive that
group's name tag on top of the defaults. Players without any group permission
keep the default name tag.

### Personal editor (`/nametag`)

Players can open their own editor GUI with **`/nametag`** (permission
`nametags.command.edit`, enabled by default):

- **Vanilla-Nametag** — swap the custom display tag for the plain Minecraft name tag
- **Hintergrund** — no background / black / red / green / blue / gold / gray / aqua
- **Textschatten** — turn the text shadow on or off
- **Textgröße** — scale the tag (0.75x – 2.0x)
- **Text-Deckkraft** — text opacity (255 – 50)
- **Alles zurücksetzen** — back to the server defaults

The selection is stored per player in `plugins/NameTags/players.yml` and
applied on top of the config defaults and permission groups.
`/nametag reset` clears it from the command line. Server owners can disable
the whole feature with `editor.enabled: false` in `config.yml`.

### Simple Voice Chat icons

If [Simple Voice Chat](https://modrinth.com/plugin/simple-voice-chat) is
installed, NameTags shows the player's voice status as an extra line behind
the name tag:

| State | Default icon |
|-------|--------------|
| talking | 🔊 |
| whispering | 🔉 |
| quiet (connected) | 🔈 |
| disabled / muted | ❌ |
| client mod missing | 🛠️ |

Everything lives in the `voicechat` section of `config.yml` — set a state to
`""` to hide it, use your own resource pack glyphs, or turn the whole feature
off with `voicechat.enabled: false`. Without the Simple Voice Chat plugin no
line is added at all.

The status is also exposed to PlaceholderAPI as `%vcicon_%` (also
`%vcicon_icon%` / `%vcicon_status%`), so you can place it manually in a
custom `text` line. The integration is based on
[VoiceChatPlaceholders](https://github.com/TomBock/VoiceChatPlaceholders)
by Tommm (MIT) — thanks! Icon updates follow `defaults.refresh-every`
(500 ms by default).

## Building

The plugin is built with **Maven**. You need JDK 25 or newer.

```bash
mvn clean package
```

The finished jar is placed in `target/` (e.g. `target/NameTags-1.5.6.jar`).

### Troubleshooting: `Fehler: Releaseversion 25 nicht unterstuetzt`

Maven is running on a JDK older than 25. The Minecraft 26.3 / Paper API is
compiled for Java 25, so **no build configuration can work around this** —
you need a JDK 25 on the machine:

1. Install JDK 25, e.g. `brew install --cask temurin@25`
   (SDKMAN users: `sdk install java 25-tem`, or run `sdk env` in the project
   root — this repo ships a `.sdkmanrc`).
2. IntelliJ: **File → Project Structure → Project → SDK** → add/select JDK 25.
3. IntelliJ: **Settings → Build, Execution, Deployment → Build Tools →
   Maven → JRE** → JDK 25 (or *Project SDK*).
4. Reload the Maven project and rebuild. `mvn -v` must report JVM 25.

No local JDK 25 at hand? Every push to `main` builds the jar in GitHub
Actions — download it from the **Actions** tab of the repository (artifact
of the latest successful run).

The build also runs on every pull request, so a green check means the jar
compiles.

## API

Designed primarily for developers, the NameTags api gives you lightweight yet
powerful control over how the plugin operates.

You can override default behaviours using the `setDefaultProvider` method, and
the [NameTagEntityCreateEvent](./src/main/java/com/mattmx/nametags/event/NameTagEntityCreateEvent.java)
to hook into a tag's creation. You can add your own features using the 
[Trait](./src/main/java/com/mattmx/nametags/entity/trait/Trait.java) api.

```java

public void onEnable() {
    NameTags nameTags = NameTags.getInstance();
    
    // Override the default "base" settings of a tag.
    nameTags.getEntityManager()
        .setDefaultProvider((entity, meta) -> {
            meta.setText(Component.text(entity.getName()));
            /* ... */
        });
}

```

Here is an example where we can add an Item Display above the player's name tag
by using the `Trait` system.

```java

class MyCustomTrait extends Trait {
    // TODO create example by putting an ItemStack above a name tag.
    
    @Override
    public void onDisable() {
        // Clean up stuff
    }
}

class MyCustomListener implements Listener {
    
    @EventHandler
    public void onTagCreate(@NotNull NameTagEntityCreateEvent event) {
        if (!event.getBukkitEntity().getName().equals("MattMX")) return;
        
        event.getTraits().getOrAddTrait(MyCustomTrait.class, MyCustomTrait::new);
    }
    
}

```

<details>
    <summary>Kotlin example</summary>

Here is a brief example of Kotlin usage, and shows that you can use the nametags on entities other than just Players!

In this example, a dropped item will display a timer of 4 seconds before it is removed from the world, with a timer above it!

```kt
@EventHandler
fun onItemSpawn(event: ItemSpawnEvent) = event.apply {
    entity.isPersistent = false

    // Armour and tools should take longer to despawn
    val ticksTillRemove = 80 // 4 seconds

    val nameTagEntity = NameTags.getInstance()
        .entityManager
        .getOrCreateNameTagEntity(entity)

    nameTagEntity.modify { meta ->
        meta.isShadow = true
        meta.viewRange = 90f
        meta.backgroundColor = NameTags.TRANSPARENT
        meta.translation = Vector3f(0f, 0.45f, 0f)
        meta.billboardConstraints = AbstractDisplayMeta.BillboardConstraints.VERTICAL
        meta.textOpacity = (-180).toByte()
    }

    var counter = ticksTillRemove / 20L
    val update = runAsyncRepeat(20) {
        counter--
        nameTagEntity.modify { meta ->
            meta.text = Component.text(counter.toString()).color(NamedTextColor.RED)
        }
    }

    runSyncLater(ticksTillRemove) {
        update?.cancel()

        NameTags.getInstance()
            .entityManager
            .removeEntity(entity)
            ?.destroy()

        if (entity.isValid) {
            entity.remove()
        }
    }
}
```
    
</details>

## Roadmap

- `/feat/customization`
    Extension plugin to give players ability to customize their own
    name tags by using a command and customizable GUI interface.
