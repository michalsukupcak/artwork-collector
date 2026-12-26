# Specification

What the Artwork Collector app does and how it looks (agreed 2026-12-14). How it's built is in `claude/architecture.md`: record fields, page addresses, picture files and sizes, reuse terms and limits. Each fact lives in only one of the two docs, and the other points to it. Decisions and their reasons are in `docs/decisions.md`, open work is in `docs/todo.md`, and loose ends per artist are in `claude/history.md`. Step-by-step instructions for Claude are in `claude/procedures/`.

**The app:** "Artwork Collector", https://michalsukupcak.github.io/artwork-collector/ (a public website since 2026-12-22; before that, a Claude artifact).

## Principles
- A personal app for browsing artworks by favorite artists. Painters for now; more artists and kinds of art may come later.
- **The app is read-only.** Claude makes every change (adding artists, adding works, moving works to Gallery) when the owner asks in chat.
- **Only artists the owner has started get paintings.** An artist can be on the home page with only basic details until then. All 14 artists have been started (the Artists table below).
- **The design comes first.** The design canvas shows every screen, and every visible change is proposed and approved there before it is built. See "Design" below.
- **Work happens in separate chats.** Building the app, design, adding each new artist and each Gallery request get their own chats. See "Working across chats" below.
- **Every page can be bookmarked.** Each page has its own address (the list is in `claude/architecture.md`).

## Home page
- **Artist grid.** Each card shows a cover artwork, name, birth–death years, nationality, one or more movements, and counts of works in Browsing and Gallery.
- **Sort and group** by birth year (default), surname, movement or nationality.
- **All Gallery works:** a separate page with every Gallery work across all artists. Sort by year (default), title or artist, and filter by artist.
- **Search** across artist names and artwork titles, in English and in the original language. The / key jumps to the search box, and Esc clears it.
- The chosen sorting, here and in the sort menus, is remembered in the browser.
- **Timeline** (changed 2026-12-15), in two levels:
  - **All artists:** only lifespans, as bars on a shared axis. Artists with works get a highlighted bar and a work count. Each year with at least one work is lit up inside the bar ("Inlay", chosen 2026-12-15 from three proposals on the design canvas), so the bar shows when the artist was active. Nothing sticks out of the bar. There is one lit year however many works it has, placed by each work's sort year, and back-to-back years join into one block. Hidden works and works without a year are left out, and the marks can't be clicked. Each row opens that artist's timeline.
  - **One artist** (changed 2026-12-15): their works as dots by year inside their lifespan (filled for Gallery, outlined for Browsing only; Hidden works and works without a year are left out). On desktop and tablets the years run across; on phones they run down the page, with dots side by side. Nothing is chosen when the page opens.
    - Choosing a dot opens a preview card next to it, below the dot unless there's no room on screen. It shows the picture on top (fixed height, placeholder background, whole painting), then the title, original title, and year · subject · status. Below that are Open (full-screen viewer), previous and next buttons with "8 of 24", and the arrow keys also step through the works in order. A second click on the dot, a click elsewhere or Esc closes it.
    - Below the chart: the artist's Life and Style text and links, as on the artist page (shown in full).

## Artist page
- **Header:** name, dates, nationality, movements, and a two-paragraph summary (life, then style), with links to read more.
- **Three modes, Browsing, Gallery and Hidden**, each with:
  - filter by subject
  - sort by year (default, oldest first) or by title

