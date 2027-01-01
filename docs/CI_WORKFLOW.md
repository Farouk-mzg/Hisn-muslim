# CI workflow to apply manually

The GitHub App used to prepare these changes cannot push files under
`.github/workflows/`, so the workflow update has to be applied by the repo
owner. Until it is applied, the existing workflow still looks for a ZIP file
to extract and will fail on branches without one.

Replace `.github/workflows/android-build.yml` with the content below. It
builds the source directly from the repository root, runs the unit tests on
every push and pull request, and keeps publishing a release APK on `main`
exactly like the old workflow did.

```yaml
name: Build HisnDhikr APK

on:
  push:
    branches: [main]
  pull_request:
  workflow_dispatch:

permissions:
  contents: write

jobs:
  build:
    runs-on: ubuntu-latest

    steps:
      - name: Checkout repository
        uses: actions/checkout@v4

      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'

      - name: Set up Gradle
        uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: '8.9'

      - name: Run unit tests
        run: gradle :app:testDebugUnitTest

      - name: Build APK
        run: gradle :app:assembleDebug

      - name: Upload APK
        uses: actions/upload-artifact@v4
        with:
          name: HisnDhikr-debug-apk
          path: app/build/outputs/apk/debug/app-debug.apk
          if-no-files-found: error

      - name: Publish download link
        if: github.event_name == 'push' && github.ref == 'refs/heads/main'
        env:
          GH_TOKEN: ${{ secrets.GITHUB_TOKEN }}
        run: |
          cp app/build/outputs/apk/debug/app-debug.apk HisnAlMuslim.apk
          gh release create "v${{ github.run_number }}" HisnAlMuslim.apk --title "Hisn Al-Muslim ${{ github.run_number }}" --notes "APK" --latest
```
