# Local AI Assistant (experimental)
 
Alpha 38 implements a standalone, user-directed diagnostic client for an existing OpenAI-compatible server on the same Android device. It does not include a model runtime, weights, autonomous tool calling, or a Bruce bridge.

The local endpoint is fixed to 127.0.0.1; only the port and model identifier are configurable. No redirects or proxies are accepted by the client. The only research input is aggregate NFC laboratory counts, previewed before submission. Output is plain text. Neither prompts nor responses are persisted by this screen. The separate model server must be trusted and configured appropriately.

Architecture review reference: [Local-LLM](https://github.com/Leo00703/Local-LLM) (MIT, Andriy Druk and Leonardo Galli). No upstream source code or binaries copied into this change. Local inference engine integration and native dependency audit remain future work. The app's existing backup policy is unchanged.

## Alpha 39 embedded backend

Uses Google LiteRT-LM Android 0.18.0 (CPU, arm64). Import the pinned 614 MB Qwen3-0.6B model via Android document picker; SHA-256 is checked during import and before generation. Weights are stored in noBackupFilesDir, not bundled with the APK. The model is loaded for a single bounded diagnostic response and closed on a dedicated worker. No automatic tool execution, native cancellation, or separate-process crash isolation is implemented. Local server mode remains optional. See the official Android LiteRT-LM guide: https://developers.google.com/edge/litert-lm/android. Native performance and compatibility have not been validated on hardware.


## Alpha 46 coding workspace

The separate text-only Coding workspace is available from Tools > Local AI. It uses the official [Qwen2.5-Coder 1.5B Instruct GGUF](https://huggingface.co/Qwen/Qwen2.5-Coder-1.5B-Instruct-GGUF), Q4_K_M, through an authenticated llama.cpp server on the same device. No weights or runtime are bundled in the APK.

On the prepared Samsung S21 Termux installation, run `~/models/orion/start-coder.sh` when needed. The launcher binds only to 127.0.0.1:8766, requires a private local API key from `~/models/orion/coder-api.key`, and uses two CPU threads, a 1536-token context, and one inference slot. Keep the key private; enter it directly in the coding screen. Stop the server with Ctrl-C when finished. SmolLM2 remains installed separately.

The preview accepts short text requests and displays a copyable response. It does not read or change project files, execute commands, call tools, store conversation history, or transmit prompts to a cloud service. Review generated code independently before use. The screen may fail on large requests; reduce the snippet size and retry. Hardware performance varies with available memory.


## Alpha 48 conversation workspace

The coding screen retains up to eight recent completed exchanges in memory. Conversation context is optional; complete recent user/assistant pairs are included only within an approximate UTF-8 byte budget, not a model-token guarantee. Response limits are 128, 256 or 384 tokens. Fenced code is separated from prose and can be copied individually. The conversation can be exported as a user-selected text file; this includes requests, pasted source and responses, but not the API key. No session is automatically written to disk and no code is executed. The existing loopback-only connection and opt-in encrypted key storage are unchanged.


## Alpha 49 module context bridge

Use the terminal icon in a tool header to open the coding assistant with the selected tool's context, or choose a module in Coding Workspace. The catalog is derived from the app's actual tools, plus Firmware Manager and Zhilly Companion. The context preview contains the module description, hardware availability hints and, for USB/firmware tools, aggregate connected-device or saved-record counts. This does not verify permissions, device identity, firmware compatibility or live scan findings. The assistant receives the preview only when the user submits a generation request. Context can be refreshed or removed; manually open a selected tool using its navigation button. Other tool results must currently be pasted or imported by the user. No autonomous scans, execution, hardware control, raw identifier collection or firmware operations are added. Conversation history can include previously submitted context; disable history or clear the session before switching to unrelated work.


## Alpha 50 shared diagnostic bridge

Wi-Fi, BLE, NFC and Sensors now offer Share summary with AI where relevant results are displayed. This copies only allowlisted numeric summaries to an in-memory bridge, not to the model. Snapshots replace prior entries for the same source and expire from the selection view after 15 minutes. Results are labeled as displayed values that may include demo data; they are not proof of live hardware measurements. Select one or more snapshots in Coding Workspace, inspect the preview, and submit a request. Compare selected diagnostics prepares a troubleshooting question. Clearing the bridge removes the snapshots; already submitted context may remain in the conversation until cleared. No raw identifiers, tag payloads, credentials, GPS coordinates, commands or hardware controls are passed through the bridge. No scans are initiated by AI.
