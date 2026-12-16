# CertificateMitra

Professional certificate generator for organizations — Android, native Kotlin.

- 40 premium original templates, redesigned in v5.0: precise double-rule frames, engineered corner ornaments, restrained palettes, refined seals (sidebar, Swiss poster, diagonal, wave, arch, crest and more)
- Premium v2 UI: Home / Templates / Editor / Batch bottom navigation, template gallery with search + categories
- Single certificate: PNG / PDF download
- Batch from Excel (.xlsx) / CSV: ZIP of PNGs or multi-page PDF
- Up to six organization logos, each with position/size/white-plate controls; signatory signatures PNG-only (validated)
- Custom background image with drag-pan, pinch-zoom, focal position, zoom and opacity controls (preview/PNG/PDF/batch)
- Editable organization, title, recipient, course, achievement, body, date, certificate ID, signatories, font, accent colour
- Demo batch Excel/CSV included in app and website
- On-device only, no account

## v6.0

1st/2nd/3rd place certificates: position field + None/1st/2nd/3rd selector, metallic place pill, four original badge designs (Rosette/Medal/Shield/Laurel) in gold/silver/bronze as PNG+SVG assets, batch `position`/`badge` columns, demo files updated. Template polish: Sunset, Bauhaus, Brushstroke, Circuit, Isometric, Riso, Laurel, Swiss.

## v5.0

All 40 templates redesigned premium/professional (corner geometry perfected, dummy shapes removed); dark mode removed completely.

## v4.0 features

QR verification + in-app verify, organization profiles, history/re-download, custom font + Bengali/Hindi, per-field text drag/size, watermark text/image, print-ready A4 bleed/crop PDF, WhatsApp/email share per recipient, duplicate warnings, auto ID sequence, undo/redo, favourites/recent, batch progress+cancel, expiry, backup/restore. Edge fixes: file-size caps, background parse/decode, unclosed-quote and formula-cell warnings, unique blank IDs, saved state/draft.

## v3.0 templates and placement controls

40 structurally distinct original templates, multiple organization logos with per-logo placement/size, and background pan/zoom framing.

## v2.3 full-test fixes
- Background image is a rectangular full-width/full-height cover on every template (no circular mask); large decorative fills turn translucent over it.
- Excel "CSV UTF-8" BOM, UTF-16 and semicolon CSV, title rows and friendly headers parse correctly.
- Real Excel date cells (serial numbers, including 1904 date system) print as readable dates; numeric IDs lose the trailing ".0".
- Workbook sheet order is honoured; phone-photo EXIF rotation is applied; uploads decode downsampled.
- Single/batch PNG, PDF and ZIP export streams one certificate at a time from a click-time snapshot.

## Batch format
`name,course,achievement,date,certificate_id,signatory_name,signatory_title,email,template,logo,expiry_date,position,badge` — name required, one row per certificate.

## Build
`bash native/build.sh` (manual aapt2 + Kotlin + d8 toolchain, no Gradle)
`bash robo-test/run.sh` renders all 40 templates and tests Excel/CSV parsing (including Excel BOM CSV and real Excel date cells).

Version: 6.0
