package com.example.customerapp.utils;

import android.util.Log;

import androidx.annotation.NonNull;

import com.example.customerapp.models.MenuItem;
import com.example.customerapp.models.Order;
import com.example.customerapp.models.Restaurant;
import com.example.customerapp.models.User;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.SetOptions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FirebaseHelper {
    private static final String TAG = "FirebaseHelper";
    private static FirebaseHelper instance;
    private FirebaseAuth firebaseAuth;
    private FirebaseFirestore firestore;

    private FirebaseHelper() {
        firebaseAuth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();
    }

    public static synchronized FirebaseHelper getInstance() {
        if (instance == null) {
            instance = new FirebaseHelper();
        }
        return instance;
    }

    // Auth methods
    public FirebaseUser getCurrentUser() {
        return firebaseAuth.getCurrentUser();
    }

    public void login(String email, String password, OnCompleteListener<com.google.firebase.auth.AuthResult> listener) {
        firebaseAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(listener);
    }

    public void register(String email, String password, OnCompleteListener<com.google.firebase.auth.AuthResult> listener) {
        firebaseAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(listener);
    }

    public void logout() {
        firebaseAuth.signOut();
    }

    // User methods
    public void saveUserToFirestore(User user, OnSuccessListener<Void> onSuccess, OnFailureListener onFailure) {
        firestore.collection("users")
                .document(user.getUserId())
                .set(user)
                .addOnSuccessListener(onSuccess)
                .addOnFailureListener(onFailure);
    }

    public void getUserFromFirestore(String userId, OnSuccessListener<DocumentSnapshot> onSuccess, OnFailureListener onFailure) {
        firestore.collection("users")
                .document(userId)
                .get()
                .addOnSuccessListener(onSuccess)
                .addOnFailureListener(onFailure);
    }

    // Restaurant methods
    public void getAllRestaurants(OnSuccessListener<QuerySnapshot> onSuccess, OnFailureListener onFailure) {
        firestore.collection("restaurants")
                .whereEqualTo("isOpen", true)
                .get()
                .addOnSuccessListener(onSuccess)
                .addOnFailureListener(onFailure);
    }

    public void getRestaurantById(String restaurantId, OnSuccessListener<DocumentSnapshot> onSuccess, OnFailureListener onFailure) {
        firestore.collection("restaurants")
                .document(restaurantId)
                .get()
                .addOnSuccessListener(onSuccess)
                .addOnFailureListener(onFailure);
    }

    public void getMenuItemsByRestaurant(String restaurantId, OnSuccessListener<QuerySnapshot> onSuccess, OnFailureListener onFailure) {
        firestore.collection("menu_items")
                .whereEqualTo("restaurantId", restaurantId)
                .whereEqualTo("isAvailable", true)
                .get()
                .addOnSuccessListener(onSuccess)
                .addOnFailureListener(onFailure);
    }

    // Order methods
    public void createOrder(Order order, OnSuccessListener<DocumentReference> onSuccess, OnFailureListener onFailure) {
        Map<String, Object> orderData = new HashMap<>();
        orderData.put("orderId", order.getOrderId());
        orderData.put("customerId", order.getCustomerId());
        orderData.put("customerName", order.getCustomerName());
        orderData.put("customerPhone", order.getCustomerPhone());
        orderData.put("restaurantId", order.getRestaurantId());
        orderData.put("restaurantName", order.getRestaurantName());
        orderData.put("items", order.getItems());
        orderData.put("subtotal", order.getSubtotal());
        orderData.put("deliveryFee", order.getDeliveryFee());
        orderData.put("total", order.getTotal());
        orderData.put("deliveryAddress", order.getDeliveryAddress());
        orderData.put("paymentMethod", order.getPaymentMethod());
        orderData.put("orderStatus", "pending");
        orderData.put("paymentStatus", order.getPaymentMethod().equals("COD") ? "pending" : "paid");
        orderData.put("createdAt", System.currentTimeMillis());
        orderData.put("updatedAt", System.currentTimeMillis());

        firestore.collection("orders")
                .add(orderData)
                .addOnSuccessListener(onSuccess)
                .addOnFailureListener(onFailure);
    }

    public void getCustomerOrders(String customerId, OnSuccessListener<QuerySnapshot> onSuccess, OnFailureListener onFailure) {
        firestore.collection("orders")
                .whereEqualTo("customerId", customerId)
                .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(onSuccess)
                .addOnFailureListener(onFailure);
    }

    public void getActiveOrders(String customerId, OnSuccessListener<QuerySnapshot> onSuccess, OnFailureListener onFailure) {
        firestore.collection("orders")
                .whereEqualTo("customerId", customerId)
                .whereIn("orderStatus", List.of("pending", "confirmed", "preparing", "picked_up", "delivering"))
                .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(onSuccess)
                .addOnFailureListener(onFailure);
    }

    public void listenToOrderUpdates(String orderId, com.google.firebase.firestore.EventListener<DocumentSnapshot> listener) {
        firestore.collection("orders")
                .document(orderId)
                .addSnapshotListener(listener);
    }

    public void updateOrderStatus(String orderId, String status, OnSuccessListener<Void> onSuccess, OnFailureListener onFailure) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("orderStatus", status);
        updates.put("updatedAt", System.currentTimeMillis());

        firestore.collection("orders")
                .document(orderId)
                .update(updates)
                .addOnSuccessListener(onSuccess)
                .addOnFailureListener(onFailure);
    }

    public void assignDriverToOrder(String orderId, String driverId, String driverName, OnSuccessListener<Void> onSuccess, OnFailureListener onFailure) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("driverId", driverId);
        updates.put("driverName", driverName);
        updates.put("updatedAt", System.currentTimeMillis());

        firestore.collection("orders")
                .document(orderId)
                .update(updates)
                .addOnSuccessListener(onSuccess)
                .addOnFailureListener(onFailure);
    }
}