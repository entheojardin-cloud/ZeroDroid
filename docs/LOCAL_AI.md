# Local AI Assistant (experimental)
 
Alpha 38 implements a standalone, user-directed diagnostic client for an existing OpenAI-compatible server on the same Android device. It does not include a model runtime, weights, autonomous tool calling, or a Bruce bridge.

The local endpoint is fixed to 127.0.0.1; only the port and model identifier are configurable. No redirects or proxies are accepted by the client. The only research input is aggregate NFC laboratory counts, previewed before submission. Output is plain text. Neither prompts nor responses are persisted by this screen. The separate model server must be trusted and configured appropriately.

Architecture review reference: [Local-LLM](https://github.com/Leo00703/Local-LLM) (MIT, Andriy Druk and Leonardo Galli). No upstream source code or binaries copied into this change. Local inference engine integration and native dependency audit remain future work. The app's existing backup policy is unchanged.

## Alpha 39 embedded backend

Uses Google LiteRT-LM Android 0.18.0 (CPU, arm64). Import the pinned 614 MB Qwen3-0.6B model via Android document picker; SHA-256 is checked during import and before generation. Weights are stored in noBackupFilesDir, not bundled with the APK. The model is loaded for a single bounded diagnostic response and closed on a dedicated worker. No automatic tool execution, native cancellation, or separate-process crash isolation is implemented. Local server mode remains optional. See the official Android LiteRT-LM guide: https://developers.google.com/edge/litert-lm/android. Native performance and compatibility have not been validated on hardware.
