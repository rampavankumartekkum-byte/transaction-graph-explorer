# Design

## 1. Overview

The application is a read-only Spring Boot REST API over a transaction graph stored in a JSON resource. The design favors simple, deterministic in-memory traversal because the assessment dataset is file-based and the required operations are graph lookups and traversals.

The main layers are:

- `GraphNodeController` - HTTP/API boundary.
- `GraphNodeService` - graph traversal, validation, filtering, and aggregation logic.
- `GraphNodeRepository` - loads the JSON dataset and provides indexed node/child lookups.
- DTOs - keep API responses separate from the internal graph model.
- Exception classes and `GlobalExceptionHandler` - consistent error responses.

## 2. Data loading

The source data is `src/main/resources/transactions-graph-nodes.json`.

`GraphNodeRepository.loadData()` runs once at startup using `@PostConstruct`:

1. Opens the classpath JSON resource.
2. Deserializes it into `NodeDataset`.
3. Normalizes a null transaction list to an empty list.
4. Builds `nodeById`, a `Map<String, GraphNode>` for O(1)-average node lookup.
5. Builds `childrenByParentId`, a `Map<String, List<GraphNode>>` for O(1)-average parent-to-direct-children lookup.

The loaded maps are kept in memory for the lifetime of the application. The API does not mutate the dataset.

## 3. Level calculation

A root is a node with no `parentId`, or a node whose referenced parent does not exist in the dataset. A root has level `0`.

For a normal node, `calculateLevel()` repeatedly follows `parentId` until the root is reached. Each successful parent step increments the level by one.

Example:

```text
N1 (root)          level 0
└── N2             level 1
    └── N4         level 2
```

A `visited` set is used during traversal. If the current node is encountered again, a cycle is present and `CycleDetectedException` is raised.

If a referenced parent is missing, traversal stops and the node is treated as an orphan with effective level `0`.

## 4. Parent chain

`buildParentChain()` follows the requested node's `parentId` repeatedly until it reaches a root or a missing parent.

Parents are first collected from the requested node upward, then reversed so the API returns them in natural hierarchy order:

```text
root -> ... -> immediate parent
```

For a node `N4` in `N1 -> N2 -> N4`, the parent chain is:

```text
[N1, N2]
```

A visited set prevents infinite traversal. A missing parent causes the method to return the chain accumulated so far according to the current orphan handling rule.

## 5. Children

The repository's `childrenByParentId` index provides direct children without scanning every node.

The `children` field in `GraphNodeResponse` therefore contains only immediate children.

For deeper exploration, `buildChildrenTree()` recursively traverses children up to the requested `maxDepth`. It uses a path-style visited set: a child is marked while traversing its branch and removed after that branch completes. This prevents cycles while allowing the same node to appear in separate non-cyclic branches if the data model ever permits shared references.

## 6. `maxDepth`

`maxDepth` defaults to `1` and is constrained to `0..10`.

- `0` means no nested child tree is requested.
- `1` keeps the nested tree empty in the current response contract.
- Values greater than `1` build the nested `childrenTree` to the requested depth.

The hard upper bound prevents unbounded recursive requests and keeps the endpoint predictable.

## 7. Orphans

An orphan is a node whose `parentId` is non-null but does not reference a node present in the dataset.

The implementation deliberately handles this without failing the whole dataset:

- `isRoot()` returns true when the parent is missing.
- `calculateLevel()` returns level `0` when the parent lookup fails.
- `buildParentChain()` stops when it cannot resolve the parent.

This makes the API usable with imperfect source data while keeping the behavior deterministic.

## 8. Cycles

A cycle can cause naive parent or child traversal to loop forever. The implementation detects cycles using `HashSet<String>` visited-node tracking.

Cycle detection is applied to:

- level calculation
- parent-chain traversal
- nested child traversal
- aggregate traversal

When a repeated node is detected, `CycleDetectedException` is thrown and converted by `GlobalExceptionHandler` into a structured error response.

## 9. Transaction filtering

`GET /api/graph/nodes/{id}/children-transactions` iterates over direct children and filters each child's transactions by:

- `minAmount` - inclusive lower bound
- `maxAmount` - inclusive upper bound
- `txnType` - case-insensitive exact match

Filtering is performed after the graph relationship has been resolved, so the response remains grouped by direct child node.

## 10. Aggregation

`buildAggregates()` performs breadth-first traversal from the requested node through its reachable descendants.

For each level it accumulates:

- number of nodes
- number of transactions
- sum of transaction amounts

A `visited` set prevents repeated traversal and detects cycles. The result is returned as `aggregatesByLevel`.

## 11. Complexity

Let `V` be the number of reachable nodes and `E` the number of parent-child edges.

- Node lookup: O(1) average using `nodeById`.
- Direct-child lookup: O(1) average to find the indexed child list, plus O(k) to return `k` children.
- Parent-chain traversal: O(h), where `h` is the ancestor depth.
- Child-tree traversal: O(V + E) over the requested reachable portion of the graph.
- Aggregate traversal: O(V + E) over the reachable subtree, plus transaction processing.

The JSON is loaded once, avoiding repeated parsing on each request.

## 12. Scaling considerations

The current in-memory design is appropriate for a small assessment dataset and keeps the implementation easy to understand and deterministic.

For a significantly larger or frequently changing dataset, I would move graph data into persistent storage and avoid loading the complete graph into every application instance. A relational model could index `node_id` and `parent_id`, while a document/object store could hold transaction details if appropriate.

For high-read workloads, I would consider:

- precomputed node metadata and levels
- cached node/child lookups
- pagination for large transaction lists
- bounded traversal and request limits
- asynchronous refresh of graph snapshots
- horizontal scaling with a shared data source rather than per-instance mutable state

For very large graphs, specialized graph storage or precomputed adjacency/ancestor structures could reduce repeated traversal costs.

## 13. Trade-offs

### In-memory maps vs database

In-memory maps provide very fast lookups and a small implementation surface, but they require the full dataset to fit in each application instance and require a reload when source data changes.

### Recursive child traversal vs precomputed descendants

Recursive traversal is simpler and naturally respects `maxDepth`. Precomputing all descendants could improve repeated deep queries but would increase memory use and complicate refresh behavior.

### Fail-fast cycle handling

Returning an explicit cycle error is safer than silently producing incomplete graph results because cycles violate the expected tree-like traversal assumption and could otherwise hide bad source data.

## 14. Future extensions

Potential extensions include:

- pagination for transaction results
- sorting/filtering on more transaction fields
- graph snapshot versioning
- configurable maximum traversal depth
- metrics for traversal time and graph size
- persistence and incremental data refresh
- integration tests covering the HTTP layer and JSON dataset
