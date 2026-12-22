# History

Why things are as they are, and loose ends per artist. The specification and architecture win where they disagree with this page.

## Timeline
- **2026-12-14:** specified, designed and built as a Claude artifact, with John Martin as proof of concept.
- **2026-12-15 to 2026-12-18:** nine more artists. Hidden, the two-level timeline and Icon 6 were added.
- **2026-12-21:** Rebell, Volaire, Oehme and Church added, and the "volcano" subject. Every artist has been started since.
- **2026-12-22:** moved to this repository and GitHub Pages, and the artifact was deleted. An Android app was built and removed the same day.

## Decisions
- **Browsing and Gallery** replaced favourites: small thumbnails of at most 100 works per artist, and high-resolution pictures only for the works the owner picks.
- **Hidden** keeps the details and links, so a disliked work is never suggested again.
- **Paintings only**, the most famous first. No watercolours.
- **A click opens a work;** only the checkbox selects it. The app never writes anything: the owner copies a request into a chat.
- **Design:** Lumen, chosen over Atelier and Expressive. Timeline marks: Inlay, over Beads and Dot lane. App icon: Icon 6, which combines two earlier ones.
- **Thumbnails** are 500 px on the long side, WebP quality 82. Sizing by width (640 px) was suggested and not adopted.
- **Spec and architecture stay two documents**, with no fact in both.
- **Willy Kriegel** (2026-12-17) **and Tivadar Csontváry Kosztka** (2026-12-21) were removed on purpose.
- **Sebastian Pether's birth year is 1793** (parish records), although museum labels say 1790.
- **79 thumbnails without a confirmed licence** are published by the owner's decision of 2026-12-22 ("Reuse terms" in `claude/architecture.md`).

## Loose ends per artist
Many museum photos are only 800–1200 px wide: fine in Browsing, soft in Gallery.

| Artist | Loose ends |
|---|---|
| John Martin | *Belshazzar's Feast* is Yale's half-size version. The Boston *Sadak* thumbnail is only 330×403. No usable image for Tate's *Fallen Angels Entering Pandemonium*, *The Court of God* and *The Fall of Babylon*. |
| J. M. W. Turner | Just outside the 100: *Interior at Petworth*, *Heidelberg*, *Undine*. |
| Heinrich Gogarten | *Dachau Landscape* (1882) and *The Höllental and the Zugspitze* are doubtful. His movements are Claude's reading; no source names one. |
| John Atkinson Grimshaw | About 40 good works just outside the 100. *Dulce Domum* and *Endymion on Mount Latmus* not checked. |
| James Francis Danby | Often confused with his father, Francis. Five Christie's pictures left out, as the site refuses scripts, including *Investigating the Derelict at Dusk*. |
| Sebastian Pether | Kept to catalogued works, as many pictures sold under his name are copies. Three Christie's lots skipped. |
| Karl Heilmayer | Several auction houses refuse scripts, including the one with his record lot. |
| Julius Sergius von Klever | Eight thumbnails come from 330 px copies: *Sunset* (1920), *House in a Park*, *Dandelions*, *Cemetery*, *Golden Autumn*, *Winter Landscape* (1903, Tallinn), *Forest Landscape* (1887) and (1902). Six small Estonian landscapes left for later. |
| Ludwig Munthe | *Winter Scenery* (Copenhagen) and *Winter* (Budapest) dropped: only black-and-white photos exist. Norwegian sources spell him "Ludvig". |
| Eduard Stiegel | The Kassel museums' town views couldn't be reached. His research list is lost, so there is no file for him in `collection/research/`. |
| Joseph Rebell | *Vesuvius Eruption at Night* (1822) and *Wooded Landscape with Sunrise* (1809) missing: the Belvedere site shows a human check. *Shipwreck* rests on a Commons title only. Two Chantilly pictures are titled by the place they show, not by the museum's title. |
| Pierre-Jacques Volaire | Missing: *Roman Palace Burning* (1767) and an *Eruption* (VMFA), *View of Naples in Moonlight* and *Shipwreck Scene* (Huntington), the monumental *Eruption* at Maisons-Laffitte, and three black-and-white and one very dark Stockholm picture. Three auction works rest on WikiArt titles only. |
| Ernst Ferdinand Oehme | *Mill in the Plauen Ground* (1830) has no fetchable picture, *Autumn Evening in the Great Enclosure* only a black-and-white photo. *The Gulf of Naples* (Weimar) has a reflection in its only photo. Three undated works have estimated sort years. |
| Frederic Edwin Church | Twelve works just outside the 100 and the studies left out are under `leftOut` in his research file. *Cayambe* (New York) is dated 1858 or 1862 by different sources. About 15 pictures are under 1000 px. *Donner Lake from the Summit*, in his Commons category, is by Bierstadt. |

Pether's three eruptions became "volcano" on 2026-12-21; his research file still shows their earlier subjects.
