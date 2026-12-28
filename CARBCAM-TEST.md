# CarbCam integration review — 4.0.1 TEST ONLY

Base: upstream AAPS 4.0.1 commit 9c8787bc00. Adapted from
https://github.com/zehnBE/aaps3.4.2.2-carbcam-patches/blob/main/0001-aaps-4.0.1-carbcam-integration.patch
(published 2026-12-27).

The original patch used a caller-supplied referrer as an identity fallback and direct extras sent to the exported main Activity. This review variant requires Android-supplied caller identity for CarbCam and uses a short-lived single-use process-local ticket; if identity is not shared, the request must be refused. The bridge is declared only in fullDebug and handles validated tickets only when the application lock is OPEN.

**Isolated debug test only.** Separate package info.nightscout.androidaps.carbcamtest and label AAPS CarbCam TEST; debug signing only; dummy local-only Firebase configuration. The artifact workflow verifies the final package, label and absence of Bluetooth, Internet, NFC and wireless proximity permissions before publishing. No production signing credentials or Google Drive upload. Do not use AAPS CI or Branch CI for this branch. Do not uninstall or overwrite the live AAPS app; do not import your live settings, NS credentials, pump credentials or profile. No pump or live CGM should be connected to the test app, and do not confirm a bolus. Test only with synthetic data/virtual pump. The app can coexist with the original package, but CarbCam may require explicit targeting of the test package or a sender update to share caller identity. A successful build is not runtime or clinical validation. No release deployment until independent review and verified actual behavior.

V2 removes the production app.aaps.weardata.permission declaration/request and WearDataReceiver from the isolated APK only, and the artifact job checks their absence. Android prevents separately signed apps declaring the same permission from coexisting. This is a plausible cause of the reported generic installation failure; device-side result still needs verification.
