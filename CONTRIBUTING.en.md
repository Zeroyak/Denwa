# Contributing to Denwa

[Русский](CONTRIBUTING.md) · **English**

1. Branch from `main`. Make changes in the appropriate [layer](docs/architecture.en.md). Preserve JNI compatibility and keep the core independent of Android.
2. Follow the [build guide](docs/build.en.md). On a device, check permissions, translation from all three audio sources and stopping a session. When changing a model, also check numbers, dates and speaker changes.
3. Update dependency sources, notices and SHA-256 checksums together. Record changes in the [changelog](CHANGELOG.en.md). Keep the Russian and English documents in sync.
4. Review `git diff --cached`, `git diff --cached --check` and `git ls-files`. Exclude keys, local paths, binary assets, private conversations, personal screenshots, diagnostics and experiment results.
5. Before release, compare independent builds, verify the signature, increment `versionCode`, match `versionName` to `BuildInfo` and test an upgrade on a device. Publishing requires separate approval from the owner.

For documentation, use reviewed screenshots of demo content only. Check the status bar, notifications and speaker names. Keep [the privacy policy](PRIVACY.en.md) in sync with permissions and data handling.
