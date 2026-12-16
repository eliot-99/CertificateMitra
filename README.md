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

## Batch format
`name,course,achievement,date,certificate_id,signatory_name,signatory_title` — name required, one row per certificate.

## Build
`bash native/build.sh` (manual aapt2 + Kotlin + d8 toolchain, no Gradle)
`bash robo-test/run.sh` renders all 8 templates and tests Excel/CSV parsing.

Version: 2.1
