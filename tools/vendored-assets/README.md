# Vendored binary assets (base64)

The font files (`font/*.ttf`) and the app logo (`drawable-nodpi/logo.png`)
live here as base64 text (`*.b64`) instead of as binary files.

Why: the source used to ship as `HisnAlMuslim-v3.zip`; when it was unpacked
into this repository, the tooling used for the unpack could only push UTF-8
text files, so the binaries were vendored as base64 to keep the exact same
bytes. `SHA256SUMS` records the checksum of each decoded file, taken from
the original ZIP.

How it works: the `decodeVendoredAssets` Gradle task in
`app/build.gradle.kts` decodes every `*.b64` file here into
`app/build/generated/vendored-res/` (e.g. `font/cairo_bold.ttf.b64` →
`font/cairo_bold.ttf`), and that directory is registered as an extra
resource source directory. Nothing is written into `src/`.

Fonts are Cairo, Amiri, Amiri Quran, Noto Naskh Arabic and Tajawal, all
under the SIL Open Font License (see `app/src/main/assets/licenses/`).

To replace this with real binary files later (recommended when convenient):
upload the decoded `.ttf`/`.png` files to `app/src/main/res/font/` and
`app/src/main/res/drawable-nodpi/` via the GitHub web UI, remove the
corresponding `.gitignore` entries, then delete this directory and the
`decodeVendoredAssets` task.
