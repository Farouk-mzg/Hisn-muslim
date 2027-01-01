# Hisn Dhikr update

- Adhkar seed expanded from 17 to 45 entries using the Arabic text published by IslamHouse for *Hisn al-Muslim*.
- Existing entries retained; added entries grouped into clothing, bathroom, wudu, home, mosque, adhan, prayer, ruku and sujud categories.
- The source and grading fields remain in the local data model for traceability but are not displayed on the floating card or in the library UI, as requested.
- Floating card now has a fixed adjustable height, content-responsive width capped by the user setting, and adjustable text size with automatic shrinking when the text overflows.
- Settings include an in-app live preview. Sliders update the preview immediately and save values in Android DataStore; the same values are used by the actual overlay.
- Ordinary adhkar use the Android Arabic sans-serif family as a modern, legible fallback inspired by the bold modern-Kufi look in the reference image. The exact Andalusi font file is not bundled. Quranic-dua entries use a separate serif fallback; a dedicated Uthmanic Hafs font file is not bundled, so exact Mushaf glyph shaping still needs a licensed font asset.

Text reference: https://islamhouse.com/ar/books/2522
