package com.example.customerapp.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.customerapp.R;
import com.example.customerapp.models.MenuItem;
import com.example.customerapp.models.Order;
import com.example.customerapp.utils.FirebaseHelper;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;

import java.util.ArrayList;
import java.util.List;

public class CheckoutActivity extends AppCompatActivity {

    private TextView tvSubtotal, tvDeliveryFee, tvTotal;
    private EditText etAddress, etNotes;
    private RadioGroup rgPaymentMethod;
    private Button btnPlaceOrder;

    private List<MenuItem> cartItems;
    private double subtotal;
    private double deliveryFee = 3.99;
    private FirebaseHelper firebaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_checkout);

        firebaseHelper = FirebaseHelper.getInstance();
        cartItems = CartActivity.getCart(this);

        if (cartItems.isEmpty()) {
            finish();
            return;
        }

        initViews();
        setupToolbar();
        calculateTotals();
        displayTotals();
    }

    private void initViews() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Checkout");
        }

        tvSubtotal = findViewById(R.id.tv_subtotal);
        tvDeliveryFee = findViewById(R.id.tv_delivery_fee);
        tvTotal = findViewById(R.id.tv_total);
        etAddress = findViewById(R.id.et_address);
        etNotes = findViewById(R.id.et_notes);
        rgPaymentMethod = findViewById(R.id.rg_payment_method);
        btnPlaceOrder = findViewById(R.id.btn_place_order);

        btnPlaceOrder.setOnClickListener(v -> placeOrder());
    }

    private void setupToolbar() {
        toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }

    private void calculateTotals() {
        subtotal = 0;
        for (MenuItem item : cartItems) {
            subtotal += item.getPrice() * item.getQuantity();
        }
    }

    private void displayTotals() {
        tvSubtotal.setText(String.format("$%.2f", subtotal));
        tvDeliveryFee.setText(String.format("$%.2f", deliveryFee));
        tvTotal.setText(String.format("$%.2f", subtotal + deliveryFee));
    }

    private void placeOrder() {
        String address = etAddress.getText().toString().trim();
        if (address.isEmpty()) {
            etAddress.setError("Delivery address is required");
            return;
        }

        int selectedPaymentId = rgPaymentMethod.getCheckedRadioButtonId();
        if (selectedPaymentId == -1) {
            Toast.makeText(this, "Please select a payment method", Toast.LENGTH_SHORT).show();
            return;
        }

        RadioButton selectedPayment = findViewById(selectedPaymentId);
        String paymentMethod = selectedPayment.getText().toString();

        FirebaseUser currentUser = firebaseHelper.getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, "Please login again", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        btnPlaceOrder.setEnabled(false);
        btnPlaceOrder.setText("Placing Order...");

        // Get restaurant info from first item
        String restaurantId = cartItems.get(0).getRestaurantId();

        // Get user details from Firestore
        firebaseHelper.getUserFromFirestore(currentUser.getUid(),
                documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String customerName = documentSnapshot.getString("fullName");
                        String customerPhone = documentSnapshot.getString("phoneNumber");

                        // Create order items
                        List<Order.OrderItem> orderItems = new ArrayList<>();
                        for (MenuItem item : cartItems) {
                            Order.OrderItem orderItem = new Order.OrderItem(
                                    item.getItemId(),
                                    item.getName(),
                                    item.getPrice(),
                                    item.getQuantity()
                            );
                            orderItems.add(orderItem);
                        }

                        // Create order
                        Order order = new Order();
                        order.setCustomerId(currentUser.getUid());
                        order.setCustomerName(customerName != null ? customerName : "");
                        order.setCustomerPhone(customerPhone != null ? customerPhone : "");
                        order.setRestaurantId(restaurantId);
                        order.setItems(orderItems);
                        order.setSubtotal(subtotal);
                        order.setDeliveryFee(deliveryFee);
                        order.setTotal(subtotal + deliveryFee);
                        order.setDeliveryAddress(address);
                        order.setPaymentMethod(paymentMethod);

                        // Save to Firestore
                        firebaseHelper.createOrder(order,
                                new OnSuccessListener<DocumentReference>() {
                                    @Override
                                    public void onSuccess(DocumentReference documentReference) {
                                        CartActivity.clearCart(CheckoutActivity.this);
                                        Toast.makeText(CheckoutActivity.this, "Order placed successfully!", Toast.LENGTH_SHORT).show();

                                        // Go to order tracking
                                        Intent intent = new Intent(CheckoutActivity.this, OrderTrackingActivity.class);
                                        intent.putExtra("orderId", documentReference.getId());
                                        startActivity(intent);
                                        finish();
                                    }
                                },
                                new OnFailureListener() {
                                    @Override
                                    public void onFailure(@NonNull Exception e) {
                                        btnPlaceOrder.setEnabled(true);
                                        btnPlaceOrder.setText("Place Order");
                                        Toast.makeText(CheckoutActivity.this, "Failed to place order: " + e.getMessage(), Toast.LENGTH_LONG).show();
                                    }
                                });
                    }
                },
                e -> {
                    btnPlaceOrder.setEnabled(true);
                    btnPlaceOrder.setText("Place Order");
                    Toast.makeText(CheckoutActivity.this, "Failed to get user info", Toast.LENGTH_SHORT).show();
                });
    }
}