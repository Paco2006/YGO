# DuelScan

Yu-Gi-Oh! card scanner for Android (Kotlin, Compose, CameraX, ML Kit, Room).

## Get the APK using only a phone
1. Create a new empty GitHub repository (tick "Add a README").
2. In the browser (desktop site), open the repo, then **Code > Codespaces > Create codespace**.
3. Long-press the file explorer, choose **Upload...** and pick `DuelScan.zip`. Then run in the terminal:
   `unzip -o DuelScan.zip && rm DuelScan.zip && git add -A && git commit -m "Add DuelScan" && git push`
4. Open the repo's **Actions** tab, wait for **Build APK** to turn green, open the run and download **app-debug**.
5. Unzip it on the phone, tap `app-debug.apk`, and allow installs from that app when Android asks.

## Limits
- YGOPRODeck's Cardmarket price is one figure per card, not per printing or condition.
  Use the redirect buttons for the real price, and "My price" to record it.
- `app/debug.p12` is a throwaway debug key so updates install over each other. Never use it for a Play release.
