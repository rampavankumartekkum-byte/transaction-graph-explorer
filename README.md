# Transaction Graph Node Explorer

A Spring Boot REST API for exploring a transaction graph. The application loads a graph of nodes and their transactions from a classpath JSON file and exposes node details, parent/child relationships, nested children, transaction filtering, and level-based aggregates.

## Tech stack

- Java 17
- Spring Boot 4.1.1
- Maven
- Spring Web MVC
- JUnit 5 / Spring Boot test support / Mockito

## Prerequisites

- JDK 17 or later
- Internet access for the first Maven dependency download (unless dependencies are already cached locally)

## Run locally

On Windows:

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd spring-boot:run
```

On macOS/Linux:

```bash
./mvnw clean test
./mvnw spring-boot:run
```

The application starts on Spring Boot's default HTTP port `8080`.

## Data source

The graph is loaded at application startup from:

```text
src/main/resources/transactions-graph-nodes.json
```

`GraphNodeRepository` loads the JSON once during `@PostConstruct` and builds in-memory indexes for node lookup and parent-to-children lookup.

## API

### Get a node

```http
GET /api/graph/nodes/{id}
```

Optional query parameter:

```text
maxDepth
```

`maxDepth` defaults to `1` and is allowed from `0` through `10`.

Example:

```bash
curl "http://localhost:8080/api/graph/nodes/N1"
```

Example with nested children:

```bash
curl "http://localhost:8080/api/graph/nodes/N1?maxDepth=2"
```

The response includes:

- `node` - the requested node summary
- `parentChain` - ancestors ordered from root toward the requested node
- `children` - direct children only
- `transactions` - transactions belonging to the requested node
- `nextLevelTransactions` - transactions belonging to direct children
- `childrenTree` - nested child tree up to `maxDepth` when `maxDepth > 1`
- `aggregatesByLevel` - node/transaction/amount aggregates for the reachable subtree

### Get direct children's transactions

```http
GET /api/graph/nodes/{id}/children-transactions
```

Optional query parameters:

```text
minAmount
maxAmount
txnType
```

Example:

```bash
curl "http://localhost:8080/api/graph/nodes/N1/children-transactions?minAmount=1000&maxAmount=5000&txnType=TRANSFER"
```

`txnType` matching is case-insensitive. Amount filters are inclusive.

## Error responses

### Node not found

A missing node returns HTTP `404` with an error payload containing `NODE_NOT_FOUND`.

### Invalid max depth

A negative `maxDepth` or a value greater than `10` returns HTTP `400` with `INVALID_MAX_DEPTH`.

### Cycle detected

If traversal encounters a graph cycle, the application detects it with a visited-node set and returns HTTP `500` with `GRAPH_CYCLE_DETECTED` rather than recursing indefinitely.

## Testing

Run all tests with:

```bash
./mvnw clean test
```

or on Windows:

```powershell
.\mvnw.cmd clean test
```

The service tests cover root/child levels, parent chains, direct children, leaf detection, missing nodes, invalid depth, nested children, and cycle detection.

## Assumptions

- The JSON dataset is small enough for in-memory processing for this exercise.
- A node with no `parentId` is a root.
- A node whose `parentId` does not exist is treated as an orphan/root for level and root checks; parent-chain traversal returns an empty chain when the missing parent is encountered.
- `children` means direct children, while `childrenTree` is used for deeper traversal.
- `maxDepth` is bounded to protect the recursive traversal from unbounded requests.
- The current implementation treats a graph cycle as an application error and stops traversal when a repeated node is detected.

## Design

See [DESIGN.md](DESIGN.md) for the data-loading strategy, graph traversal algorithms, orphan/cycle handling, complexity, and scaling considerations.
