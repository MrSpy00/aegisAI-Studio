# Changelog

All notable changes to **aegisAI Studio** are documented here.

## [1.0.0] - 2026-12-17

### Added
- Persistent living persona engine with mood, opinions, goals, reflections, snapshots, and per-persona long-term memory.
- Live brain transplant across 42 cloud and local provider presets with live model discovery.
- Multi-persona council room, autonomous tool loop, sub-agent teams, and session-end reflection.
- Four-tier key management: AES-256-GCM vault, local `.env`, OS environment variables, and volatile session memory.
- Material You JavaFX desktop interface with custom window chrome, Markdown engine, command palette, and 8-category settings center.
- Official Maven wrapper (`only-script`), GitHub Actions release workflow, security policy, and `.gitattributes`.
- Repository security settings: dependency vulnerability alerts, automated security fixes, secret scanning with push protection, and private vulnerability reporting.
- `SecretFileGuard` blocking `.env`, keys, certificates, and sensitive directories from LLM tools, workspace search, and chat attachments.

### Security
- Verified zero committed secrets across the repository history and working tree.
- Hardened web search SSRF protection across DNS answers and redirect hops.
- Aligned all 37 provider environment variable names across `ProviderPreset`, `.env.example`, and local `.env`.
- Commit metadata uses the GitHub noreply identity only.

### Release Assets
- `aegisAI-Studio-1.0.0-windows-x64.zip` — self-contained Windows x64 app image with bundled Java 21 runtime.
- `aegisAI-Studio-1.0.0-windows-portable.zip` — lightweight portable launcher bundle with portable Fat-JAR (requires Java 21+).
- `aegisai-studio-1.0.0-portable.jar` — standalone portable Fat-JAR.
- `SHA256SUMS.txt` — SHA-256 checksums for all release assets.
