# Vault Folia Compatibility

This fork is built for Folia compatibility while preserving Vault's legacy API and provider bridge behavior.

## Target

- Java target: 25 (`maven.compiler.release=25`)
- Server API target: Paper API `26.1.2.build.72-stable`
- Runtime target: Folia `26.1.2`

Paper's current 26.1+ line requires Java 25. If `java -version` is not Java 25 or newer, set `JAVA_HOME` to a JDK 25 installation before building and running Lobby1.

## What Changed

- Replaced the old Bukkit API compile dependency with Paper API in `provided` scope.
- Added `folia-supported: true` to `plugin.yml`.
- Updated `api-version` to `26.1.2` for the target Folia/Paper line.
- Replaced Vault's legacy Bukkit scheduler calls in the update checker:
  - update permission setup remains enable-time global server bookkeeping
  - periodic scheduling uses the global region scheduler
  - network update checks use the async scheduler
  - disable cancels Vault's global and async scheduler tasks
- Added build-time guard tests for legacy scheduler usage, the legacy Paper helper library, plugin metadata, and core Vault API type availability.

## Behavior Preserved

- Public Vault package names, class names, interfaces, and method signatures are unchanged.
- Economy, chat, and permission APIs remain synchronous.
- Service registration remains enable-time registration through Bukkit's `ServicesManager`.
- Provider priority order is unchanged.
- Existing command names and permissions are unchanged:
  - `vault-info`
  - `vault-convert`
  - `vault.admin`
- No RealCore-specific behavior, database behavior, network secrets, HMAC logic, or Vault replacement behavior was added.

## Build

If Java 25 is already the default:

```bash
mvn -B clean package
```

If Java 25 is installed but not default:

```bash
JAVA_HOME=/opt/homebrew/Cellar/openjdk@25/25.0.3/libexec/openjdk.jdk/Contents/Home mvn -B clean package
```

Deployable jar:

```text
target/Vault-1.7.3.jar
```

## Staging Checklist

1. Back up the current Vault jar and any Vault config.
2. Remove the old Vault jar.
3. Install `target/Vault-1.7.3.jar`.
4. Start Folia Lobby1 with Java 25.
5. Confirm there is no unsupported-plugin or missing Folia metadata warning.
6. Confirm Vault enables cleanly.
7. Confirm Vault registers expected services.
8. Confirm plugins that depend or softdepend on Vault still enable.
9. Exercise the exact Lobby1 paths that might touch Vault:
   - economy lookup if any plugin uses it
   - permission lookup if any plugin uses it
   - chat lookup if any plugin uses it
10. Watch console for Folia async/thread ownership warnings.
11. Restart the server.
12. Confirm clean shutdown and no duplicate service registration.
13. Confirm ConnectorPlugin still enables.
14. Confirm RealParkour still enables.
15. Run `/rp doctor`.
16. Keep the rollback jar and config ready.

## Residual Risks

- Vault's API is synchronous by design. This fork does not convert economy, chat, or permission methods into async APIs because that would break dependent plugins.
- Provider wrappers still delegate directly to legacy provider APIs. If a provider implementation performs live player, world, entity, inventory, database, or network work from the wrong Folia context, that provider needs its own Folia pass.
- `vault-convert` remains a synchronous legacy admin command and can be expensive on large offline-player sets, matching existing behavior.
- The upstream update-check endpoint is legacy CurseForge infrastructure. Failures are caught and logged as before.
