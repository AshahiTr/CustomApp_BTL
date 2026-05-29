package com.example.customerapp.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.customerapp.R;
import com.example.customerapp.adapters.OrderHistoryAdapter;
import com.example.customerapp.models.Order;
import com.example.customerapp.utils.FirebaseHelper;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.List;

public class OrderHistoryActivity extends AppCompatActivity {

    private RecyclerView rvOrders;
    private ProgressBar progressBar;
    private OrderHistoryAdapter orderAdapter;
    private List<Order> orderList;
    private FirebaseHelper firebaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_history);

        firebaseHelper = FirebaseHelper.getInstance();

        initViews();
        setupToolbar();
        loadOrderHistory();
    }

    private void initViews() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Order History");
        }

        rvOrders = findViewById(R.id.rv_orders);
        progressBar = findViewById(R.id.progress_bar);

        orderList = new ArrayList<>();
        orderAdapter = new OrderHistoryAdapter(this, orderList, order -> {
            // Navigate to order tracking
            Intent intent = new Intent(OrderHistoryActivity.this, OrderTrackingActivity.class);
            intent.putExtra("orderId", order.getOrderId());
            startActivity(intent);
        });

        rvOrders.setLayoutManager(new LinearLayoutManager(this));
        rvOrders.setAdapter(orderAdapter);
    }

    private void setupToolbar() {
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void loadOrderHistory() {
        FirebaseUser currentUser = firebaseHelper.getCurrentUser();
        if (currentUser == null) {
            finish();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);

        firebaseHelper.getCustomerOrders(currentUser.getUid(),
                new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot queryDocumentSnapshots) {
                        progressBar.setVisibility(View.GONE);
                        orderList.clear();

                        for (DocumentSnapshot document : queryDocumentSnapshots) {
                            Order order = document.toObject(Order.class);
                            if (order != null) {
                                order.setOrderId(document.getId());
                                orderList.add(order);
                            }
                        }

                        orderAdapter.notifyDataSetChanged();

                        if (orderList.isEmpty()) {
                            Toast.makeText(OrderHistoryActivity.this, "No orders found", Toast.LENGTH_SHORT).show();
                        }
                    }
                },
                new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        progressBar.setVisibility(View.GONE);
                        Toast.makeText(OrderHistoryActivity.this, "Failed to load orders: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }
}