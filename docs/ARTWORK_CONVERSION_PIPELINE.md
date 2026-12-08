# Artwork conversion pipeline

This repository can convert Cloudflare-produced artwork into customer-ready JPG and PDF downloads.

## Input

Place source files in a folder under `input/`, for example:

```text
input/
  christmas-postcards/
    01-alpine-village.svg
    02-tree-elegance.svg
    ...
```

Supported input formats: SVG, PNG, JPG/JPEG, WebP, BMP, TIFF.

## Output

The GitHub Actions workflow produces:

- `jpg/`: one 1800 × 1200 high-quality JPG per source file
- `jpg-files.zip`: ZIP containing all individual JPGs
- `collection.pdf`: multi-page PDF, one artwork per page, 6 × 4 inches
- `manifest.json`: source-to-output mapping
- `*-all-files.zip`: combined package

Artwork is fitted to the landscape canvas without distortion. Transparent backgrounds are flattened onto white.

## Run

1. Commit the source artwork into `input/<product-name>/`.
2. Open **Actions → Convert artwork to JPG and PDF → Run workflow**.
3. Enter the source folder and output name.
4. Download the generated files from the workflow run's **Artifacts** section.

Pushing files under `input/` also starts the conversion automatically.

## Gumroad publishing

The workflow creates downloadable artifacts, but GitHub Actions artifacts expire after 30 days and are not suitable as permanent public Gumroad download URLs. The final JPG ZIP and PDF must be uploaded to Gumroad (or another permanent public file host) after conversion. Never place Gumroad API credentials in source code; use GitHub Actions Secrets if a future automated publishing step is added.

## Local run

```bash
python -m pip install Pillow CairoSVG reportlab
python tools/converter/convert_assets.py --input input/christmas-postcards --output dist/christmas-postcards
```
