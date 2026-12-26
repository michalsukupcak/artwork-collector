# Decisions

Important decisions and why they were made, newest first. Old ones are never edited, only marked as replaced. "The owner's choice" means that the owner was asked, and the reason doesn't matter for later work.

## 2026-12-26: The Android app's package name is `sk.sukupcak.artworkcollector`

- **Why:** The owner chose it. It can never change, because phones would treat a renamed app as a different one.
- **Rejected:** `io.github.michalsukupcak.artworkcollector`, the name of the first Android app.
- **Status:** valid

## 2026-12-26: The Android app is native and behaves like an Android app

- **Why:** The owner wants it beside the web app, but copying the web app's animations went badly the first time. It uses Material 3 components and Android's usual navigation and motion, and keeps only the colors, font and icon. An artist's timeline is a list by decade, because dots on a chart are too small for a finger. The owner approved all 60 screens.
- **Rejected:** Frosted glass, the glow from the painting, shapes that change, cards that grow into pages, and extras from the web app. A web page inside an app.
- **Status:** valid

## 2026-12-26: The apps read the collection and its pictures from a Firebase bucket

- **Why:** The owner wants high quality pictures and an Android app beside the web app, and storage is no longer a limit. Both apps stay read-only. The web app moves to Firebase Hosting and the repository becomes private. The GitHub Pages site stays until the owner can use the new one.
- **Rejected:** An app for other people, each with their own collection. Google sign-in is built later, so until then anyone with the address can open the collection. The pictures without a confirmed open licence stay small until sign-in exists.
- **Status:** valid

## 2026-12-26: Pictures are as large as can be found, up to 2560 px, and Gallery keeps the original file

- **Why:** The owner wants to get rid of low resolution previews, and storage is no longer a limit. The viewer shows up to 2560 px for every work, grids show copies made from it at 800 px, and Gallery works also keep the largest file found, unchanged. Works whose best copy is under 1200 px stay in the collection and are marked `lowRes`.
- **Rejected:** Full-size pictures in the grids, because they would make scrolling slow. Removing paintings that have no better copy.
- **Status:** valid from the move to Firebase; the GitHub Pages site keeps the 500 px thumbnails until then

## 2026-12-24: The app has a dark theme only

- **Why:** It looks cooler and fits the art world better.
- **Rejected:** A light theme, which the owner's general rules for apps ask for unless they say otherwise.
- **Status:** valid

## 2026-12-24: The repository holds the project's memory, and documents alone don't publish the site

- **Why:** Another model, account or person has to be able to carry on. Chats, Claude's memory and the design artifact belong to one account. The publishing workflow now runs only for changes to the app, the collection, the scripts, the tests or itself, so that updating documents doesn't start a build.
- **Rejected:** Saving conversations, because they hold outdated ideas and personal details.
- **Status:** valid

## 2026-12-23: Nothing is published until the tests of the app and the records pass

- **Why:** In a trial, the old checks passed on a copy of the app that couldn't start, and on one with a painting deleted.
- **Rejected:** Nothing else was discussed. Accepted limit: the tests run in Chromium only, so a fault specific to Safari wouldn't be caught.
- **Status:** valid

## 2026-12-23: A repeat visit shows the saved collection first, then updates it

- **Why:** On a slow connection a repeat visit took 16 seconds to show anything, and now takes about one.
- **Rejected:** Waiting for the network first, as before. Accepted limit: after a change is published, a slow connection may show the previous version once.
- **Status:** valid

## 2026-12-23: The app loads nothing from other sites

- **Why:** Hosting the fonts in the project means that opening the site no longer contacts Google, and a content security policy blocks every script that isn't the app's own.
- **Rejected:** Loading the fonts from Google Fonts, as before.
- **Status:** valid

## 2026-12-23: Pull requests are merged with Rebase & Merge, without waiting for the owner

- **Why:** The owner doesn't want to be waited for. Visible design changes still need an approved Proposal first.
- **Rejected:** Merge commits, and asking for approval of each pull request.
- **Status:** valid

## 2026-12-23: The design artifact is the source of truth for how the app looks

- **Why:** It is the owner's rule for all their apps: the design shows every screen and state, and every visible change is approved there before it is built.
- **Rejected:** The earlier rule that the published app wins over the design. Early ideas and unused options aren't kept in the artifact.
- **Status:** valid

## 2026-12-22: Web app only, no Android app

