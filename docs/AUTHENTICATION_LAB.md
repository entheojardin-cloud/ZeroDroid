# Authentication Security Lab

## Upstream reference

[THC-Hydra](https://github.com/vanhauser-thc/thc-hydra) is a network authentication testing project. Upstream is archived as of 2026-12-01 and licensed AGPL-3.0. This document does not vendor, link or distribute its code. ZeroDroid's existing MIT-licensed code remains unchanged. Review license obligations and maintenance status before considering any code reuse.

## Native Android lab proposal

- Category: Security / Authentication Lab.
- Use Kotlin and Jetpack Compose, consistent with ZeroDroid 2.0's native architecture.
- Provide an offline simulated login service using synthetic accounts and fixed sample inputs; no external network destinations or real account credentials.
- Demonstrate password policy, failed-login counters, progressive delays, lockout and recovery, and the effect of MFA.
- Display aggregate test outcomes and defensive recommendations. Never persist passwords or tokens.
- Test that simulation never opens a network connection and that lockout and reset behavior are deterministic.

## Integration status

Reference and design only. No Hydra executable or native library is bundled, no app screen has been implemented, and no APK has been built as part of this change.
