# Maestro

Install [Maestro CLI 2.13.0](https://github.com/mobile-dev-inc/maestro/releases/tag/cli-2.13.0) and Java 17 or newer. See the [Maestro installation guide](https://docs.maestro.dev/maestro-cli/how-to-install-maestro-cli).

Put future YAML flows in `.maestro/flows/`. Use `appId: ${APP_ID}` in each flow so the package can be set at runtime. Once a flow exists, install the debug app on a test device or emulator and run it from the repository root.

```sh
maestro test -e APP_ID=com.alkitab.android.debug .maestro/flows/<flow>.yaml
```