- **Why:** The owner's choice. The owner tried a web-based and a native Android app, then had everything made for them deleted the same day. The site can be added to a phone's home screen.
- **Rejected:** Both Android versions.
- **Status:** replaced on 2026-12-26 by "The Android app is native and behaves like an Android app"

## 2026-12-22: 79 thumbnails without a confirmed open licence are published

- **Why:** The owner's choice. The owner chose it after being told that some sources set conditions this doesn't meet. It covers only those 79 thumbnails, not new works or Gallery pictures. The README invites rights holders to ask for removal.
- **Rejected:** Looking for free copies on Wikimedia Commons first, and leaving the 79 pictures out.
- **Status:** valid

## 2026-12-22: The app lives in a public GitHub repository and on GitHub Pages

- **Why:** The owner wanted to host it from GitHub. It suits a read-only app and is free for a public repository.
- **Rejected:** A private repository, because publishing from one needs a paid GitHub plan. Keeping the Claude artifact alongside: the site replaced it, and it was deleted.
- **Status:** valid

## 2026-12-21: Tivadar Csontváry Kosztka is not in the collection

- **Why:** The owner's choice. Removed at the owner's request, and Pierre-Jacques Volaire was added instead. Don't add him back unless the owner asks.
- **Rejected:** Nothing else was discussed.
- **Status:** valid

## 2026-12-17: Willy Kriegel is not in the collection

- **Why:** The owner's choice. Removed at the owner's request. Don't add him back unless the owner asks.
- **Rejected:** Nothing else was discussed.
- **Status:** valid

## 2026-12-17: The app icon is "Icon 6"

- **Why:** It combines the two ideas the owner liked: the apocalyptic sky in front, the Turner sun behind, in the layout of the first icon.
- **Rejected:** The first icon, and five others: Nocturne, Turner sun, Fan of paintings, Gallery wall, Apocalypse.
- **Status:** valid

## 2026-12-15: The procedures live in this project, not in the owner's account

- **Why:** They should belong to this project only, so the app's copied requests name a file in `claude/procedures/`.
- **Rejected:** Skills in the owner's Claude account, as before.
- **Status:** valid

## 2026-12-15: Claude fetches pictures itself and never asks the owner to save files

- **Why:** The save dialogs failed several times and were very annoying.
- **Rejected:** Packing pictures in the browser into an archive that the owner saves. A work that can't be fetched is left out and reported.
- **Status:** valid

## 2026-12-15: Specification and architecture stay two documents

- **Why:** The overlap was the problem, so it was removed: each fact is in only one of them.
- **Rejected:** Merging them.
- **Status:** valid

## 2026-12-15: The timeline shows years with works as "Inlay" marks

- **Why:** The first version's thin lines looked aggressive, and the owner wanted something calmer.
- **Rejected:** Thin lines, "Beads" and "Dot lane".
- **Status:** valid

## 2026-12-15: Disliked works are hidden, not deleted

- **Why:** A hidden work keeps its details and links, so research never suggests it again. Its pictures are removed.
- **Rejected:** Nothing else was discussed.
- **Status:** valid

## 2026-12-15: Thumbnails are 500 px on the long side, WebP quality 82

- **Why:** The owner's choice. Accepted limit: tall pictures look a little soft on high-density screens.
- **Rejected:** Sizing by width (640 px), which was suggested and not adopted.
- **Status:** replaced on 2026-12-26 by "Pictures are as large as can be found"

## 2026-12-14: The look is "Lumen", dark

- **Why:** The owner asked for a modern, dark look that works on phones, and found Lumen the best of three. It is near-black with frosted glass and a glow taken from the painting. There is no light theme.
- **Rejected:** "Atelier", warm and editorial, and "Expressive", full Material 3 Expressive.
- **Status:** valid

## 2026-12-14: Works are in Browsing or Gallery, and there are no favourites

- **Why:** Browsing holds small thumbnails of many works. High-resolution pictures are fetched only for the works the owner picks.
- **Rejected:** Marking favourites with a heart.
- **Status:** valid

## 2026-12-14: Browsing holds paintings only, at most 100 per artist to start with

- **Why:** It should be the good, best-known work, not everything. Asking for more of an artist later adds up to 50.
- **Rejected:** The first limit of 200. Watercolours, prints and drawings.
- **Status:** valid

## 2026-12-14: The app is read-only

- **Why:** What could be set up at the time was limited. It was in the owner's first description of the app. The owner copies a request into a chat, and Claude makes the change.
- **Rejected:** Uploading from inside the app, and personal notes on works.
- **Status:** valid
