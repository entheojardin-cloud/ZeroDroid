# Local AI Assistant (experimental)
 
Alpha 38 implements a standalone, user-directed diagnostic client for an existing OpenAI-compatible server on the same Android device. It does not include a model runtime, weights, autonomous tool calling, or a Bruce bridge.

The local endpoint is fixed to 127.0.0.1; only the port and model identifier are configurable. No redirects or proxies are accepted by the client. The only research input is aggregate NFC laboratory counts, previewed before submission. Output is plain text. Neither prompts nor responses are persisted by this screen. The separate model server must be trusted and configured appropriately.

Architecture review reference: [Local-LLM](https://github.com/Leo00703/Local-LLM) (MIT, Andriy Druk and Leonardo Galli). No upstream source code or binaries copied into this change. Local inference engine integration and native dependency audit remain future work. The app's existing backup policy is unchanged.
