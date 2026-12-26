# Search

ZaminShop includes a search command and a configurable search menu.

## Command

```text
/shop search <query>
/shop find <query>
```

Permission:

```text
zaminshop.player.search
```

Running `/shop search` without a query opens the configured search input UI.

If `shops.search.on-unknown-shop-command` is enabled, unknown shop command arguments can be treated as a search query.

## config.yml

```yaml
shops:
  search:
    enabled: true
    mode: SMART
    fuzzy: true
    max-results: 45
    on-unknown-shop-command: false
```

## Search Menu

The bundled menu is:

```text
plugins/ZaminShop/shops/menus/search.yml
```

Result items use:

```yaml
type: SEARCH_ITEM
```

Search hides categories and items the player cannot view.

## Input Modes

Input settings are in `gui-settings.yml`.

```yaml
input:
  search:
    default-mode: SIGN
    fallback-mode: CHAT
    max-length: 32
    empty-text: "&cNo search entered"
    invalid-text: "&cInvalid input"
    allow-provider-filter: true
    allow-category-filter: true
    cancel-words:
      - cancel
      - stop
```

Current input modes:

| Mode | Notes |
| ---- | ----- |
| `SIGN` | Opens a sign input UI where the active backend supports it. |
| `CHAT` | Captures the player's next chat message and routes completion back through the server scheduler. |

`CHAT` is the final fallback.

## Filters

Search can parse provider and category filters when enabled in `gui-settings.yml`.

Use the formats accepted by the search input parser in your build. Keep owner-facing search buttons simple unless your server needs filtered search.

Filter syntax:

```text
@itemsadder           only items from the ItemsAdder provider (ia, oraxen, nexo, hdb, mmoitems, slimefun, brewery, and other aliases work)
#building_blocks       only items from the category with id building_blocks
```

## Query behavior

- Searches match item ids, material names, and configured display names.
- Queries are case-insensitive; underscores and dashes count as spaces.
- All languages work: Cyrillic, Greek, CJK, and Arabic item names are searchable. Diacritics are folded, so `cafe` finds `café`.
- In `FUZZY` and `SMART` modes, words with four or more characters tolerate typos (`daimond` finds `diamond`); longer words tolerate up to two typos.
- Matching a category or shop name ranks below matching an item name, so searching `food` does not push every food item above exact item matches.
- Results are sorted by match quality, then shop, item, page, and slot.

## Search Placeholders

Common placeholders:

```text
%query%
%zaminshop_search_query%
%zaminshop_search_count%
```

Example:

```yaml
info:
  material: COMPASS
  slot: 49
  display-name: "&eSearch"
  lore:
    - "&7Query: &f%zaminshop_search_query%"
    - "&7Results: &e%zaminshop_search_count%"
```
