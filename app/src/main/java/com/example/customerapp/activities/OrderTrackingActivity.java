package com.example.customerapp.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;

import com.example.customerapp.R;
import com.example.customerapp.utils.FirebaseHelper;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.HashMap;
import java.util.Map;

public class OrderTrackingActivity extends AppCompatActivity {

    private TextView tvOrderId, tvRestaurantName, tvStatus, tvEstimatedTime, tvDriverName, tvDriverPhone;
    private ProgressBar progressBar;
    private CardView cvDriverInfo;
    private Button btnBackToHome;
    private ImageView ivStatusPending, ivStatusConfirmed, ivStatusPreparing, ivStatusPickedUp, ivStatusDelivering, ivStatusDelivered;

    private String orderId;
    private FirebaseHelper firebaseHelper;
    private Map<String, Integer> statusOrderMap;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_tracking);

        firebaseHelper = FirebaseHelper.getInstance();
        orderId = getIntent().getStringExtra("orderId");

        if (orderId == null) {
            finish();
            return;
        }

        initViews();
        setupToolbar();
        setupStatusOrder();
        listenToOrderUpdates();
    }

    private void initViews() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Track Order");
        }

        tvOrderId = findViewById(R.id.tv_order_id);
        tvRestaurantName = findViewById(R.id.tv_restaurant_name);
        tvStatus = findViewById(R.id.tv_status);
        tvEstimatedTime = findViewById(R.id.tv_estimated_time);
        tvDriverName = findViewById(R.id.tv_driver_name);
        tvDriverPhone = findViewById(R.id.tv_driver_phone);
        progressBar = findViewById(R.id.progress_bar);
        cvDriverInfo = findViewById(R.id.cv_driver_info);
        btnBackToHome = findViewById(R.id.btn_back_to_home);

        ivStatusPending = findViewById(R.id.iv_status_pending);
        ivStatusConfirmed = findViewById(R.id.iv_status_confirmed);
        ivStatusPreparing = findViewById(R.id.iv_status_preparing);
        ivStatusPickedUp = findViewById(R.id.iv_status_picked_up);
        ivStatusDelivering = findViewById(R.id.iv_status_delivering);
        ivStatusDelivered = findViewById(R.id.iv_status_delivered);

        btnBackToHome.setOnClickListener(v -> {
            finish();
        });
    }

    private void setupToolbar() {
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void setupStatusOrder() {
        statusOrderMap = new HashMap<>();
        statusOrderMap.put("pending", 1);
        statusOrderMap.put("confirmed", 2);
        statusOrderMap.put("preparing", 3);
        statusOrderMap.put("picked_up", 4);
        statusOrderMap.put("delivering", 5);
        statusOrderMap.put("delivered", 6);
    }

    private void listenToOrderUpdates() {
        progressBar.setVisibility(View.VISIBLE);

        firebaseHelper.listenToOrderUpdates(orderId, (documentSnapshot, error) -> {
            progressBar.setVisibility(View.GONE);

            if (error != null) {
                Toast.makeText(OrderTrackingActivity.this, "Error: " + error.getMessage(), Toast.LENGTH_LONG).show();
                return;
            }

            if (documentSnapshot != null && documentSnapshot.exists()) {
                updateUI(documentSnapshot);
            }
        });
    }

    private void updateUI(DocumentSnapshot document) {
        String orderIdValue = document.getId();
        String restaurantName = document.getString("restaurantName");
        String orderStatus = document.getString("orderStatus");
        String driverId = document.getString("driverId");
        String driverName = document.getString("driverName");
        String estimatedTime = document.getString("estimatedDeliveryTime");

        tvOrderId.setText("Order #" + orderIdValue.substring(0, 8));
        tvRestaurantName.setText(restaurantName != null ? restaurantName : "");

        if (orderStatus != null) {
            tvStatus.setText(getStatusText(orderStatus));
            updateStatusIcons(orderStatus);
        }

        if (estimatedTime != null) {
            tvEstimatedTime.setText(estimatedTime);
        } else {
            tvEstimatedTime.setText("Calculating...");
        }

        if (driverName != null && !driverName.isEmpty()) {
            cvDriverInfo.setVisibility(View.VISIBLE);
            tvDriverName.setText(driverName);
            tvDriverPhone.setText("Contact driver");
        } else {
            cvDriverInfo.setVisibility(View.GONE);
        }

        // Check if order is delivered
        if ("delivered".equals(orderStatus)) {
            btnBackToHome.setVisibility(View.VISIBLE);
        }
    }

    private String getStatusText(String status) {
        switch (status) {
            case "pending": return "Order Placed - Waiting for confirmation";
            case "confirmed": return "Order Confirmed - Restaurant is preparing";
            case "preparing": return "Food is being prepared";
            case "picked_up": return "Driver picked up your order";
            case "delivering": return "Driver is delivering your order";
            case "delivered": return "Order Delivered - Enjoy your meal!";
            default: return status;
        }
    }

    private void updateStatusIcons(String currentStatus) {
        // Reset all icons
        resetIcons();

        int statusLevel = statusOrderMap.getOrDefault(currentStatus, 0);

        if (statusLevel >= 1) setIconActive(ivStatusPending);
        if (statusLevel >= 2) setIconActive(ivStatusConfirmed);
        if (statusLevel >= 3) setIconActive(ivStatusPreparing);
        if (statusLevel >= 4) setIconActive(ivStatusPickedUp);
        if (statusLevel >= 5) setIconActive(ivStatusDelivering);
        if (statusLevel >= 6) setIconActive(ivStatusDelivered);
    }

    private void resetIcons() {
        setIconInactive(ivStatusPending);
        setIconInactive(ivStatusConfirmed);
        setIconInactive(ivStatusPreparing);
        setIconInactive(ivStatusPickedUp);
        setIconInactive(ivStatusDelivering);
        setIconInactive(ivStatusDelivered);
    }

    private void setIconActive(ImageView imageView) {
        imageView.setAlpha(1.0f);
        imageView.setColorFilter(getResources().getColor(R.color.colorPrimary));
    }

    private void setIconInactive(ImageView imageView) {
        imageView.setAlpha(0.3f);
        imageView.setColorFilter(getResources().getColor(R.color.gray));
    }
}