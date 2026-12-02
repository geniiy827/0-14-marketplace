# Japan VPN — integration audit (2026-12-02)

## Current repository state

The `japanvpn/` directory currently contains the VPN Gate server catalogue and its documentation. It is not yet an Android VPN client and must not be presented as a working VPN.

## Engine candidate reviewed

Candidate: [hoang-rio/vpngate-connector](https://github.com/hoang-rio/vpngate-connector), GPL-3.0.

It already contains Android VPN integration for:
- OpenVPN (TCP/UDP profiles from VPN Gate);
- SoftEther VPN (native Android module);
- SSTP;
- L2TP/IPsec.

This is a much closer match than writing a VPN tunnel implementation from scratch.

## Blocking integration issues found

1. The upstream project is a multi-module Android build: `:app`, `:vpnLib`, `:sstpClient`, and `:SoftEtherClient`. Three modules are Git submodules, not ordinary folders.
2. Its app build currently applies Google Services, Firebase Crashlytics, and Firebase App Distribution plugins, and depends on Firebase Analytics/Remote Config/Messaging, mobile ads, billing, and mediation SDKs.
3. Its CI decrypts private GPG/Blackbox material and uses a private signing keystore. Those secrets are not available in this project and must not be copied or guessed.
4. The upstream manifest includes Firebase Messaging, Crashlytics, and ad SDK metadata. The app code also references Firebase services. Simply deleting Gradle dependencies would break compilation.
5. The upstream app is GPL-3.0. A distributed derivative must preserve the license notices and provide corresponding source under GPL-3.0. All bundled submodules and dependencies need their own license review.

## Required implementation path

- Create a clean, separately buildable Japan VPN Android project; do not alter the existing Adder / Minecraft modules.
- Vendor or pin the upstream engine and all required submodules at explicit commit SHAs.
- Remove ad, billing, analytics, messaging, and remote-config functionality at source level; do not merely hide their UI.
- Keep VPN tunnel code and foreground-service lifecycle intact.
- Add the Japan-only VPN Gate feed as a live catalogue, with the current JSON snapshot only as offline fallback.
- Rank servers using measured client-side reachability and latency first; published VPN Gate speed values are only estimates.
- Add connection state, permission consent, disconnect, reconnect, and a visible warning that volunteer relays may log traffic.
- Add an independent GitHub Actions workflow that builds a debug APK and uploads it as an artifact. Do not publish a release until the app has been tested on a real Android device and the license/source bundle is complete.

## Network reality

No public server list can guarantee that a relay works from every Russian ISP. The app must test candidate relays from the user's network and report failures honestly. SoftEther SSL-VPN over TCP/443 is a useful compatibility option, but it is not a guarantee against provider-level blocking or throttling.

## Non-goals

- No fake Connect button or simulated connected status.
- No hard-coded promise that any particular server works in Russia.
- No private keys, upstream signing credentials, or secret configuration copied into this repository.
