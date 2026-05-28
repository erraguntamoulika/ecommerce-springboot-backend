package com.example.ecommerce.service;

import com.example.ecommerce.dto.OrderRequest;
import com.example.ecommerce.entity.Order;

import java.util.List;

public interface OrderService {

    Order placeOrder(OrderRequest orderRequest);

    List<Order> getAllOrders();

    Order getOrderById(Long id);

    List<Order> getOrdersByUserId(Long userId);

    void cancelOrder(Long orderId);
}