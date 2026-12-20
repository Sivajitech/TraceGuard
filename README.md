# Stolen Phone Recovery

This repository currently contains a small, browser-only prototype for a phone recovery service. It lets you register a demo device, request its current location with browser permission, and view the last location saved in that browser.

## Run the demo

Location access generally requires HTTPS or localhost. From the project directory, start a local server:

```sh
python3 -m http.server 8000
```

Then open [http://localhost:8000](http://localhost:8000).

## Prototype limitations

- The device ID and location are stored only in this browser's local storage; there are no real accounts or server sync.
- Location is requested only while the page is open and the user grants permission.
- If a phone is switched off or disconnected, the demo cannot get a new location. It can only show the last location recorded in this browser.
- An app-generated ID does not track a phone by itself, and an IMEI is not a GPS signal.

A production version would need a secure backend, authenticated accounts, a real mobile app or supported background-location approach, and clear owner consent and privacy protections. Offline finding would require compatible device support or an opt-in finding network.
