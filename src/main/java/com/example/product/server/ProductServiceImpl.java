package com.example.product.server;

import com.example.product.Product;
import com.example.product.ProductListRequest;
import com.example.product.ProductListResponse;
import com.example.product.ProductRequest;
import com.example.product.ProductServiceGrpc;
import com.example.product.repository.ProductRepository;
import io.grpc.Status;
import io.grpc.stub.ServerCallStreamObserver;
import io.grpc.stub.StreamObserver;

import java.util.List;

/**
 * gRPC implementation of ProductService.
 *
 * Deadline test (Task 4.3): start the server with -Dproduct.delayMs=3000 to make
 * GetAvailableProducts wait 3 seconds before answering. Without the property the
 * delay is 0, so the normal demonstration runs without any artificial delay.
 */
public class ProductServiceImpl extends ProductServiceGrpc.ProductServiceImplBase {

    /** Artificial delay for GetAvailableProducts (ms). Disabled (0) by default. */
    private static final long ARTIFICIAL_DELAY_MS = Long.getLong("product.delayMs", 0L);

    /** Short pause between streamed products so the client visibly receives them one by one. */
    private static final long STREAM_INTERVAL_MS = 300L;

    private final ProductRepository repository;

    public ProductServiceImpl(ProductRepository repository) {
        this.repository = repository;
    }

    @Override
    public void getProduct(ProductRequest request, StreamObserver<Product> responseObserver) {
        int id = request.getProductId();
        repository.findById(id).ifPresentOrElse(
                product -> {
                    responseObserver.onNext(product);
                    responseObserver.onCompleted();
                },
                () -> responseObserver.onError(Status.NOT_FOUND
                        .withDescription("Product with ID " + id + " was not found")
                        .asRuntimeException()));
    }

    @Override
    public void getAvailableProducts(ProductListRequest request,
                                     StreamObserver<ProductListResponse> responseObserver) {
        try {
            if (ARTIFICIAL_DELAY_MS > 0) {
                System.out.println("[server] Artificial delay: " + ARTIFICIAL_DELAY_MS + " ms");
                Thread.sleep(ARTIFICIAL_DELAY_MS);
            }
            ProductListResponse response = ProductListResponse.newBuilder()
                    .addAllProducts(repository.findAvailable())
                    .build();
            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            responseObserver.onError(Status.CANCELLED
                    .withDescription("Request interrupted")
                    .asRuntimeException());
        } catch (RuntimeException e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Failed to load available products")
                    .withCause(e)
                    .asRuntimeException());
        }
    }

    @Override
    public void streamProducts(ProductListRequest request, StreamObserver<Product> responseObserver) {
        ServerCallStreamObserver<Product> serverObserver =
                (ServerCallStreamObserver<Product>) responseObserver;
        try {
            List<Product> available = repository.findAvailable();
            for (Product product : available) {
                if (serverObserver.isCancelled()) {
                    System.out.println("[server] Client cancelled the stream.");
                    return;
                }
                responseObserver.onNext(product);
                Thread.sleep(STREAM_INTERVAL_MS);
            }
            responseObserver.onCompleted();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            responseObserver.onError(Status.CANCELLED
                    .withDescription("Stream interrupted")
                    .asRuntimeException());
        } catch (RuntimeException e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Failed to stream products")
                    .withCause(e)
                    .asRuntimeException());
        }
    }
}
