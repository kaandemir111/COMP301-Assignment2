package com.example.product.client;

import com.example.product.Product;
import com.example.product.ProductListRequest;
import com.example.product.ProductListResponse;
import com.example.product.ProductRequest;
import com.example.product.ProductServiceGrpc;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;

import java.util.Iterator;
import java.util.concurrent.TimeUnit;

/**
 * gRPC client for the Product Service.
 * Connects to localhost:9090 and demonstrates unary calls, NOT_FOUND handling,
 * a two-second deadline, server-streaming consumption, Protobuf serialization
 * and graceful channel shutdown.
 */
public class ProductClient {

    public static final String HOST = "localhost";
    public static final int PORT = 9090;

    /** Product IDs that exist in the server's in-memory repository. */
    private static final int[] EXISTING_IDS = {1, 2, 3};

    /** A product ID that does not exist (used for the NOT_FOUND test). */
    private static final int UNKNOWN_ID = 999;

    public static void main(String[] args) throws Exception {
        ManagedChannel channel = ManagedChannelBuilder
                .forAddress(HOST, PORT)
                .usePlaintext()
                .build();

        try {
            ProductServiceGrpc.ProductServiceBlockingStub stub =
                    ProductServiceGrpc.newBlockingStub(channel);

            testGetProduct(stub);
            testGetAvailableProducts(stub);
            testNotFound(stub);
            testDeadline(stub);
            testStreamProducts(stub);
            testSerialization();
        } finally {
            // Task 4.1 – graceful shutdown
            channel.shutdown();
            if (!channel.awaitTermination(5, TimeUnit.SECONDS)) {
                channel.shutdownNow();
            }
            System.out.println("\nChannel closed.");
        }
    }

    // ---------------------------------------------------------------- Task 4.1

    private static void testGetProduct(ProductServiceGrpc.ProductServiceBlockingStub stub) {
        printHeader("GetProduct (unary)");
        for (int id : EXISTING_IDS) {
            ProductRequest request = ProductRequest.newBuilder().setProductId(id).build();
            Product product = stub.getProduct(request);
            printProduct(product);
        }
    }

    private static void testGetAvailableProducts(ProductServiceGrpc.ProductServiceBlockingStub stub) {
        printHeader("GetAvailableProducts (unary)");
        ProductListResponse response =
                stub.getAvailableProducts(ProductListRequest.newBuilder().build());
        System.out.println("Available product count: " + response.getProductsCount());
        for (Product product : response.getProductsList()) {
            printProduct(product);
        }
    }

    // ---------------------------------------------------------------- Task 4.2

    private static void testNotFound(ProductServiceGrpc.ProductServiceBlockingStub stub) {
        printHeader("NOT_FOUND handling");
        try {
            stub.getProduct(ProductRequest.newBuilder().setProductId(UNKNOWN_ID).build());
            System.out.println("Unexpected: product " + UNKNOWN_ID + " was found.");
        } catch (StatusRuntimeException e) {
            Status.Code code = e.getStatus().getCode();
            System.out.println("Received status: " + code
                    + " – " + e.getStatus().getDescription());
            if (code == Status.Code.NOT_FOUND) {
                System.out.println("Verified: server returned NOT_FOUND as expected.");
            } else {
                System.out.println("Unexpected status code: " + code);
            }
        }
    }

    // ---------------------------------------------------------------- Task 4.3

    private static void testDeadline(ProductServiceGrpc.ProductServiceBlockingStub stub) {
        printHeader("Deadline (2 seconds)");
        try {
            ProductListResponse response = stub
                    .withDeadlineAfter(2, TimeUnit.SECONDS)
                    .getAvailableProducts(ProductListRequest.newBuilder().build());
            System.out.println("Call finished within the deadline ("
                    + response.getProductsCount() + " products).");
        } catch (StatusRuntimeException e) {
            if (e.getStatus().getCode() == Status.Code.DEADLINE_EXCEEDED) {
                System.out.println("DEADLINE_EXCEEDED: server did not answer within 2 seconds.");
            } else {
                System.out.println("Call failed with status: " + e.getStatus());
            }
        }
    }

    // ---------------------------------------------------------------- Task 4.4

    private static void testStreamProducts(ProductServiceGrpc.ProductServiceBlockingStub stub) {
        printHeader("StreamProducts (server streaming)");
        try {
            Iterator<Product> stream = stub.streamProducts(ProductListRequest.newBuilder().build());
            int count = 0;
            // Each product is printed as soon as it arrives.
            while (stream.hasNext()) {
                Product product = stream.next();
                count++;
                System.out.print("[stream #" + count + "] ");
                printProduct(product);
            }
            System.out.println("Stream completed. Received " + count + " products.");
        } catch (StatusRuntimeException e) {
            System.out.println("Stream failed with status: " + e.getStatus());
        }
    }

    // ---------------------------------------------------------------- Task 5.1

    private static void testSerialization() throws Exception {
        printHeader("Protobuf serialization");
        ProductRequest request = ProductRequest.newBuilder()
                .setProductId(150)
                .build();

        byte[] data = request.toByteArray();
        System.out.print("Serialized bytes (hex): ");
        for (byte value : data) {
            System.out.printf("%02X ", value & 0xFF);
        }
        System.out.println();

        ProductRequest decoded = ProductRequest.parseFrom(data);
        System.out.println("Decoded productId: " + decoded.getProductId());
        System.out.println(decoded.getProductId() == 150
                ? "Verified: round trip returned 150."
                : "Mismatch: expected 150.");
    }

    // ---------------------------------------------------------------- Helpers

    private static void printProduct(Product p) {
        System.out.printf("#%d %-28s | %-12s | %8.2f TL | %-11s | rating %.1f%n   %s%n",
                p.getProductId(),
                p.getName(),
                p.getCategory(),
                p.getPrice(),
                p.getAvailable() ? "available" : "unavailable",
                p.getRating(),
                p.getDescription());
    }

    private static void printHeader(String title) {
        System.out.println("\n=== " + title + " ===");
    }
}
