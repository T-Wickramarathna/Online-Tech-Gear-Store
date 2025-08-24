package lk.javainstitute.technestadmin.ui.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.github.mikephil.charting.animation.Easing;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.Description;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.utils.ColorTemplate;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import lk.javainstitute.technestadmin.R;
import lk.javainstitute.technestadmin.databinding.FragmentHomeBinding;

public class HomeFragment extends Fragment {

    private FragmentHomeBinding binding;
    private FirebaseFirestore db;
    private BarChart productBarChart;
    private View productCardView;
    private TextView cardTitleText, cardCategoryText, cardPriceText, cardDiscountPriceText, cardStockText;
    private ImageView cardImageView;

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        db = FirebaseFirestore.getInstance();
        productBarChart = binding.productBarChart;
        fetchProductCounts();

        // Inflate item_card_view and add it to productSellingLayout
        productCardView = inflater.inflate(R.layout.item_card_view, binding.productSellingLayout, false);
        binding.productSellingLayout.addView(productCardView);

        // Initialize views inside item_card_view
        cardImageView = productCardView.findViewById(R.id.cardImageView);
        cardTitleText = productCardView.findViewById(R.id.cardTitleText);
        cardCategoryText = productCardView.findViewById(R.id.cardCategoryText);
        cardPriceText = productCardView.findViewById(R.id.cardPriceText);
        cardDiscountPriceText = productCardView.findViewById(R.id.cardDiscountPriceText);
        cardStockText = productCardView.findViewById(R.id.cardStockText);

        fetchMostSoldProduct();

        return root;
    }

    private void fetchProductCounts() {
        String[] categories = {"mouse", "keyboard", "Laptop", "desktop"};
        int[] productCounts = new int[categories.length];

        for (int i = 0; i < categories.length; i++) {
            final int index = i;
            db.collection("product").whereEqualTo("category", categories[i]).get()
                    .addOnSuccessListener(queryDocumentSnapshots -> {
                        productCounts[index] = queryDocumentSnapshots.size();
                            setupBarChart(productCounts);
                    });
        }
    }

    private void setupBarChart(int[] productCounts) {
        ArrayList<BarEntry> entries = new ArrayList<>();
        String[] labels = {"Mouse", "Keyboard", "Laptop", "Desktop"};
        int[] colors = {ColorTemplate.COLORFUL_COLORS[0], ColorTemplate.COLORFUL_COLORS[1],
                ColorTemplate.COLORFUL_COLORS[2], ColorTemplate.COLORFUL_COLORS[3]};

        for (int i = 0; i < productCounts.length; i++) {
            entries.add(new BarEntry(i, productCounts[i]));
        }

        BarDataSet dataSet = new BarDataSet(entries, "Product Counts");
        dataSet.setColors(colors);
        dataSet.setValueTextSize(14f);

        BarData barData = new BarData(dataSet);
        productBarChart.setData(barData);
        productBarChart.setFitBars(true);

        Description description = new Description();
        description.setText("Product Distribution by Category");
        productBarChart.setDescription(description);

        // Customize X-Axis Labels
        XAxis xAxis = productBarChart.getXAxis();
        xAxis.setValueFormatter(new IndexAxisValueFormatter(labels));
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setGranularityEnabled(true);;

        // customize the bar chart
        productBarChart.setPinchZoom(false);
        productBarChart.setScaleEnabled(false);
        productBarChart.animateY(1000, Easing.EaseInBounce);
        productBarChart.setDescription(null);
        productBarChart.setFitBars(true);

        productBarChart.invalidate(); // Refresh chart
    }

    private void fetchMostSoldProduct() {
        db.collection("order").get().addOnSuccessListener(queryDocumentSnapshots -> {
            Map<String, Integer> productCountMap = new HashMap<>();
            for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                String productTitle = doc.getString("title");
                if (productTitle != null) {
                    productCountMap.put(productTitle, productCountMap.getOrDefault(productTitle, 0) + 1);
                }
            }

            // Find the most sold product
            String mostSoldProduct = null;
            int maxCount = 0;
            for (Map.Entry<String, Integer> entry : productCountMap.entrySet()) {
                if (entry.getValue() > maxCount) {
                    maxCount = entry.getValue();
                    mostSoldProduct = entry.getKey();
                }
            }

            if (mostSoldProduct != null) {
                fetchProductDetails(mostSoldProduct);
            }
        });
    }

    private void fetchProductDetails(String productTitle) {
        db.collection("product").whereEqualTo("title", productTitle).get().addOnSuccessListener(queryDocumentSnapshots -> {
            if (!queryDocumentSnapshots.isEmpty()) {
                QueryDocumentSnapshot productDoc = (QueryDocumentSnapshot) queryDocumentSnapshots.getDocuments().get(0);

                String imageUrl = productDoc.getString("img");
                String title = productDoc.getString("title");
                String category = productDoc.getString("category");
                double price = productDoc.getDouble("price");
                int quantity = productDoc.getLong("quantity").intValue();

                double discountedPrice = price * 0.95; // 5% discount

                // Set values to the views
                Glide.with(this).load(imageUrl).into(cardImageView);
                cardTitleText.setText(title);
                cardCategoryText.setText(category);
                cardPriceText.setText(String.format("%.2f LKR", discountedPrice));
                cardDiscountPriceText.setText(String.format("(%.2f LKR)", price));
                cardStockText.setText(quantity >= 1 ? "In Stock" : "Out of Stock");
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
