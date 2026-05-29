package com.example.customerapp.activities;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.customerapp.R;
import com.example.customerapp.adapters.CartAdapter;
import com.example.customerapp.models.MenuItem;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CartActivity extends AppCompatActivity {

    private RecyclerView rvCart;
    private TextView tvSubtotal, tvDeliveryFee, tvTotal, tvEmptyCart;
    private Button btnCheckout;
    private CartAdapter cartAdapter;
    private List<MenuItem> cartItems;
    private double deliveryFee = 3.99;

    private static final String PREF_NAME = "cart_prefs";
    private static final String KEY_CART = "cart_items";
    private static SharedPreferences sharedPreferences;
    private static Gson gson = new Gson();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cart);

        sharedPreferences = getSharedPreferences(PREF_NAME, MODE_PRIVATE);

        initViews();
        setupToolbar();
        loadCart();
        updateTotal();
    }

    private void initViews() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("My Cart");
        }

        rvCart = findViewById(R.id.rv_cart);
        tvSubtotal = findViewById(R.id.tv_subtotal);
        tvDeliveryFee = findViewById(R.id.tv_delivery_fee);
        tvTotal = findViewById(R.id.tv_total);
        tvEmptyCart = findViewById(R.id.tv_empty_cart);
        btnCheckout = findViewById(R.id.btn_checkout);

        cartItems = new ArrayList<>();
        cartAdapter = new CartAdapter(this, cartItems, this::updateTotal);

        rvCart.setLayoutManager(new LinearLayoutManager(this));
        rvCart.setAdapter(cartAdapter);

        btnCheckout.setOnClickListener(v -> {
            if (cartItems.isEmpty()) {
                Toast.makeText(this, "Cart is empty", Toast.LENGTH_SHORT).show();
            } else {
                startActivity(new Intent(CartActivity.this, CheckoutActivity.class));
            }
        });
    }

    private void setupToolbar() {
        toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }

    private void loadCart() {
        String cartJson = sharedPreferences.getString(KEY_CART, "");
        if (!cartJson.isEmpty()) {
            Type type = new TypeToken<List<MenuItem>>(){}.getType();
            cartItems = gson.fromJson(cartJson, type);
            if (cartItems == null) {
                cartItems = new ArrayList<>();
            }
            cartAdapter.updateItems(cartItems);
        }

        if (cartItems.isEmpty()) {
            tvEmptyCart.setVisibility(View.VISIBLE);
            rvCart.setVisibility(View.GONE);
            btnCheckout.setEnabled(false);
        } else {
            tvEmptyCart.setVisibility(View.GONE);
            rvCart.setVisibility(View.VISIBLE);
            btnCheckout.setEnabled(true);
        }
    }

    private void updateTotal() {
        double subtotal = 0;
        for (MenuItem item : cartItems) {
            subtotal += item.getPrice() * item.getQuantity();
        }

        double total = subtotal + deliveryFee;

        tvSubtotal.setText(String.format("$%.2f", subtotal));
        tvDeliveryFee.setText(String.format("$%.2f", deliveryFee));
        tvTotal.setText(String.format("$%.2f", total));

        saveCart();
    }

    private void saveCart() {
        String cartJson = gson.toJson(cartItems);
        sharedPreferences.edit().putString(KEY_CART, cartJson).apply();
    }

    public static void addToCart(Context context, MenuItem item) {
        sharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);

        String cartJson = sharedPreferences.getString(KEY_CART, "");
        List<MenuItem> cartItems;

        if (!cartJson.isEmpty()) {
            Type type = new TypeToken<List<MenuItem>>(){}.getType();
            cartItems = gson.fromJson(cartJson, type);
            if (cartItems == null) {
                cartItems = new ArrayList<>();
            }
        } else {
            cartItems = new ArrayList<>();
        }

        // Check if item already exists
        boolean found = false;
        for (MenuItem cartItem : cartItems) {
            if (cartItem.getItemId().equals(item.getItemId())) {
                cartItem.setQuantity(cartItem.getQuantity() + 1);
                found = true;
                break;
            }
        }

        if (!found) {
            cartItems.add(item);
        }

        String updatedCartJson = gson.toJson(cartItems);
        sharedPreferences.edit().putString(KEY_CART, updatedCartJson).apply();
    }

    public static List<MenuItem> getCart(Context context) {
        sharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String cartJson = sharedPreferences.getString(KEY_CART, "");

        if (!cartJson.isEmpty()) {
            Type type = new TypeToken<List<MenuItem>>(){}.getType();
            List<MenuItem> cartItems = gson.fromJson(cartJson, type);
            return cartItems != null ? cartItems : new ArrayList<>();
        }

        return new ArrayList<>();
    }

    public static void clearCart(Context context) {
        sharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        sharedPreferences.edit().remove(KEY_CART).apply();
    }
}