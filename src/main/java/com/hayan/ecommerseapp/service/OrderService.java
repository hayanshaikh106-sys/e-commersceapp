package com.hayan.ecommerseapp.service;

import com.hayan.ecommerseapp.dto.OrderItemResponse;
import com.hayan.ecommerseapp.dto.OrderResponse;
import com.hayan.ecommerseapp.entity.*;
import com.hayan.ecommerseapp.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final AddressRepository addressRepository;
    private final OrderRepository orderRepository;

    @Transactional // the entire checkout must succeed or fail as ONE unit — never partially complete
    public OrderResponse checkout(Long userId, Long addressId) {

        // 1. Resolve the user's cart — checkout is login-only, no guest path
        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Cart is empty"));

        if (cart.getItems().isEmpty()) {
            throw new IllegalArgumentException("Cart is empty");
        }

        // 2. Validate the address belongs to THIS user — same ownership-check
        // principle as cart items; never trust that addressId alone is safe
        Address address = addressRepository.findById(addressId)
                .orElseThrow(() -> new IllegalArgumentException("Address not found"));

        if (!address.getUserId().equals(userId)) {
            throw new IllegalArgumentException("This address does not belong to you");
        }

        // 3. Build the order — status starts at PLACED, total computed as we go
        Order order = Order.builder()
                .userId(userId)
                .address(address)
                .status(OrderStatus.PLACED)
                .totalAmount(BigDecimal.ZERO) // placeholder, updated below
                .createdAt(LocalDateTime.now())
                .build();

        order = orderRepository.save(order); // save early so order.getId() exists for OrderItems to reference

        BigDecimal total = BigDecimal.ZERO;

        // 4. Process each cart item: lock the product row, verify stock, deduct, snapshot into OrderItem
        for (CartItem cartItem : cart.getItems()) {

            // PESSIMISTIC_WRITE lock — this row is now locked until this transaction commits,
            // so no other simultaneous checkout can read a stale stock count for this product
            Product product = productRepository.findByIdForUpdate(cartItem.getProduct().getId())
                    .orElseThrow(() -> new IllegalArgumentException("Product not found"));

            if (cartItem.getQuantity() > product.getStock()) {
                throw new IllegalArgumentException(
                        "Only " + product.getStock() + " units of " + product.getName() + " are available"
                );
            }

            product.setStock(product.getStock() - cartItem.getQuantity()); // the actual, real stock deduction
            productRepository.save(product);

            OrderItem orderItem = OrderItem.builder()
                    .order(order)
                    .productId(product.getId())
                    .productName(product.getName()) // snapshot — survives future renames
                    .price(product.getPrice())       // snapshot — survives future price changes
                    .quantity(cartItem.getQuantity())
                    .build();

            order.getItems().add(orderItem); // keep the in-memory order's item list accurate — same lesson from the cart bug

            total = total.add(product.getPrice().multiply(BigDecimal.valueOf(cartItem.getQuantity())));
        }

        order.setTotalAmount(total);
        orderRepository.save(order);

        // 5. Clear the cart — its job is done, items are now permanently captured in the order
        cartItemRepository.deleteAll(cart.getItems());
        cart.getItems().clear();

        return toResponse(order);
    }

    private OrderResponse toResponse(Order order) {
        List<OrderItemResponse> items = order.getItems().stream()
                .map(item -> new OrderItemResponse(
                        item.getProductId(), item.getProductName(), item.getPrice(), item.getQuantity()
                ))
                .toList();

        return new OrderResponse(
                order.getId(), order.getStatus().name(), order.getTotalAmount(), order.getCreatedAt(), items
        );
    }

    public List<OrderResponse> getMyOrders(Long userId) {
        List<Order> orders = orderRepository.findByUserIdOrderByCreatedAtDesc(userId);
        return orders.stream()
                .map(this::toResponse)
                .toList();
    }
}