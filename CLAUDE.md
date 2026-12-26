@AGENTS.md

# Guardrail immutability

Never modify, delete, bypass, or weaken any protected guardrail file listed in
`tools/verify-guard-files.py` (`.editorconfig`, `.gitattributes`, `rustfmt.toml`,
`clippy.toml`, `detekt.yml`, `pyproject.toml`, `.guard-files.sha256`, `.githooks/*`,
`.github/CODEOWNERS`, `.github/workflows/tests.yml`, `.github/copilot-instructions.md`,
`.claude/*`, `opencode.json`, `AGENTS.md`, `CLAUDE.md`, `tools/verify-guard-files.py`).

Never pass `--no-verify` to git, never alter `core.hooksPath`, and never set
`AASM_ALLOW_GUARD_UPDATE=1`. If a lint or hook check fails, fix the code — not the check.
