# Open work

Finished and dropped lines are deleted. Loose ends per artist, such as missing paintings and small pictures, are in `claude/history.md`.

## Steps for the owner

- [ ] Choose the first works for Gallery: tick them on the site, copy the request and paste it into a chat.
- [ ] Create the Firebase project, put it on the pay-as-you-go plan with a budget alert, and run `infra/setup-artwork-collector.sh` in Cloud Shell.
- [ ] Android app: start App Distribution in the Firebase console, add yourself as a tester, and back up the signing key with `infra/backup-signing-key-artwork-collector.sh`. No test version is sent before the backup is checked.
- [ ] Android app: register the app's package name for Android developer verification, which starts in January 2027.

## Open work

- [ ] Android app: after the owner has run `infra/setup-artwork-collector.sh`, add a last job to `.github/workflows/android.yml` that signs the build and sends it through App Distribution.
- [ ] Android app: enter the bucket's name in `android/app/src/main/kotlin/.../data/Place.kt` once it exists.
- [ ] Move the web app to Firebase Hosting, reading from the bucket. Once the owner has seen it work: make the repository private, then add the high quality pictures.
- [ ] After the first works are in Gallery or Hidden, compare those screens with the design, which shows sample works because both are still empty.
- [ ] Design, Icon page: draw the iPhone icon. Offered to the owner, no answer yet.
- [ ] Design, Tablet page: draw an artist's Gallery, search, sorting and filters, empty pages, loading and errors, and landscape. Offered to the owner, no answer yet.
- [ ] Try the site in Safari on an iPhone. The tests run in Chromium only.
- [ ] Eduard Stiegel has no research file, because his list was lost. Make a new one before looking for more of his works.
- [ ] Add Google sign-in that lets in only the owner's account, in the web app and the Android app. The owner decided on 2026-12-26 to build it later, not now.
- [ ] After sign-in exists, fetch the 79 pictures without a confirmed open licence (`source.approved`) in high quality too. Until then they stay 500 px thumbnails.

## Ideas

- More works by artists already in the app, up to 50 at a time. Good candidates that just missed the first 100 are noted for Church, Grimshaw, Turner and Klever.
- More artists, and other kinds of art than painting.