### Browsing
- Up to **100 of the artist's most popular, best-known paintings**: the good stuff, not everything. Fewer is fine when an artist has fewer famous works.
- **More works later** (added 2026-12-15): asking Claude to research an artist who is already in the app adds up to **50 more**, the next best-known paintings not yet in the app. Works in Hidden are never added again.
- **Paintings only.** No watercolours, prints or drawings, for any artist, and no detail crops. Separate versions of the same subject are listed separately. Works labelled "attributed to" are included and marked; "follower of", "circle of" and "style of" works are left out.
- **Image:** a thumbnail of the whole painting.
- **Photo credit** (added 2026-12-22): when the photograph has a Creative Commons licence, the viewer names the photographer and links the licence.
- **Light details:** English title, original title (if different, in its original script, e.g. Cyrillic), year, subject, source.
- **Opening and selecting works** (changed 2026-12-15): clicking a work opens it in the full-screen viewer, at thumbnail size with its light details. In the grid, only ticking the round checkbox in its top-right corner (moved from the top left 2026-12-17) selects it. In the viewer, the Select button at the top, or the S key, does the same, and shows how many works are selected (added 2026-12-15). A panel at the bottom of the page lists the selection as a ready-made request to Claude, with a Copy button. The panel offers two requests (added 2026-12-15): **Move to Gallery**, the first and default, to download the works in high resolution, and **Hide**. The owner pastes the request into a new chat. The selection and the choice of request last only while the page is open, so the app stays read-only. The site is public, but a copied request does nothing until the owner pastes it into a chat.
- **Request texts** (the procedures rely on these formats; changed 2026-12-15 to name the procedure doc). Requests copied earlier that name an older doc or skill, such as `(artwork-image-download)`, still work:
  ```
  Artwork Collector: move to Gallery (follow claude/procedures/add-artwork-to-gallery.md)
  - john-martin/the-deluge | The Deluge (1834)
  - john-martin/the-bard | The Bard (1817)
  ```
  ```
  Artwork Collector: hide (follow claude/procedures/hide-artwork.md)
  - john-martin/the-deluge | The Deluge (1834)
  ```
- Works already in Gallery show an **"In Gallery"** badge and can't be selected again.

