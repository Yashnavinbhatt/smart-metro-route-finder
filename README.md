# Smart Metro Route Finder

A desktop app that finds the best route between metro stations. Built in Java as a data structures project, with a modern Swing UI (FlatLaf, light and dark themes).

![App screenshot](docs/screenshot.png)

## Features

- **Fastest route** using Dijkstra's algorithm with an interchange penalty
- **Fewest stops** using BFS
- **Fewest interchanges** using Dijkstra with a high change penalty
- **Fare and travel time** for every route
- **Closed stations**: routes automatically detour around them
- **Data-driven**: the network lives in CSV files, so no Java is needed to add a city

## Data structures and algorithms

| Concept | Where it is used |
|---|---|
| Graph (adjacency list) | `MetroGraph`: stations are nodes, tracks are edges |
| HashMap | Station lookup by name or id |
| Queue (ArrayDeque) | BFS for fewest stops |
| Priority queue (min-heap) | Dijkstra's algorithm |
| Set | Visited stations and closed stations |
| Linked list / parent map | Rebuilding the path |

Dijkstra's state is (station, line), which makes the interchange penalty work correctly. Complexity: O((V + E) log V).

## Requirements

- JDK 21 or newer
- VS Code with the "Extension Pack for Java" (or any Java IDE)

## Run it

Clone the repository:

```
git clone https://github.com/Yashnavinbhatt/smart-metro-route-finder.git
```

Or click **Code, then Download ZIP** on GitHub and unzip it. Then:

1. Open the folder in VS Code.
2. Wait for the Java extension to load the Maven project and download dependencies.
3. Open `src/main/java/metro/MetroApp.java` and click **Run** above `main`.

To run the tests, open the Testing panel in VS Code and run all tests.

## Add or change a network

Edit the files in `data/`.

`stations.csv`
```
id,name
1,Central
2,Park Street
```

`connections.csv` (each row is a two-way track)
```
from,to,line,minutes
1,2,Red,3
```

- `from` and `to` are station ids.
- A station that appears on more than one line becomes an interchange automatically.
- Line colours for Red, Blue, Green and Yellow are set in `MetroApp.java`. Other line names get an automatic colour.

## Project structure

```
data/                    network CSV files
docs/                    screenshots
src/main/java/metro/     source code
src/test/java/metro/     JUnit tests
```

## Contributing

Contributions are welcome. See [CONTRIBUTING.md](CONTRIBUTING.md). Look for issues labelled **good first issue**.

## Author

Yash Bhatt ([@Yashnavinbhatt](https://github.com/Yashnavinbhatt))

## License

MIT. See [LICENSE](LICENSE).