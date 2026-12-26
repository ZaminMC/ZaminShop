# ZaminShop Version Test Matrix

Use this for version-by-version coverage. Mark each row as `PASS`, `FAIL`, or `N/A`.

## Minimum checks on every target

- Enable/startup clean
- `/shop` main menu
- Category open
- Buy item
- Sell item
- Sell GUI
- Chat input
- Sign input
- `/shop search`
- `/zaminshop reload`
- No duplicate listeners/tasks after repeated reload

## Legacy targets

### 1.8.8 / 1.8.9

- Material compatibility
- Legacy inventory click behavior
- Sign input open and submit
- Sell GUI interaction responsiveness
- Linked block interaction
- Worth/sell commands if enabled

### 1.12.x

- Legacy but flatter compatibility pass
- Confirm menu rendering and item names
- Confirm search and amount selector behavior

### 1.16.x

- Mid-version sanity check for modernized APIs
- Confirm PlaceholderAPI expansion behavior

## Modern Paper targets

### 1.20.x

- Full startup pass
- Search and amount selector
- Buy/sell/refund flow
- Webhooks if enabled

### Latest Paper target

- Full pass
- Modern material/component rendering
- Debug command console output
- Reload stale-menu rejection

## Purpur targets

For each chosen Purpur version:

- Repeat the minimum checks
- Confirm no platform-specific inventory/input regressions
- Confirm no noisy startup warnings unique to Purpur

## Folia targets

For each chosen Folia version:

- Enable/startup clean
- `/shop` and category open
- Buy/sell basic flow
- Search input
- Reload
- Confirm no scheduler/thread warnings in console
- Confirm session cleanup on quit/reload/disable

## Notes Template

For each tested server, record:

- Server jar and exact version
- Java version
- Installed economy plugin/provider
- Installed optional hooks
- Result summary
- Any reproduction steps for failures