### Gallery
- The works the owner picked from Browsing.
- **Image:** a high-resolution display image for the viewer. The Browsing thumbnail is reused in grids. The full-size original opens from the source link.
- **Full-screen viewer:** zoom (buttons, wheel, pinch, double-tap), pan, and previous/next by arrows or swiping. Keys: ← → to browse, + − to zoom, 0 to fit, I for details, S to select a Browsing work, Esc to close. Browsing works open in the same viewer.
- **Full details:** English title; original title (if different); year; style (defaults to the artist's movement, set only when it differs); subject; medium; dimensions; current location (museum or collection, or "private collection"); source.

### Hidden (added 2026-12-15)
- Works the owner doesn't like. They don't appear in Browsing, search, the timeline, the home page counts or as a cover.
- A hidden work keeps its details and the links to its source page and original image. Its pictures are removed from the site. Exactly what is kept and what is deleted is in `claude/architecture.md`.
- Listed as text cards with links to the source page and original image, with the same subject filter and sort as the other modes.
- Only Browsing works can be hidden (works in Gallery have no checkbox).
- Hiding also tells the Artist Research procedure "not this one": a hidden work is never added again.

## When there is nothing to show
- **Loading:** a loader, and after 10 seconds a note that the collection can't be reached yet. If it fails, the page says to try again later.
- **Slow connection** (added 2026-12-24): on a repeat visit, the saved collection shows first and updates itself when a newer one arrives.
- **Offline:** whatever has been seen before still opens (since 2026-12-22).
- **Picture didn't load** (added 2026-12-24): the viewer says so and offers Try again. In a grid, the card says so in place of the picture, and still opens and selects. A Gallery work shows its thumbnail if only the high-resolution picture fails.
- **Empty:** Gallery, Hidden, artists without works and searches without results each say so. Where a request to Claude would fill the page, they say how.
- **Unknown address:** "Artist not found" or "Work not found".

## Subjects
Every work has one subject. The list can grow: landscape, mountain, volcano (added 2026-12-21 for eruptions: Vesuvius by Volaire and Pether, Cotopaxi by Church; quiet volcanoes are mountain or landscape), marine, nocturne, winter, city view, architecture, biblical/apocalyptic, history, literary/mythological, portrait (added 2026-12-15 for Turner's Self-Portrait), interior, still life (both added 2026-12-15 for Grimshaw's Aesthetic interiors and early still lifes).

The fields of each artist and artwork record are under "Database layout" in `claude/architecture.md`.

## Artists
| Artist | Years | Status |
|---|---|---|
| **Pierre-Jacques Volaire** | 1729–1799 | **Browsing ready, 40 works** (2026-12-21). Added at the owner's request. Four works in Richmond (VMFA) and the Huntington left out: their sites refuse the workspace |
| **J. M. W. Turner** | 1775–1851 | **Browsing ready, 100 works** (2026-12-15) |
| **Joseph Rebell** | 1787–1828 | **Browsing ready, 39 works** (2026-12-21). *Vesuvius Eruption at Night* and *Wooded Landscape with Sunrise* (Belvedere) left out: no fetchable image |
| **John Martin** | 1789–1854 | **Browsing ready, 62 works** (2026-12-15) |
| **Sebastian Pether** | 1793–1844 | **Browsing ready, 33 works** (2026-12-16). Birth year changed from 1790 after checking parish records |
| **Ernst Ferdinand Oehme** | 1797–1855 | **Browsing ready, 29 works** (2026-12-21). Watercolours and ink versions left out |
| **James Francis Danby** | 1816–1875 | **Browsing ready, 23 works** (2026-12-15) |
| **Eduard Stiegel** | 1818–1879 | **Browsing ready, 6 works** (2026-12-18). Few photos of his work are online; the Kassel museums' landscapes could not be reached |
| **Frederic Edwin Church** | 1826–1900 | **Browsing ready, 100 works** (2026-12-21) |
| **Karl Heilmayer** | 1829–1908 | **Browsing ready, 14 works** (2026-12-16) |
| **John Atkinson Grimshaw** | 1836–1893 | **Browsing ready, 100 works** (2026-12-15) |
| **Ludwig Munthe** | 1841–1896 | **Browsing ready, 27 works** (2026-12-17). Two museum works left out because only black-and-white photos exist |
| **Heinrich Gogarten** | 1850–1911 | **Browsing ready, 59 works** (2026-12-15) |
| **Julius Sergius von Klever** | 1850–1924 | **Browsing ready, 100 works** (2026-12-16) |

All 14 are researched, with dates, nationality and movements checked: 732 works in Browsing, none in Gallery or Hidden yet (2026-12-22). Claude updates the Status column as artists are processed (details only → Browsing ready, with the number of works).

**Removed:** Willy Kriegel (1901–1966), at the owner's request on 2026-12-17. He had only basic details (no works or images), and his record was deleted. Don't add him back unless the owner asks.

**Removed:** Tivadar Csontváry Kosztka (1853–1919, Hungarian), at the owner's request on 2026-12-21. He also had only basic details, and his record was deleted. Don't add him back unless the owner asks.

## How works are added
1. **New artist:** Claude follows `claude/procedures/artist-research.md` to write the artist's profile and choose up to 100 paintings, then `claude/procedures/add-artwork-to-gallery.md` to add their Browsing thumbnails.
2. **More works for an artist already in the app:** the Artist Research procedure, run again, picks up to 50 more paintings that are not in the app in any mode, Hidden included, and the Add Artwork To Gallery procedure adds their thumbnails.
3. **Moving works to Gallery:** the owner ticks works in Browsing, keeps Move to Gallery, copies the request and pastes it into a chat in this project. Claude follows `claude/procedures/add-artwork-to-gallery.md` to fetch the high-resolution images, fill in all the details, and move the works to Gallery.
4. **Hiding works:** the owner ticks works in Browsing, chooses Hide, copies the request and pastes it into a chat in this project. Claude follows `claude/procedures/hide-artwork.md`.
5. **Image sources:** reputable art sites, first of all Wikimedia Commons. Claude picks the best available copy whose reuse terms allow a public site: highest resolution, faithful colour, the whole painting without its frame. The reuse rules are in `claude/architecture.md`.
6. **Downloading:** Claude fetches the images itself, so the owner never has to save anything. A work Claude can't fetch, or whose photo can't be reused, is reported.

## Design
**Direction: Lumen** (chosen 2026-12-14). The design canvas is "Artwork Collector - Design" (https://claude.ai/artifact/2ExBRRjy1NWLi7wrasrQaE).
- **Canvas rule** (the owner's, 2026-12-23): the pages "Design - Mobile", "Design - Tablet", "Design - Web" and "Icon" are the source of truth. The Design pages cover the app's screens, including empty and error states. Every visible change starts as a page "Proposal: [name]". After the owner approves it, it moves to the permanent pages, is built from them, and the Proposal is deleted.
- **Look:** near-black background (#0A0B0E), periwinkle accent (#DDE4FF fills, #B9C8FF lines and links), Figtree font, frosted-glass bars and panels, and a soft blurred glow taken from the painting on screen. There is one theme, dark, by the owner's decision. The canvas page "Icon" lists the colors with their values and uses, except hover effects, shadows and small variations of the white lines.
- **App icon** (changed 2026-12-17 to "Icon 6", chosen from seven options on the design canvas): a near-black rounded tile with a warm red glow and two tilted paintings, in the layout of the selected card on the cover. In front is a John Martin–style apocalyptic sky (fiery break in the clouds, lightning, jagged cliffs, a tiny city), outlined in periwinkle with a check badge. Behind it is a Turner-style golden sun vortex with a small sail. The same icon is used for the browser tab and the home-screen icon. Which files and sizes, and where each applies, is in `claude/architecture.md`.
- **Navigation:** Artists, Gallery, Timeline. On phones, a floating pill bar at the bottom. On desktop, a left side rail with a short note that the app is read-only.
- **Back button while scrolling** (added 2026-12-16): on an artist page (‹ Artists) and an artist's timeline (‹ Timeline), a floating copy of the back button slides in at the top left as soon as the reader scrolls up a little, so there's no need to scroll back to the top. It slides away on scrolling down, and stays hidden while the real button at the top of the page is on screen.
- **Desktop width (changed 2026-12-15):** no maximum width. Grids, the home page's artist cards and the timeline fill the window, with side padding. Grid columns stay about 225–280 px wide, so thumbnails stay sharp, and more columns are added as the window widens. The artist's life and style text keeps a readable width, and the cover painting sits at the right edge.
- **Home:** artists with works get a large photo card. Details-only artists show their initials and a lifespan bar.
- **Browsing:** masonry grid with paintings uncropped. The checkbox, or the "In Gallery" badge on Gallery works, sits in each painting's top-right corner. Selected works get a ring and a check. The selection panel floats at the bottom of the page.
- **Sort menus** (changed 2026-12-17): the sort control on the artist page and the Gallery page is a pill button that opens a menu in the app's own style (frosted panel, a check beside the current choice), not the browser's built-in list. It works with the mouse, touch and keyboard (arrow keys, Enter, Esc).
- **Legends** (changed 2026-12-17): the timeline legends ("In Gallery", "Browsing only"; "Years with works", "Details only") are plain dot-and-label items, not chips, so they line up with the buttons beside them.
- **Gallery viewer:** the painting on black with a glow. Details sit in a bottom sheet on phones and a side panel on desktop, which also shows keyboard shortcuts and a strip of the artist's Gallery works.
- **Timeline:** the lifespan bar grows into the artist's chart as it opens, and the preview card springs out of its dot.
- **Motion (added 2026-12-14):** Material 3 Expressive springs throughout. The artist card grows into the artist header, grids glide into their new order when sorted or filtered, selected works and pressed buttons change shape, and the Gallery viewer opens out of the thumbnail and flies back into it. Swiping follows the finger. All motion turns off when the device asks for reduced motion.

## Android app
A native app beside the web app, for phones and tablets, decided on 2026-12-26. It shows the same collection and is read-only too, with no sign-in yet. The design canvas has all its screens: on "Design - Mobile", in the lower part of "Design - Tablet" and on "Icon". The web app's phone screens are on "Design - Web".
- **Look:** Lumen's colors, font and icon on standard Material 3 components, dark only. No frosted glass, glow or changing shapes.
- **Motion:** what Android usually does, never a copy of the web app's. Pages slide in and Back reverses them, tabs fade, sheets slide up, and swiping follows the finger. It follows the phone's setting for turning animations off.
- **Same as on the web:** the three main pages, search, sorting, subject filters, Browsing, Gallery and Hidden, and the text of the requests.
- **Different from the web:** works are chosen by pressing and holding one, the request can be shared straight to a chat as well as copied, and an artist's timeline is a list by decade. No keyboard shortcuts, preview cards or legends.
- **Pictures:** small copies only in grids and lists. A painting opens in its largest copy; for Gallery works the original follows when someone zooms in far enough to need it. A painting with only a small copy says so.
- **Offline:** it opens with the saved collection, and on Wi-Fi it saves every small copy.

## Dropped or deferred
- Favorites: replaced by the Browsing → Gallery flow.
- Personal notes on works.
- Themed collections.
- Uploading from inside the app.
- Limiting who can change things.

## Working across chats
Each chat starts with an empty workspace. This repository carries everything between chats: the records and pictures (the source of truth), these docs, and the procedures in `claude/procedures/`. The design canvas is the one part kept elsewhere, with a backup copy in `design/`.
