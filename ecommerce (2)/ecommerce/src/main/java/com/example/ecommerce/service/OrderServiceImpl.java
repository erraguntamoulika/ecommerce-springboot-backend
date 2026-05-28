package com.example.ecommerce.service;

import com.example.ecommerce.dto.OrderRequest;
import com.example.ecommerce.entity.Order;
import com.example.ecommerce.entity.OrderItem;
import com.example.ecommerce.entity.Product;
import com.example.ecommerce.entity.User;
import com.example.ecommerce.exception.ResourceNotFoundException;
import com.example.ecommerce.repository.OrderRepository;
import com.example.ecommerce.repository.ProductRepository;
import com.example.ecommerce.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public OrderServiceImpl(OrderRepository orderRepository,
                            ProductRepository productRepository,
                            UserRepository userRepository) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    @Override
    public Order placeOrder(OrderRequest orderRequest) {

        Order order = new Order();
        order.setOrderDate(LocalDateTime.now());

        User user = userRepository.findById(orderRequest.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found with id: " + orderRequest.getUserId()
                ));
        order.setUser(user);

        for (OrderRequest.OrderItemRequest itemRequest : orderRequest.getItems()) {

            Product product = productRepository.findById(itemRequest.getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Product not found with id: " + itemRequest.getProductId()
                    ));

            int orderedQty = itemRequest.getQuantity();
            int availableQty = product.getQuantity() == null ? 0 : product.getQuantity();

            if (orderedQty <= 0) {
                throw new IllegalArgumentException(
                        "Quantity must be greater than 0 for product id: " + product.getId()
                );
            }

            if (availableQty < orderedQty) {
                throw new IllegalArgumentException(
                        "Not enough stock for product id: " + product.getId() +
                                ". Available: " + availableQty + ", Requested: " + orderedQty
                );
            }

            product.setQuantity(availableQty - orderedQty);
            productRepository.save(product);

            OrderItem orderItem = new OrderItem();
            orderItem.setProduct(product);
            orderItem.setQuantity(orderedQty);

            order.addItem(orderItem);
        }

        return orderRepository.save(order);
    }

    @Override
    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }

    @Override
    public Order getOrderById(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Order not found with id: " + id
                ));
    }

    @Override
    public List<Order> getOrdersByUserId(Long userId) {
        return orderRepository.findByUserId(userId);
    }

    @Override
    public void cancelOrder(Long orderId) {

        Order order = orderRepository.findWithItemsById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Order not found with id: " + orderId
                ));

        for (OrderItem item : order.getItems()) {
            Product product = item.getProduct();

            int currentQty = product.getQuantity() == null ? 0 : product.getQuantity();
            int restoreQty = item.getQuantity() == null ? 0 : item.getQuantity();

            product.setQuantity(currentQty + restoreQty);
            productRepository.save(product);
        }

        orderRepository.delete(order);
    }
}