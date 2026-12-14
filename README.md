# COMP301 – gRPC Product Service

| | |
|---|---|
| **Course / assignment** | COMP301 Software Architectures – Building a gRPC-Based Product Service |
| **Student** | Kaan Demir – 20232905059 |
| **Host / port** | `localhost:9090` |

A standalone gRPC Product Service (server) and a Java client that communicate over a Protocol Buffers contract. The service uses an in-memory repository; no database, Spring Boot or Docker is required.

## Prerequisites

- JDK 21 (tested with Eclipse Temurin 21.0.13)
- Maven 3.9.x (tested with Apache Maven 3.9.16)

Check the installation:

```bash
java -version
mvn -version
```

## Technology baseline

- gRPC Java `1.86.0`
- Protocol Buffers Java / `protoc` `3.25.9`
- `protobuf-maven-plugin` `0.6.1`
- `os-maven-plugin` `1.7.1`

Versions are pinned in `pom.xml`. Generated sources are written to `target/generated-sources/` and are not committed.

## Project structure

```
src/main/proto/product.proto                                   Protobuf contract
src/main/java/com/example/product/repository/ProductRepository.java   In-memory data (8 products)
src/main/java/com/example/product/server/ProductServiceImpl.java      RPC implementations
src/main/java/com/example/product/server/ProductServer.java           gRPC server on port 9090
src/main/java/com/example/product/client/ProductClient.java           Client and tests
```

## Build

Run from the project root (the folder that contains `pom.xml`):

```bash
mvn clean compile
```

## Run

Open two terminals in the project root.

**Terminal 1 – server**

```bash
mvn exec:java -Dexec.mainClass="com.example.product.server.ProductServer"
```

Expected: `[server] ProductService started on localhost:9090`. Stop with `Ctrl+C` (a shutdown hook stops the server gracefully).

**Terminal 2 – client**

```bash
mvn exec:java -Dexec.mainClass="com.example.product.client.ProductClient"
```

> **Windows PowerShell:** wrap each `-D` argument in quotes, e.g.
> `mvn exec:java "-Dexec.mainClass=com.example.product.server.ProductServer"`.
> In Command Prompt (cmd) the commands above work as written.

**IntelliJ IDEA:** open the project as a Maven project, run Maven `clean` and `compile`, then run `ProductServer.main()` and afterwards `ProductClient.main()` with the green ▶ icon.

### Deadline test (Task 4.3)

The client calls `GetAvailableProducts` with `withDeadlineAfter(2, TimeUnit.SECONDS)`. To test expiration, start the server with a 3-second artificial delay on that operation:

```bash
mvn exec:java -Dexec.mainClass="com.example.product.server.ProductServer" -Dproduct.delayMs=3000
```

(In IntelliJ: *Edit Configurations → ProductServer → Modify options → Add VM options →* `-Dproduct.delayMs=3000`.)

The client then prints `DEADLINE_EXCEEDED: server did not answer within 2 seconds.`
Without `-Dproduct.delayMs` the delay is 0, so the normal demonstration runs without any artificial delay.

## Protobuf contract

| Message | Fields |
|---|---|
| `Product` | `int32 product_id = 1`, `string name = 2`, `string description = 3`, `double price = 4`, `bool available = 5`, `string category = 6`, `float rating = 7` |
| `ProductRequest` | `int32 product_id = 1` |
| `ProductListRequest` | *(empty)* |
| `ProductListResponse` | `repeated Product products = 1` |

| RPC | Type | Request → Response |
|---|---|---|
| `GetProduct` | Unary | `ProductRequest` → `Product` |
| `GetAvailableProducts` | Unary | `ProductListRequest` → `ProductListResponse` |
| `StreamProducts` | Server streaming | `ProductListRequest` → `stream Product` |

## Sample data

8 products across Electronics, Books, Home and Accessories.
Available: IDs 1, 2, 3, 6, 8 — Unavailable: IDs 4, 5, 7.

## Implemented features

- **Unary RPC:** `GetProduct` for IDs 1, 2 and 3; `GetAvailableProducts` returns only the 5 available products in one response.
- **Error handling:** unknown ID 999 returns `NOT_FOUND`; the client catches `StatusRuntimeException` and verifies the status code.
- **Deadline:** 2-second deadline on `GetAvailableProducts`; `DEADLINE_EXCEEDED` is handled (see *Deadline test*).
- **Server streaming:** `StreamProducts` sends available products one by one with `onNext()`, then `onCompleted()`; failures are reported with `onError()`. The client uses the blocking stub's `Iterator` and prints each product as it arrives.
- **Graceful shutdown:** the client closes the channel in a `finally` block; the server stops via a shutdown hook.
- **Serialization:** `ProductRequest(productId = 150)` serialized with `toByteArray()` and parsed back with `parseFrom()`.
- **Schema evolution:** `float rating = 7` added to `Product` using the next unused field number; ratings are assigned to all sample products and displayed by the client.

## Serialization output (Task 5.1)

```
=== Protobuf serialization ===
Serialized bytes (hex): 08 96 01
Decoded productId: 150
Verified: round trip returned 150.
```

`08` = field number 1, wire type 0 (varint) → `(1 << 3) | 0`. `96 01` = 150 encoded as a varint.

## Sample client output

```
=== GetProduct (unary) ===
#1 Wireless Mouse               | Electronics  |   449.90 TL | available   | rating 4.4
#2 Mechanical Keyboard          | Electronics  |  1899.00 TL | available   | rating 4.7
#3 Clean Architecture           | Books        |   620.50 TL | available   | rating 4.6

=== GetAvailableProducts (unary) ===
Available product count: 5

=== NOT_FOUND handling ===
Received status: NOT_FOUND – Product with ID 999 was not found
Verified: server returned NOT_FOUND as expected.

=== Deadline (2 seconds) ===
Call finished within the deadline (5 products).

=== StreamProducts (server streaming) ===
[stream #1] #1 Wireless Mouse ...
[stream #5] #8 Leather Wallet ...
Stream completed. Received 5 products.
```

## Incomplete features

None.

## Useful Maven commands

```bash
mvn clean                 # Remove generated/compiled build output
mvn generate-sources      # Generate Protobuf and gRPC sources
mvn clean compile         # Generate sources and compile the application
mvn package               # Build the project JAR
```

## References

- [gRPC Java – official repository](https://github.com/grpc/grpc-java)
- [gRPC Java – generated code guide](https://grpc.io/docs/languages/java/generated-code/)
- [Protocol Buffers – proto3 language guide](https://protobuf.dev/programming-guides/proto3/)
