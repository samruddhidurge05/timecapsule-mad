package com.timecapsule.app.presentation.onboarding;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;
import com.timecapsule.app.R;
import com.timecapsule.app.databinding.ActivityOnboardingBinding;
import com.timecapsule.app.di.ServiceLocator;
import com.timecapsule.app.presentation.auth.AuthActivity;

public class OnboardingActivity extends AppCompatActivity {
    private ActivityOnboardingBinding binding;

    private final int[] titles = {
            R.string.onboarding_1_title,
            R.string.onboarding_2_title,
            R.string.onboarding_3_title
    };
    private final int[] descs = {
            R.string.onboarding_1_desc,
            R.string.onboarding_2_desc,
            R.string.onboarding_3_desc
    };
    private final int[] icons = {
            R.drawable.ic_capsule_logo,
            R.drawable.ic_discover,
            R.drawable.ic_lock_sealed
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityOnboardingBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.viewPagerOnboarding.setAdapter(new OnboardingPagerAdapter());
        setupIndicators(0);

        binding.viewPagerOnboarding.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                setupIndicators(position);
                binding.btnNextOnboarding.setText(position == titles.length - 1
                        ? R.string.btn_get_started
                        : R.string.btn_next);
            }
        });

        binding.btnSkip.setOnClickListener(v -> finishOnboarding());
        binding.btnNextOnboarding.setOnClickListener(v -> {
            int current = binding.viewPagerOnboarding.getCurrentItem();
            if (current < titles.length - 1) {
                binding.viewPagerOnboarding.setCurrentItem(current + 1, true);
            } else {
                finishOnboarding();
            }
        });
    }

    private void setupIndicators(int activeIndex) {
        binding.layoutIndicators.removeAllViews();
        int size = getResources().getDimensionPixelSize(R.dimen.tc_spacing_sm);
        for (int i = 0; i < titles.length; i++) {
            View dot = new View(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    i == activeIndex ? size * 2 : size,
                    size
            );
            params.setMargins(6, 0, 6, 0);
            dot.setLayoutParams(params);
            dot.setBackgroundColor(ContextCompat.getColor(
                    this,
                    i == activeIndex ? R.color.tc_muted_antique_gold : R.color.tc_aged_paper
            ));
            binding.layoutIndicators.addView(dot);
        }
    }

    private void finishOnboarding() {
        ServiceLocator.getInstance().getPrefsManager().setOnboardingDone(true);
        startActivity(new Intent(this, AuthActivity.class));
        finish();
    }

    private class OnboardingPagerAdapter extends RecyclerView.Adapter<OnboardingPagerAdapter.PageHolder> {
        @NonNull
        @Override
        public PageHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_onboarding_page, parent, false);
            return new PageHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull PageHolder holder, int position) {
            holder.title.setText(titles[position]);
            holder.desc.setText(descs[position]);
            holder.icon.setImageResource(icons[position]);
        }

        @Override
        public int getItemCount() {
            return titles.length;
        }

        class PageHolder extends RecyclerView.ViewHolder {
            final ImageView icon;
            final TextView title;
            final TextView desc;

            PageHolder(@NonNull View itemView) {
                super(itemView);
                icon = itemView.findViewById(R.id.ivOnboardingIcon);
                title = itemView.findViewById(R.id.tvOnboardingTitle);
                desc = itemView.findViewById(R.id.tvOnboardingDesc);
            }
        }
    }
}
