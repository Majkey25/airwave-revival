# Contributing to Airwave Revival

Anyone can contribute code, tests, documentation and fixes. You do not need collaborator access.

## Before you start

Search existing issues and PRs. For a small fix, fork the repository, branch from `main`, and open a PR. For a new feature, a permission change or a substantial redesign, open an issue first and agree on the scope with a maintainer.

## Build and verify

Start with the [README](README.md) for the applicable setup and distribution. Test the changed behavior and check one nearby case that should stay the same. Add a regression test when practical.

Distinguish a software check from an on-goggles test. Use a synthetic track without personal route data and describe exactly what the remote or display did.

### Project-specific checks and constraints

Start with [the build guide](BUILD.md). Keep the speed and map app independent from Bluetooth. Use stock Android APIs available on the target. Preserve the original launcher, pairing, activity recording and power management. Include a reversible test procedure for device changes.

Report the HUD model, Recon version, Android API level, app version, exact steps and observed result. Distinguish a physical remote from ADB input. For phone issues include the phone model, Android version and the failed step. Do not share serials, Bluetooth addresses, pairing codes, logs, GPX, RIB files, diagnostic dumps, keys, APKs from original firmware or screenshots containing private information.

Use synthetic examples in tests. Keep the upstream credit and license with any new map database. Run the Python and Java checks before submission. For UI changes include redacted screenshots and say which display you tested. Never upload private recordings to reproduce a bug.

## What to put in the PR

Submit one reviewable change. Explain the problem, link the issue if there is one, and describe the observed result before and after the change. List commands or manual steps and their results, not just “tested.” Name anything you could not verify. Do not mix in unrelated refactors or generated files.

## Review and AI-assisted work

A human maintainer reviews external contributions and decides what merges. Passing checks alone is not approval. You are responsible for every line you submit, including AI-assisted changes: read the diff, run the relevant checks yourself and respond to review. Please do not send speculative bulk fixes or repeated variants of the same PR.

## Security and licensing

Do not disclose a security problem in a public issue or PR. Use private vulnerability reporting in the Security tab if it is available. If no private contact is listed, ask for a private channel without including any details.

Use synthetic or public fixtures. Remove credentials, signing files and personal data from logs and screenshots. Only submit material you have the right to contribute under the repository’s applicable terms. The [MIT license](LICENSE) covers the project’s original work; third-party code and assets keep their own licenses and attribution.
