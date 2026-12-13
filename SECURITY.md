# Security Policy

## Supported Versions

Security fixes are applied to the latest release series of Vitrin:

| Version | Supported |
| --- | --- |
| 1.3.x | Yes |
| 1.2.x | Yes |
| < 1.2.0 | No |

## Reporting a Vulnerability

Please **do not** report security vulnerabilities through public GitHub issues.

Instead, report them privately using **GitHub Security Advisories**:

- [Report a vulnerability privately](https://github.com/Gokhanefetr/vitrin-tv-launcher/security/advisories/new)

When submitting a report, please include:

- A clear description of the vulnerability and its potential impact
- Steps to reproduce or a minimal proof of concept
- Affected Vitrin version, Android TV / Google TV version, and device model (if relevant)
- Any suggested fix or mitigation (optional)

### What to Expect

- You will receive an acknowledgement as soon as the report is reviewed (typically within 7 days).
- If the issue is confirmed, we will work on a fix and coordinate disclosure before publishing a release.

## Security & Privacy Design Notes

- Vitrin collects **no analytics or telemetry** and requires **no user account**.
- The only outbound network request is an optional HTTPS GET request to Open-Meteo for current weather.
- Custom wallpapers are read strictly from the app's own external files directory without requesting broad storage permissions.
- Note that prebuilt GitHub Release APKs are currently **debug-signed**; security-sensitive deployments should build and sign from source with a private signing key.
