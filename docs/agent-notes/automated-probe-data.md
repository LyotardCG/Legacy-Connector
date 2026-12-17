---
name: automated-probe-data
description: How to contribute automated compatibility probe data for 1.11.2 and 1.16.5-1.20.1 without committing generated site data to master
metadata:
  type: reference
---

Automated compatibility checks (`#/automated` on the website) cover `1.19.2`, `1.18.2`, `1.17.1`, `1.16.5`, and `1.11.2` in addition to the existing versions (`tools/compat/probe.py` and `.github/workflows/probe.yml`).

- **Modrinth runs are automated:** `.github/workflows/probe.yml` fetches Modrinth mods and publishes results to the `site-data` branch (never `master`).
- **Never commit `docs/data/probe.json` or `docs/data/mods.json` changes to `master`**, and never commit or redistribute mod jars.
- **Sharing local corpus / modpack probe data** (e.g., ATM 8 for 1.19.2, ATM 6 for 1.16.5, or local 1.18.2 / 1.17.1 / 1.11.2 jar folders): export a raw probe JSON with `--dry-run` so the working tree stays clean, and attach that JSON to an issue (or hand it to the maintainer):

```bash
# Fresh probe against a local folder of jars:
python3 tools/compat/probe.py /path/to/jars --mc 1.19.2 --json probe-1.19.2.json --dry-run

# Or convert an existing gap1192/gap1182/gap1171/gap1165 detail.tsv without re-running Gradle:
python3 tools/compat/probe.py /path/to/jars --mc 1.19.2 --detail-in report.detail.tsv --translated-dir /path/to/translated --json probe-1.19.2.json --dry-run
```

- **Importing into `site-data` (maintainer):**

```bash
bash tools/compat/site_data.sh pull
python3 tools/compat/probe.py --from-json probe-1.19.2.json --mc 1.19.2 --version <layer-version> --source corpus
bash tools/compat/site_data.sh push "Add 1.19.2 corpus probe results"
```

Using `--source corpus` keeps local modpack runs separate from CI's `modrinth` runs so the website shows a **Jar source** toggle between them without comparing mismatched mod populations.
