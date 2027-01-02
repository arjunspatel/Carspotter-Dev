# Auto Spotter

## [Web App: https://autospotter.netlify.app/](https://autospotter.netlify.app/)

## Why I built this

Whenever I see a cool car sitting in a parking lot or driving past around Illinois, I end up trying to remember the badge, Googling it later, and falling down a spec-sheet rabbit hole. That got old fast. So I made Auto Spotter to make car spotting feel more like collecting cards: snap a pic, instantly find out what it is (plus horsepower, 0-60, rarity, and a random fun fact), and toss it into your garage.

## How it works

On **Android**, you sign in with Google, point CameraX at a car, and hit the shutter. It does a quick check to make sure you didn't just take a photo of your pocket or a blank wall, shrinks the photo into a small JPEG, and sends it to Gemini via Firebase AI Logic to guess the make, model, year, specs, and rarity tier. Saved cars go into Cloud Firestore, while the actual full photos stay on your phone. You get 5 free scans a day and earn Spot Coins for rare finds that you can trade for extra snaps. No ads, no subscriptions, no paywalls.

If you turn on location, your spots can show up on the Radar map (rounded to neighborhood level by default so you aren't dropping exact pins on your driveway). There's also a friends list, leaderboard, and photo sharing.

On the **web app** ([autospotter.netlify.app](https://autospotter.netlify.app/)), you can scroll through the Illinois street feed, snap or upload photos, keep a garage in your browser's local storage, mess around with the Chicagoland Radar map and its distance rings, and check where you land on the leaderboard next to the feed spotters. There's a small beta login too if you want to ask for access.

## How to use it

1. Open the app (or the web app link at the top).
2. Hop over to the camera/spot tab and take a pic of a car (or upload one on desktop).
3. See what the car is, its estimated stats, and how many points/coins it got you.
4. Save it to your **Collection / Garage** so you don't forget it later.
5. Check **Radar** for nearby pins or **Community / Friends** to compare garages.

## Things it does

- CameraX / WebRTC camera + photo upload
- Loading spinners and skeleton states while scans run
- Runtime permissions for camera and optional GPS
- Gemini car ID and spec estimates (via Firebase AI Logic on Android)
- ViewModel + StateFlow so rotating your phone doesn't lose your screen state
- Firestore storage for garages, coins, friends, and leaderboards
- 5 free daily scans + rarity points + Spot Coins
- Radar map (ArcGIS/OSM tiles on Android, Chicagoland vector map with distance rings on web)
- FileProvider sharing, rounded public locations, and a delete account button
- Web feed with real credited Wikimedia Commons Illinois street shots

## Honest caveats

- Horsepower, 0-60, top speed, prices, and rarity scores are AI guesses, so take them with a grain of salt before arguing with someone at a car meet.
- Full-res photos on Android stay in local app storage, not the cloud. Delete a car or your account and they're gone.
- It's just a personal project with no custom backend server / Cloud Functions yet, so Firestore rules, daily limits, App Check, and billing caps do the heavy lifting right now. I'd definitely move coin/scan counters to a server if this ever grew beyond friends and beta testers.
- Repo is public to look at, not open-source licensed.
- `applicationId` is still `com.aistudio.carspotter.qzvkm` because changing it breaks the existing Firebase wiring.

## Running it locally

If you want to poke around with your own build:
1. Create a Firebase project and enable Google Sign-In, Cloud Firestore (`firestore.rules`), Firebase AI Logic, and App Check.
2. Drop your own `app/google-services.json` in (it's gitignored).
3. Add a `recaptcha_site_key` string resource for release builds.
4. Build/test with Gradle:

```bash
./gradlew :app:compileDebugKotlin --no-daemon
./gradlew :app:testDebugUnitTest --no-daemon
```

The website is just static files in `website/` deployed straight to Netlify (`netlify.toml`).

## Contact

Built by Arjun Patel. Ideas, weird bugs, or want beta access to the web app? Email **arjunspatel8@gmail.com**.

See [SECURITY.md](SECURITY.md) if you spotted a security bug or want the quick rundown on rules/limits.
