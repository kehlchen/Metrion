# Metrion resource pack

Gives the Strength Bottle its own look. The plugin marks the bottle with the item model `metrion:strength_bottle`
(`modules.items.bottle.item-model` in `config.yml`); this pack supplies that model.

Contents: `assets/metrion/items/strength_bottle.json` (item definition), `assets/metrion/models/item/strength_bottle.json`
(model), `assets/metrion/textures/item/strength_bottle.png` (16x16 texture, drawn by `tools/generate_bottle_texture.py`).

Pack format: `min_format` and `max_format` are 97, the resource pack format that two community sources give for
Minecraft 26.3. This was not checked against the game itself; if the client reports the pack as made for another
version, change both numbers in `pack.mcmeta` to the format your client names.

Use it on a server: build the zip (`cd resourcepack && zip -r ../metrion-resourcepack.zip .`, the zip must contain
`pack.mcmeta` at its top level), host it somewhere reachable by HTTPS and set in `server.properties`:

    resource-pack=<direct download URL of the zip>
    resource-pack-sha1=<sha1 of the zip>
    require-resource-pack=true

Players without the pack see a missing-model cube instead of the bottle, so requiring the pack is recommended; or set
`modules.items.bottle.item-model` to `""` to keep the vanilla honey bottle look.
