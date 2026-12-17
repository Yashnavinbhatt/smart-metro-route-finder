# Delhi NCR Metro • December 2021

Station names, sequence, branches and transfers were transcribed from Delhi Metro Rail Corporation (DMRC), *Metro Network in Delhi-NCR*, marked “As on Dec 2021” (supplied as delhimetro.pdf). The publisher printed on the map is [DMRC](https://www.delhimetrorail.com/). A public reference for the period is the [Economic Survey 2021–22, Delhi Metro network map](https://www.indiabudget.gov.in/budget2022-23/economicsurvey/doc/echapter.pdf#page=433).

The files cover operational corridors on that map, including Noida Aqua and Gurugram Rapid Metro. Later openings, planned lines and construction corridors are excluded. The Pink Line runs from Majlis Park to Shiv Vihar in this edition. Some historical names, such as HUDA City Centre, have since changed.

## Routing assumptions

- The map supplies no journey times. All minutes are synthetic for algorithm demonstrations. Most rail links take 2 minutes, Aqua links 3. Orange (Airport Express) uses 3, 5, 5, 3 and 4 minutes in order from New Delhi. Each walking link takes 10 minutes. These values should not be used for journey planning.
- Shared stations use a single ID. The map counts stops across lines, so its total differs from the 261 unique nodes. Names use simplified punctuation and sector prefixes to keep lookups unambiguous. IDs are local to this dataset.
- MetroGraph adds reverse edges automatically. Each link appears once per line. Both Blue and Pink serve the pair Anand Vihar ISBT and Karkarduma. Blue and Green branches keep their parent color, so a change of trains within one color is invisible. The Rapid loop is modeled bidirectionally because the loader cannot express one-way links.
- Two footbridges use the label Walk, between Noida Sector 52 and Noida Sector 51, and between Dhaula Kuan and Durgabai Deshmukh South Campus. The existing router treats Walk as a line and can charge a change penalty at both ends.
