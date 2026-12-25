# Contributing

Thanks for your interest in improving Shouj! Bug reports and pull requests are welcome.

## Before you start

- Search existing [Issues](https://github.com/tourisain/Shouj/issues) first.
- For larger changes, open an issue to discuss the direction before writing code.
- Keep each pull request focused on one change.

## Development workflow

1. Fork and clone the repository.
2. Create a branch, e.g. `git checkout -b fix/your-topic`.
3. Follow the **Build** section in the README to set up your own Android SDK and signing configuration.
4. Build locally and verify the main flow before submitting.
5. Write a concise commit message explaining what changed and why.

## Style

- Follow the official Kotlin style (4-space indentation) and keep the existing structure and naming.
- Do not introduce third-party UI dependencies that conflict with the current design language.
- Include a screenshot or a note for UI changes.

## Do not commit

- Signing material (`*.jks`, `signing/`, `keystore.properties`) or `local.properties`.
- Local build output such as `build/`, `.gradle/`, or `dist/`.
- Unrelated reformatting.

## Documentation

- Update `README.md` and `CHANGELOG.md` when behaviour or features change.
- Add third-party code or assets to `THIRD_PARTY_NOTICES.md` after checking license compatibility.

## License

By submitting a pull request you agree to license your contribution under the project's [Creative Commons Attribution-NonCommercial-ShareAlike 4.0 International (CC BY-NC-SA 4.0)](LICENSE). Commercial use requires prior written permission from the author.

## Security

Do not disclose vulnerabilities in public issues; report them privately as described in [SECURITY.md](SECURITY.md).
