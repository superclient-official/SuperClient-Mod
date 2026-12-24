# SuperClient
One of the best Minecraft cheat client on the market.

## Chat commands

SuperClient handles its commands locally in chat: `/superclient <command> [args...]` (or the short form `/sc <command>`). Commands are never sent to the server.

- `/superclient help` — list every registered command (built-in and add-on).
- `/superclient help <command>` — show one command's usage, description and aliases.
- `/superclient link <code>` — link the Minecraft account you are playing on to your Discord account using a one-time code from the dashboard at https://www.superclient.org/dashboard.

Arguments are separated by spaces; wrap text in double quotes to keep it as one argument. `\"` and `\\` escape a quote or backslash inside quotes.

## Add-on API

Other Fabric mods can hook into SuperClient through the `superclient` entrypoint:

```json
"entrypoints": {
  "superclient": [
    "com.example.myaddon.MySuperClientAddon"
  ]
}
```

```java
public final class MySuperClientAddon implements SuperClientEntrypoint {
    @Override
    public void onInitializeSuperClient(SuperClientAPI api) {
        api.registerCategory("myaddon", "My Addon", "*");
        api.registerModule(new MyModule());
        api.openWindow("socials");

        // /superclient hello [name] and /superclient hi [name]
        api.registerCommand(SuperClientCommand.builder("hello")
                .description("Say hello")
                .usage("/superclient hello [name]")
                .alias("hi")
                .executor(ctx -> ctx.reply("Hello, " + ctx.arg(0, "world") + "!"))
                .build());

        // Shorthand: name, description, executor
        api.registerCommand("ping", "Show your connection status", ctx -> {
            ctx.reply("Pong!");
        });
    }
}
```

Command names and aliases are 1–32 characters (`a-z`, `0-9`, `_`, `-`) and must be unique among all registered commands; registering a duplicate throws `IllegalArgumentException`. Built-in commands (`help`, `link`) are registered before add-on entrypoints run.

Inside an executor, `CommandContext` gives you:

- `args()`, `arg(i)`, `arg(i, fallback)`, `argCount()`, `joinedArgs(from)` and `rawArgs()` for the arguments the player typed.
- `reply(text)` / `reply(component)` to send a `[SuperClient]` chat line (safe from background threads), and `sendUsage()`.
- `label()` (name or alias used), `command()` (the registered command) and `minecraft()` (the client instance).

Other API calls: `unregisterCommand(nameOrAlias)`, `getCommand(nameOrAlias)` and `getCommands()`. Executors run on the client thread; if one throws, SuperClient logs the error and shows the player a short failure message. If an add-on throws while initializing, SuperClient logs the error and keeps loading the rest of your mods.
