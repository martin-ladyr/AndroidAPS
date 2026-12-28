# CarbCam integration review — 4.0.1 TEST ONLY

Base: upstream AAPS 4.0.1, commit 9c8787bc00. Adapted from
https://github.com/zehnBE/aaps3.4.2.2-carbcam-patches/blob/main/0001-aaps-4.0.1-carbcam-integration.patch
(published 2026-12-27).

The original patch uses Android's caller-supplied referrer as an identity fallback, and passes carbohydrate values in Intent extras to an exported main Activity. This review variant instead requires Android-supplied caller identity for the production CarbCam package and uses an expiring single-use in-process ticket. If the sending app does not share identity, this must reject the launch; it is not acceptable to work around that by trusting a referrer. The external receiver is declared only in fullDebug and the main Activity processes only these tickets in debug after the application lock is OPEN.

This is unverified experimental code, **not an installable release or clinical validation**. The test workflow compiles only; it uses no signing keystore, production OAuth tokens, Google Drive upload or APK publication. Do not run AAPS CI or Branch CI on this branch: those production workflows handle signing and upload. Do not replace the live device app. Runtime validation must be done in a separate emulator/test environment with synthetic data, no pump, no live Nightscout, no treatment or bolus confirmation. Compatibility with the installed CarbCam version and Android sender identity is not yet established. A safe production integration requires independent review and verification of actual caller identity, lock, input, expiry, duplication, startup and normal wizard behavior on the intended version.

References: Android Activity.getReferrer documents that referrers can be spoofed; getLaunchedFromPackage requires identity sharing for normal cross-app launches.
