# CertificateMitra

Professional certificate generator for organizations — Android, native Kotlin.

- 12 structurally distinct original templates (sidebar, Swiss poster, diagonal, wave, sunset arc, dark luxury, academic crest and more)
- Premium v2 UI: Home / Templates / Editor / Batch bottom navigation, template gallery with search + categories
- Single certificate: PNG / PDF download
- Batch from Excel (.xlsx) / CSV: ZIP of PNGs or multi-page PDF
- Organization logo upload; signatory signatures PNG-only (validated)
- Custom background image upload with opacity slider (preview/PNG/PDF/batch)
- Editable organization, title, recipient, course, achievement, body, date, certificate ID, signatories, font, accent colour
- Demo batch Excel/CSV included in app and website
- On-device only, no account

## v2.3 full-test fixes
- Background image is a rectangular full-width/full-height cover on every template (no circular mask); large decorative fills turn translucent over it.
- Excel "CSV UTF-8" BOM, UTF-16 and semicolon CSV, title rows and friendly headers parse correctly.
- Real Excel date cells (serial numbers, including 1904 date system) print as readable dates; numeric IDs lose the trailing ".0".
- Workbook sheet order is honoured; phone-photo EXIF rotation is applied; uploads decode downsampled.
- Single/batch PNG, PDF and ZIP export streams one certificate at a time from a click-time snapshot.

## Batch format
`name,course,achievement,date,certificate_id,signatory_name,signatory_title` — name required, one row per certificate.

## Build
`bash native/build.sh` (manual aapt2 + Kotlin + d8 toolchain, no Gradle)
`bash robo-test/run.sh` renders all 12 templates and tests Excel/CSV parsing (including Excel BOM CSV and real Excel date cells).

Version: 2.3
