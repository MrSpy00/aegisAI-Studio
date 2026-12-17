# Security Policy

## Supported Versions

| Version | Supported |
| --- | --- |
| 1.0.x | Yes |
| < 1.0 | No |

## Reporting a Vulnerability

Please report security issues privately through GitHub Security Advisories:

https://github.com/MrSpy00/aegisAI-Studio/security/advisories/new

Do not open public issues for vulnerabilities, leaked credentials, or private data.

## Secret and Privacy Rules

- API keys and local secrets belong only in the local `.env` file, OS environment variables, or the encrypted vault (`~/.aegisai/vault.enc`).
- `.env`, vault files, keys, certificates, archives, and local build outputs are excluded by `.gitignore` and must never be committed.
- Never paste real API keys, tokens, personal data, or `.env` contents into issues, pull requests, logs, or screenshots.
- If a key is accidentally exposed, revoke and rotate it immediately with the provider.
